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
        <button class="btn btn-outline" data-action="open-create-note">${icon('notebook-pen')} Crear nota</button>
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
          <span class="list-row-icon">${icon('notebook-pen')}</span>
          <div class="list-row-main"><strong>${ev.title}</strong><span>${formatDate(ev.date)}${ev.time?' · '+ev.time:''}</span></div>
          <span class="badge badge-green">Nota</span>
        </div>`).join('') || emptyState('📝','Sin notas','No has creado notas personales en tu calendario.')}
    </div>
  `;
}

function activeGroupCalendar(groupCalendars){
  if(!groupCalendars.length) return null;
  if(calendarScheduleGroupId){
    const selected = groupCalendars.find(calendar=>sameCourseAcademicGroup(calendar.groupId, calendarScheduleGroupId));
    if(selected) return selected;
  }
  if(SESSION.role === 'student'){
    const enrollment = studentGroupEnrollment(SESSION.user.id);
    return groupCalendars.find(calendar=>enrollment?.groupId && sameStudentCourseGroup(enrollment.groupId, calendar.groupId)) || groupCalendars[0];
  }
  return groupCalendars[0];
}

function renderGroupSchedule(calendar, groupCalendars){
  const selector = SESSION.role !== 'student' && groupCalendars.length > 1
    ? `<div class="schedule-select">${dselHTML('cal-schedule-group', groupCalendars.map(item=>{
        const group = studentGroupById(item.groupId);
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
        <h3 class="section-title">Horario oficial del grupo ${calendar.officialGroup || studentGroupById(calendar.groupId)?.group || ''}</h3>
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
    ${renderScheduleWarnings(calendar.warnings)}
    ${SESSION.role==='admin' && calendar.status==='draft' ? `<div class="schedule-head" style="margin-top:12px;"><span class="badge badge-amber">Borrador: requiere revisión</span><div class="button-row"><button class="btn btn-outline btn-sm" data-action="review-schedule" data-id="${calendar.id}">Resolver</button><button class="btn btn-primary btn-sm" data-action="publish-schedule" data-id="${calendar.id}">Publicar</button></div></div>` : ''}
  </div>`;
}

function scheduleTimes(calendar){
  const byStart = new Map();
  (calendar?.slots || []).forEach(slot=>{
    if(slot.startTime && !byStart.has(slot.startTime)) byStart.set(slot.startTime, {start:slot.startTime, end:slot.endTime || ''});
  });
  return [...byStart.values()].sort((a,b)=>a.start.localeCompare(b.start));
}

function renderScheduleWarnings(warnings=[]){
  const unresolved = warnings.filter(warning => typeof warning === 'string' || !warning.resolved);
  if(!unresolved.length) return '';
  const groups = new Map();
  unresolved.forEach(warning=>{
    const message = scheduleWarningMessage(warning);
    groups.set(message, (groups.get(message) || 0) + 1);
  });
  return `<div class="schedule-warnings">${[...groups.entries()].map(([message,count])=>`<span>${message}${count > 1 ? ` (${count})` : ''}</span>`).join('')}</div>`;
}

function scheduleWarningMessage(warning){
  const message = typeof warning === 'string' ? warning : warning.message;
  if(message === 'No se encontro una oferta cercana para una clase del PDF.'){
    return 'Bloques sin oferta academica relacionada';
  }
  return message;
}

function groupedScheduleWarnings(schedule){
  const groups = new Map();
  (schedule.warnings || []).filter(warning=>typeof warning === 'string' || !warning.resolved).forEach(warning=>{
    const message = scheduleWarningMessage(warning);
    const current = groups.get(message) || { message, warnings: [] };
    current.warnings.push(warning);
    groups.set(message, current);
  });
  return [...groups.values()];
}

