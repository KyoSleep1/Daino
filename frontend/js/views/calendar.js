/* ---------- CALENDARIO ---------- */
let calendarState = (()=>{ const n=new Date(); return { year:n.getFullYear(), month:n.getMonth() }; })();
let calendarScheduleGroupId = null;
const MONTHS = ['Enero','Febrero','Marzo','Abril','Mayo','Junio','Julio','Agosto','Septiembre','Octubre','Noviembre','Diciembre'];
const WEEKDAYS = ['Dom','Lun','Mar','Mié','Jue','Vie','Sáb'];
const SCHEDULE_DAYS = ['Lunes','Martes','Miércoles','Jueves','Viernes'];

function renderCalendar(){
  const { year, month } = calendarState;
  const firstDay = new Date(year, month, 1).getDay();
  const daysInMonth = new Date(year, month+1, 0).getDate();
  const todayISO = new Date().toISOString().slice(0,10);
  const groupCalendars = visibleGroupCalendarsForSession();
  const activeSchedule = activeGroupCalendar(groupCalendars);

  let cells = '';
  for(let i=0;i<firstDay;i++) cells += `<div class="cal-cell empty"></div>`;
  for(let d=1; d<=daysInMonth; d++){
    const iso = `${year}-${String(month+1).padStart(2,'0')}-${String(d).padStart(2,'0')}`;
    const dayNotes = DB.notes.filter(n=>n.date===iso && n.userId===SESSION.user.id).map(n=>({...n, type:'note'}));
    const isToday = iso === todayISO;
    cells += `<div class="cal-cell ${isToday?'today':''}" data-action="view-day" data-date="${iso}">
      <span class="cal-daynum">${d}</span>
      ${dayNotes.slice(0,2).map(note=>`<div class="cal-evt type-note">${note.title}</div>`).join('')}
      ${dayNotes.length>2 ? `<div class="cal-evt type-note">+${dayNotes.length-2} más</div>` : ''}
    </div>`;
  }

  const calYearMin = year - 2, calYearMax = year + 3 > (new Date().getFullYear()+3) ? year+3 : new Date().getFullYear()+3;
  const yearOptions = [];
  for(let y = new Date().getFullYear()-2; y <= new Date().getFullYear()+3; y++) yearOptions.push({value:y,label:String(y)});

  return `
    <div class="view-header">
      <div><h1>Calendario escolar</h1><p>Consulta el horario oficial de tu grupo y tus notas personales.</p></div>
      <div style="display:flex;gap:10px;flex-wrap:wrap;">
        <button class="btn btn-outline" data-action="open-create-note">📝 Crear nota</button>
        ${SESSION.role==='admin' ? `<button class="btn btn-outline" data-action="open-group-calendar-upload">Subir horario PDF</button>` : ''}
      </div>
    </div>

    ${renderGroupSchedule(activeSchedule, groupCalendars)}

    <div class="card">
      <div class="cal-toolbar">
        <div class="cal-nav">
          <button data-action="cal-prev">‹</button>
          <strong>${MONTHS[month]} ${year}</strong>
          <button data-action="cal-next">›</button>
        </div>
        <div style="display:flex;gap:8px;">
          ${dselHTML('cal-month-select', MONTHS.map((m,i)=>({value:i,label:m})), month)}
          ${dselHTML('cal-year-select', yearOptions, year)}
        </div>
      </div>
      <div class="cal-grid">
        ${WEEKDAYS.map(d=>`<div class="cal-dow">${d}</div>`).join('')}
        ${cells}
      </div>
    </div>

    <div class="card" style="margin-top:20px;">
      <h3 class="section-title">Notas personales</h3>
      ${DB.notes.filter(n=>n.userId===SESSION.user.id).map(n=>({...n,type:'note'})).sort((a,b)=>a.date.localeCompare(b.date)).map(ev=>`
        <div class="list-row">
          <span style="font-size:18px;">📝</span>
          <div class="list-row-main"><strong>${ev.title}</strong><span>${formatDate(ev.date)}${ev.time?' · '+ev.time:''}</span></div>
          <span class="badge badge-green">Nota</span>
        </div>`).join('') || emptyState('📝','Sin notas','No has creado notas personales en tu calendario.')}
    </div>
  `;
}

function activeGroupCalendar(groupCalendars){
  if(!groupCalendars.length) return null;
  if(calendarScheduleGroupId){
    const selected = groupCalendars.find(calendar=>sameAcademicGroup(calendar.groupId, calendarScheduleGroupId));
    if(selected) return selected;
  }
  if(SESSION.role === 'student'){
    const enrollment = studentGroupEnrollment(SESSION.user.id);
    return groupCalendars.find(calendar=>enrollment?.groupId && sameAcademicGroup(calendar.groupId, enrollment.groupId)) || groupCalendars[0];
  }
  return groupCalendars[0];
}