function groupCalendarUploadModal(){
  if(SESSION.role !== 'admin'){
    toast('error','Sin permisos','Solo un administrador puede subir horarios oficiales.');
    return;
  }
  const periods=[{value:'',label:'Detectar desde el PDF'}, ...(DB.academicPeriods||[]).map(period=>({value:period.id,label:period.name}))];
  openModal(`
    <div class="modal-header"><h3>Subir horario oficial</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-group-calendar-upload" class="compact-form" novalidate>
        <div class="field"><label>Periodo</label>${dselHTML('upload-calendar-period',periods,'','Periodo')}<span class="field-hint">Si el PDF trae el periodo oficial, se usará automáticamente. Si no se detecta, se usará el periodo vigente.</span><span class="field-error" data-error-for="upload-calendar-period"></span></div>
        <div class="field"><label for="upload-calendar-file">PDF oficial multi-grupo</label><input id="upload-calendar-file" type="file" accept="application/pdf,.pdf"><span class="field-hint">Se detectarán automáticamente la facultad, el grupo, las materias, los códigos y los profesores de cada página.</span><span class="field-error" data-error-for="upload-calendar-file"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-group-calendar-upload">Procesar PDF</button>
    </div>
  `, {className:'modal-compact'});
}

async function saveGroupCalendarUpload(){
  const periodId = Number($('#upload-calendar-period')?.dataset.value || 0);
  const file = $('#upload-calendar-file')?.files?.[0];
  let ok = true;
  if(!file){ setError('upload-calendar-file','Selecciona el PDF oficial.'); ok=false; }
  else if(file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')){ setError('upload-calendar-file','El archivo debe ser PDF.'); ok=false; }
  else setError('upload-calendar-file','');
  if(!ok){ toast('error','No se pudo procesar','Revisa los campos marcados.'); return; }

  try{
    const result = await DainoApi.uploadSchedules(file, periodId || null);
    calendarScheduleGroupId = result.schedules[0]?.groupId || null;
    closeModal();
    const detail=result.warnings.length?`${result.schedules.length} horarios creados; ${result.warnings.length} páginas requieren revisión.`:`${result.schedules.length} horarios fueron detectados y creados como borrador.`;
    toast(result.schedules.length?'success':'info','Importación terminada',detail);
    render();
  }catch(error){
    toast('error','No se pudo procesar el PDF', apiErrorMessage(error));
  }
}

function reviewSchedule(scheduleId){
  const schedule=(DB.groupCalendars||[]).find(item=>Number(item.id)===Number(scheduleId));
  if(!schedule) return;
  const offers=DB.groups.filter(item=>Number(item.groupId||item.id)===Number(schedule.groupId) && Number(item.periodId||DB.activeAcademicPeriod?.id)===Number(schedule.periodId||DB.activeAcademicPeriod?.id));
  openModal(`<div class="modal-header"><h3>Revisar horario ${schedule.group}</h3><button class="modal-close" data-close>✕</button></div><div class="modal-body">
    ${groupedScheduleWarnings(schedule).length ? `<h4>Advertencias</h4>${groupedScheduleWarnings(schedule).map(group=>{
      const ids = group.warnings.filter(warning=>typeof warning !== 'string' && warning.id).map(warning=>warning.id);
      return `<div class="list-row"><div class="list-row-main"><strong>${group.message}${group.warnings.length > 1 ? ` (${group.warnings.length})` : ''}</strong></div>${ids.length ? `<button class="btn btn-outline btn-sm" data-action="resolve-schedule-warnings" data-schedule-id="${schedule.id}" data-warning-ids="${ids.join(',')}">Resolver</button>` : ''}</div>`;
    }).join('')}` : ''}
    <h4>Bloques sin asignar</h4>${(schedule.slots||[]).filter(slot=>slot.needsReview).map(slot=>`<div class="field"><label>${slot.day} ${slot.startTime} · ${slot.subjectName || slot.subjectCode || 'Sin materia'}</label>${dselHTML(`slot-offer-${slot.id}`,offers.map(offer=>({value:offer.id,label:`${offer.subject || DB.subjects.find(s=>s.id===offer.subjectId)?.name || ''} · ${offer.teacher || ''}`})),slot.courseOfferingId,'Oferta')}<button class="btn btn-outline btn-sm" data-action="resolve-schedule-slot" data-schedule-id="${schedule.id}" data-slot-id="${slot.id}">Asignar</button></div>`).join('') || '<p class="field-hint">No hay bloques pendientes.</p>'}
  </div><div class="modal-footer"><button class="btn btn-dark" data-close>Cerrar</button></div>`);
}

async function resolveScheduleSlot(scheduleId,slotId){
  const offerId=Number($(`#slot-offer-${slotId}`)?.dataset.value||0);
  if(!offerId){toast('error','Selecciona una oferta','Elige la materia y profesor correctos.');return;}
  try{await DainoApi.resolveScheduleSlot(scheduleId,slotId,offerId);closeModal();render();toast('success','Bloque asignado','La coincidencia fue corregida.');}catch(error){toast('error','No se pudo resolver',apiErrorMessage(error));}
}

async function resolveScheduleWarning(scheduleId,warningId){
  if(!warningId){toast('error','Advertencia no disponible','Actualiza el horario para resolver esta advertencia.');return;}
  try{await DainoApi.resolveScheduleWarning(scheduleId,warningId);closeModal();render();toast('success','Advertencia resuelta','La advertencia quedó registrada como revisada.');}catch(error){toast('error','No se pudo resolver',apiErrorMessage(error));}
}

async function resolveScheduleWarnings(scheduleId,warningIds){
  const ids = String(warningIds || '').split(',').map(id=>Number(id)).filter(Boolean);
  if(!ids.length){toast('error','Advertencia no disponible','Actualiza el horario para resolver esta advertencia.');return;}
  try{
    for(const warningId of ids) await DainoApi.resolveScheduleWarning(scheduleId,warningId);
    closeModal(); render();
    toast('success','Advertencias resueltas','Las advertencias seleccionadas quedaron registradas como revisadas.');
  }catch(error){toast('error','No se pudo resolver',apiErrorMessage(error));}
}

async function publishSchedule(scheduleId){
  try{await DainoApi.publishSchedule(scheduleId);render();toast('success','Horario publicado','El grupo ya puede consultar el horario oficial.');}catch(error){toast('error','No se puede publicar',apiErrorMessage(error));}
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

async function saveNote(){
  const title = $('#nota-titulo').value.trim();
  const date = dtISO('nota-fecha');
  const time = timeValue('nota-hora');
  let ok = true;
  if(!title){ setError('nota-titulo','Escribe un título para tu nota.'); ok=false; } else setError('nota-titulo','');
  if(!date){ setDtError('nota-fecha','Selecciona una fecha.'); ok=false; } else setDtError('nota-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  try{
    await DainoApi.createNote({ userId:SESSION.user.id, title, date, time, info:$('#nota-info').value.trim() });
    closeModal();
    toast('success','Nota creada','Se agregó a tu calendario personal.');
    goToCalendarDate(date);
  }catch(error){
    toast('error','No se pudo guardar', apiErrorMessage(error));
  }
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

async function saveNoteEdit(id){
  const title = $('#enota-titulo').value.trim();
  const date = dtISO('enota-fecha');
  const time = timeValue('enota-hora');
  let ok = true;
  if(!title){ setError('enota-titulo','El título es obligatorio.'); ok=false; } else setError('enota-titulo','');
  if(!date){ setDtError('enota-fecha','Selecciona una fecha.'); ok=false; } else setDtError('enota-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }
  try{
    await DainoApi.updateNote(id, { userId:SESSION.user.id, title, date, time, info:$('#enota-info').value.trim() });
    closeModal();
    toast('success','Nota actualizada','Los cambios se guardaron correctamente.');
    goToCalendarDate(date);
  }catch(error){
    toast('error','No se pudo guardar', apiErrorMessage(error));
  }
}

function deleteNote(id){
  const n = DB.notes.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar nota?',
    body:`Se eliminará <strong>${n.title}</strong> permanentemente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm: async ()=>{
      try{
        await DainoApi.deleteNote(id, SESSION.user.id);
        toast('success','Nota eliminada','El registro se eliminó correctamente.');
        if(currentView==='calendar') render();
      }catch(error){
        toast('error','No se pudo eliminar', apiErrorMessage(error));
      }
    }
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
          <span class="list-row-icon">${icon('notebook-pen')}</span>
          <div class="list-row-main"><strong>${ev.title}</strong><span>${ev.time?ev.time+' · ':''}${ev.info || ev.creator || ''}</span></div>
          <div class="row-actions">
            <button class="icon-action" data-action="edit-note" data-id="${ev.id}" title="Editar">${icon('pencil')}</button>
            <button class="icon-action danger" data-action="delete-note" data-id="${ev.id}" title="Eliminar">${icon('trash-2')}</button>
          </div>
        </div>`;
      }).join('') : emptyState('🗓️','Sin notas','No hay notas personales para este día.')}
    </div>
    <div class="modal-footer"><button class="btn btn-dark" data-close>Cerrar</button></div>
  `);
}