function renderGroupSchedule(calendar, groupCalendars){
  const selector = SESSION.role !== 'student' && groupCalendars.length > 1
    ? `<div class="schedule-select">${dselHTML('cal-schedule-group', groupCalendars.map(item=>{
        const group = DB.groups.find(g=>g.id===item.groupId);
        return { value:item.groupId, label:`Grupo ${group?.group || item.officialGroup || item.groupId}` };
      }), calendar?.groupId || groupCalendars[0].groupId, 'Grupo')}</div>`
    : '';

  if(!calendar){
    const emptyMsg = SESSION.role === 'student'
      ? 'Tu grupo todavía no tiene un horario oficial cargado.'
      : 'Todavía no hay horarios oficiales cargados por grupo.';
    return `<div class="card schedule-card">
      <div class="schedule-head"><div><h3 class="section-title">Horario oficial del grupo</h3><p>${emptyMsg}</p></div>${SESSION.role==='admin' ? '<button class="btn btn-primary btn-sm" data-action="open-group-calendar-upload">Subir PDF</button>' : ''}</div>
    </div>`;
  }

  const times = scheduleTimes(calendar);
  return `<div class="card schedule-card">
    <div class="schedule-head">
      <div>
        <h3 class="section-title">Horario oficial del grupo ${calendar.officialGroup || (DB.groups.find(g=>g.id===calendar.groupId)?.group || '')}</h3>
        <p>${calendar.period || 'Periodo vigente'}${calendar.tutor ? ` · Tutor: ${calendar.tutor}` : ''}</p>
      </div>
      ${selector}
    </div>
    <div class="schedule-grid" style="--schedule-rows:${times.length};">
      <div class="schedule-corner">Hora</div>
      ${SCHEDULE_DAYS.map(day=>`<div class="schedule-day">${day}</div>`).join('')}
      ${times.map(time=>`
        <div class="schedule-time">${time.start}<span>${time.end}</span></div>
        ${SCHEDULE_DAYS.map(day=>{
          const slot = calendar.slots.find(item=>item.day===day && item.startTime===time.start);
          return slot ? `<div class="schedule-slot">
            <strong>${slot.subjectCode}</strong>
            <span>${slot.room || 'Sin aula'}</span>
            <small>${slot.subjectName || ''}</small>
          </div>` : '<div class="schedule-slot empty"></div>';
        }).join('')}
      `).join('')}
    </div>
    ${calendar.warnings?.length ? `<div class="schedule-warnings">${calendar.warnings.map(w=>`<span>${w}</span>`).join('')}</div>` : ''}
  </div>`;
}

function scheduleTimes(calendar){
  const byStart = new Map();
  (calendar?.slots || []).forEach(slot=>{
    if(slot.startTime && !byStart.has(slot.startTime)) byStart.set(slot.startTime, {start:slot.startTime, end:slot.endTime || ''});
  });
  return [...byStart.values()].sort((a,b)=>a.start.localeCompare(b.start));
}

function groupCalendarUploadModal(){
  if(SESSION.role !== 'admin'){
    toast('error','Sin permisos','Solo un administrador puede subir horarios oficiales.');
    return;
  }
  const options = academicGroupOptions();
  openModal(`
    <div class="modal-header"><h3>Subir horario oficial</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-group-calendar-upload" class="compact-form" novalidate>
        <div class="field"><label>Grupo</label>${dselHTML('upload-calendar-group', options, calendarScheduleGroupId || options[0]?.value || '', 'Grupo')}<span class="field-error" data-error-for="upload-calendar-group"></span></div>
        <div class="field"><label for="upload-calendar-file">PDF oficial</label><input id="upload-calendar-file" type="file" accept="application/pdf,.pdf"><span class="field-hint">El sistema leerá la cuadrícula del PDF y guardará las clases como datos, no como imagen.</span><span class="field-error" data-error-for="upload-calendar-file"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-group-calendar-upload">Procesar PDF</button>
    </div>
  `, {className:'modal-compact'});
}

async function saveGroupCalendarUpload(){
  const groupId = Number($('#upload-calendar-group')?.dataset.value || 0);
  const file = $('#upload-calendar-file')?.files?.[0];
  let ok = true;
  if(!DB.groups.some(g=>g.id===groupId)){ setError('upload-calendar-group','Selecciona un grupo válido.'); ok=false; } else setError('upload-calendar-group','');
  if(!file){ setError('upload-calendar-file','Selecciona el PDF oficial.'); ok=false; }
  else if(file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')){ setError('upload-calendar-file','El archivo debe ser PDF.'); ok=false; }
  else setError('upload-calendar-file','');
  if(!ok){ toast('error','No se pudo procesar','Revisa los campos marcados.'); return; }

  const body = new FormData();
  body.append('file', file);
  try{
    const response = await fetch(`/api/groups/${groupId}/calendar?actorId=${SESSION.user.id}&actorRole=${SESSION.role}`, {
      method:'POST',
      body,
    });
    if(!response.ok){
      const text = await response.text();
      throw new Error(text || 'No se pudo procesar el PDF.');
    }
    const calendar = await response.json();
    upsertGroupCalendar(calendar);
    calendarScheduleGroupId = calendar.groupId;
    closeModal();
    toast('success','Horario publicado','La cuadrícula del calendario se actualizó para el grupo.');
    render();
  }catch(error){
    toast('error','No se pudo procesar el PDF','Ejecuta la app desde el backend o revisa que el PDF coincida con el grupo seleccionado.');
  }
}

function createNoteModal(){
  openModal(`
    <div class="modal-header"><h3>Crear nota</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-crear-nota" class="compact-form" novalidate>
        <div class="field"><label for="nota-titulo">Título</label><input id="nota-titulo" placeholder="Repasar tema para el examen"><span class="field-error" data-error-for="nota-titulo"></span></div>
        <div class="form-row-2">
          <div class="field"><label>Fecha</label>${dtFieldHTML('nota-fecha', {withTime:false})}<span class="field-error" data-error-for="nota-fecha"></span></div>
          <div class="field"><label for="nota-hora">Hora</label>${timeFieldHTML('nota-hora', {initialHora:'09:00'})}</div>
        </div>
        <div class="field"><label for="nota-info">Información</label><textarea id="nota-info" rows="3" placeholder="Detalles de tu nota…"></textarea></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-note">Guardar</button>
    </div>
  `, {className:'modal-compact'});
}

function saveNote(){
  const title = $('#nota-titulo').value.trim();
  const date = dtISO('nota-fecha');
  const time = timeValue('nota-hora');
  let ok = true;
  if(!title){ setError('nota-titulo','Escribe un título para tu nota.'); ok=false; } else setError('nota-titulo','');
  if(!date){ setDtError('nota-fecha','Selecciona una fecha.'); ok=false; } else setDtError('nota-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.notes.push({ id:Date.now(), userId:SESSION.user.id, title, date, time, info:$('#nota-info').value.trim() });
  closeModal();
  toast('success','Nota creada','Se agregó a tu calendario personal.');
  goToCalendarDate(date);
}

function editNoteModal(id){
  const n = DB.notes.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar nota</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-edit-note" class="compact-form" novalidate>
        <div class="field"><label for="enota-titulo">Título</label><input id="enota-titulo" value="${n.title}"><span class="field-error" data-error-for="enota-titulo"></span></div>
        <div class="form-row-2">
          <div class="field"><label>Fecha</label>${dtFieldHTML('enota-fecha', {withTime:false, initialISO:n.date})}<span class="field-error" data-error-for="enota-fecha"></span></div>
          <div class="field"><label for="enota-hora">Hora</label>${timeFieldHTML('enota-hora', {initialHora:n.time||'09:00'})}</div>
        </div>
        <div class="field"><label for="enota-info">Información</label><textarea id="enota-info" rows="3">${n.info||''}</textarea></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-note-edit" data-id="${n.id}">Guardar cambios</button>
    </div>
  `, {className:'modal-compact'});
}

function saveNoteEdit(id){
  const title = $('#enota-titulo').value.trim();
  const date = dtISO('enota-fecha');
  const time = timeValue('enota-hora');
  let ok = true;
  if(!title){ setError('enota-titulo','El título es obligatorio.'); ok=false; } else setError('enota-titulo','');
  if(!date){ setDtError('enota-fecha','Selecciona una fecha.'); ok=false; } else setDtError('enota-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }
  const n = DB.notes.find(x=>x.id===id);
  n.title=title; n.date=date; n.time=time; n.info=$('#enota-info').value.trim();
  closeModal();
  toast('success','Nota actualizada','Los cambios se guardaron correctamente.');
  goToCalendarDate(date);
}

function deleteNote(id){
  const n = DB.notes.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar nota?',
    body:`Se eliminará <strong>${n.title}</strong> permanentemente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm:()=>{ DB.notes = DB.notes.filter(x=>x.id!==id); toast('success','Nota eliminada','El registro se eliminó correctamente.'); if(currentView==='calendar') render(); }
  });
}

function viewDay(date){
  const notesForDay = DB.notes.filter(n=>n.date===date && n.userId===SESSION.user.id).map(n=>({...n, type:'note'}));

  openModal(`
    <div class="modal-header"><h3>${formatDate(date)}</h3></div>
    <div class="modal-body">
      ${notesForDay.length ? notesForDay.map(ev=>{
        return `
        <div class="list-row">
          <span style="font-size:18px;">📝</span>
          <div class="list-row-main"><strong>${ev.title}</strong><span>${ev.time?ev.time+' · ':''}${ev.info || ev.creator || ''}</span></div>
          <div class="row-actions">
            <button class="icon-action" data-action="edit-note" data-id="${ev.id}" title="Editar">✏️</button>
            <button class="icon-action danger" data-action="delete-note" data-id="${ev.id}" title="Eliminar">🗑️</button>
          </div>
        </div>`;
      }).join('') : emptyState('🗓️','Sin notas','No hay notas personales para este día.')}
    </div>
    <div class="modal-footer"><button class="btn btn-dark" data-close>Cerrar</button></div>
  `);
}
