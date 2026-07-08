/* ---------- CALENDARIO ---------- */
let calendarState = (()=>{ const n=new Date(); return { year:n.getFullYear(), month:n.getMonth() }; })();
const MONTHS = ['Enero','Febrero','Marzo','Abril','Mayo','Junio','Julio','Agosto','Septiembre','Octubre','Noviembre','Diciembre'];
const WEEKDAYS = ['Dom','Lun','Mar','Mié','Jue','Vie','Sáb'];

function calendarEventsForSession(){
  if(SESSION.role === 'admin') return DB.events;
  if(SESSION.role === 'teacher'){
    return DB.events.filter(e=>e.type==='notice' || eventBelongsToTeacher(e, SESSION.user.id));
  }
  return DB.events.filter(e=>e.type==='notice' || eventVisibleToStudent(e, SESSION.user.id));
}

function renderCalendar(){
  const { year, month } = calendarState;
  const firstDay = new Date(year, month, 1).getDay();
  const daysInMonth = new Date(year, month+1, 0).getDate();
  const todayISO = new Date().toISOString().slice(0,10);
  const visibleEvents = calendarEventsForSession();

  let cells = '';
  for(let i=0;i<firstDay;i++) cells += `<div class="cal-cell empty"></div>`;
  for(let d=1; d<=daysInMonth; d++){
    const iso = `${year}-${String(month+1).padStart(2,'0')}-${String(d).padStart(2,'0')}`;
    const dayEvents = [...visibleEvents.filter(e=>e.date===iso), ...DB.notes.filter(n=>n.date===iso && n.userId===SESSION.user.id).map(n=>({...n, type:'note'}))];
    const isToday = iso === todayISO;
    cells += `<div class="cal-cell ${isToday?'today':''}" data-action="view-day" data-date="${iso}">
      <span class="cal-daynum">${d}</span>
      ${dayEvents.slice(0,2).map(ev=>`<div class="cal-evt type-${ev.type}">${ev.title}</div>`).join('')}
      ${dayEvents.length>2 ? `<div class="cal-evt">+${dayEvents.length-2} más</div>` : ''}
    </div>`;
  }

  const calYearMin = year - 2, calYearMax = year + 3 > (new Date().getFullYear()+3) ? year+3 : new Date().getFullYear()+3;
  const yearOptions = [];
  for(let y = new Date().getFullYear()-2; y <= new Date().getFullYear()+3; y++) yearOptions.push({value:y,label:String(y)});

  return `
    <div class="view-header">
      <div><h1>Calendario escolar</h1><p>Fechas importantes, avisos y eventos de tu comunidad.</p></div>
      <div style="display:flex;gap:10px;flex-wrap:wrap;">
        <button class="btn btn-outline" data-action="open-create-note">📝 Crear nota</button>
        ${SESSION.role!=='student' ? `<button class="btn btn-primary" data-action="open-create-event">+ Crear evento</button>` : ''}
      </div>
    </div>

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
      <h3 class="section-title">Próximos avisos y eventos</h3>
      ${visibleEvents.concat(DB.notes.filter(n=>n.userId===SESSION.user.id).map(n=>({...n,type:'note'}))).sort((a,b)=>a.date.localeCompare(b.date)).map(ev=>`
        <div class="list-row">
          <span style="font-size:18px;">${ev.type==='notice'?'📢':ev.type==='note'?'📝':'🎉'}</span>
          <div class="list-row-main"><strong>${ev.title}</strong><span>${formatDate(ev.date)}${ev.time?' · '+ev.time:''}</span></div>
          <span class="badge ${ev.type==='notice'?'badge-amber':ev.type==='note'?'badge-green':'badge-blue'}">${ev.type==='notice'?'Aviso':ev.type==='note'?'Nota':'Evento'}</span>
        </div>`).join('')}
    </div>
  `;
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

function eventGroupOptions(){
  const groups = SESSION.role === 'teacher'
    ? DB.groups.filter(g=>g.teacherId===SESSION.user.id)
    : DB.groups.filter(g=>g.teacherId);
  return groups.map(g=>{
    const subject = DB.subjects.find(m=>m.id===g.subjectId);
    const teacher = DB.teachers.find(p=>p.id===g.teacherId);
    return { value:g.id, label:`${subject?subject.name:'Materia'} · Grupo ${g.group} · ${teacher?teacher.name:'Sin profesor'}` };
  });
}

function updateEventGroupMeta(){
  const groupId = Number(document.getElementById('evt-grupo')?.dataset.value || document.getElementById('eevt-grupo')?.dataset.value);
  const group = DB.groups.find(g=>g.id===groupId);
  const meta = document.querySelector('[data-event-group-meta]');
  if(!group || !meta) return;
  const subject = DB.subjects.find(m=>m.id===group.subjectId);
  const teacher = DB.teachers.find(p=>p.id===group.teacherId);
  meta.textContent = `${subject?subject.name:'Materia'} · ${teacher?teacher.name:'Sin profesor'}`;
}


function createEventModal(){
  openModal(`
    <div class="modal-header"><h3>Crear evento</h3><button class="modal-close" data-close>x</button></div>
    <div class="modal-body">
      <form id="form-crear-evento" class="compact-form" novalidate>
        <div class="field"><label for="evt-titulo">Nombre del evento</label><input id="evt-titulo" placeholder="Examen Parcial, Taller, etc."><span class="field-error" data-error-for="evt-titulo"></span></div>
        <div class="form-row-2">
          <div class="field"><label>Fecha</label>${dtFieldHTML('evt-fecha', {withTime:false})}<span class="field-error" data-error-for="evt-fecha"></span></div>
          <div class="field"><label for="evt-hora">Hora</label>${timeFieldHTML('evt-hora', {initialHora:'09:00'})}</div>
        </div>
        <div class="form-row-2">
          <div class="field"><label>Tipo</label>${dselHTML('evt-tipo', [{value:'event',label:'Evento'},{value:'notice',label:'Aviso general'}], 'event')}</div>
          <div class="field"><label for="evt-salon">Sal?n</label><input id="evt-salon" placeholder="Ej. B-204"></div>
        </div>
        ${eventGroupOptions().length ? `<div class="field"><label>Grupo y materia</label>${dselHTML('evt-grupo', eventGroupOptions(), eventGroupOptions()[0].value, 'Grupo').replace('class="dsel dsel-inline"', 'class="dsel dsel-inline event-group-select"')}<span class="field-hint" data-event-group-meta></span></div>` : '<p class="field-hint">No tienes grupos activos asignados para asociar este evento.</p>'}
      </form>
      <p class="field-hint">Este evento se guardar? en RAM y se mostrar? seg?n su tipo, grupo y materia.</p>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-event">Guardar y publicar</button>
    </div>
  `, {className:'modal-compact'});
  updateEventGroupMeta();
}

function saveEvent(){
  const title = $('#evt-titulo').value.trim();
  const date = dtISO('evt-fecha');
  const time = timeValue('evt-hora');
  const type = $('#evt-tipo').dataset.value || 'event';
  const groupId = Number($('#evt-grupo')?.dataset.value || 0);
  const group = DB.groups.find(g=>g.id===groupId);
  const room = $('#evt-salon')?.value.trim() || '';
  let ok = true;
  if(!title){ setError('evt-titulo','El nombre del evento es obligatorio.'); ok=false; } else setError('evt-titulo','');
  if(!date){ setDtError('evt-fecha','Selecciona la fecha del evento.'); ok=false; } else setDtError('evt-fecha','');
  if(type==='event' && SESSION.role==='teacher' && !group){ toast('error','Falta el grupo','Selecciona el grupo y materia del evento.'); ok=false; }
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.events.push({ id:Date.now(), type, title, date, time, creator:SESSION.user.name, groupId:group?.id || null, subjectId:group?.subjectId || null, teacherId:group?.teacherId || (SESSION.role==='teacher' ? SESSION.user.id : null), room });
  closeModal();
  toast('success','Evento publicado','Todos los usuarios podr?n verlo en su calendario.');
  goToCalendarDate(date);
}

function editEventModal(id){
  const ev = DB.events.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar ${ev.type==='notice'?'aviso':'evento'}</h3><button class="modal-close" data-close>x</button></div>
    <div class="modal-body">
      <form id="form-edit-event" class="compact-form" novalidate>
        <div class="field"><label for="eevt-titulo">Nombre</label><input id="eevt-titulo" value="${ev.title}"><span class="field-error" data-error-for="eevt-titulo"></span></div>
        <div class="form-row-2">
          <div class="field"><label>Fecha</label>${dtFieldHTML('eevt-fecha', {withTime:false, initialISO:ev.date})}<span class="field-error" data-error-for="eevt-fecha"></span></div>
          <div class="field"><label for="eevt-hora">Hora</label>${timeFieldHTML('eevt-hora', {initialHora:ev.time||'09:00'})}</div>
        </div>
        <div class="form-row-2">
          <div class="field"><label>Grupo y materia</label>${eventGroupOptions().length ? dselHTML('eevt-grupo', eventGroupOptions(), ev.groupId || eventGroupOptions()[0].value, 'Grupo').replace('class="dsel dsel-inline"', 'class="dsel dsel-inline event-group-select"') : '<span class="field-hint">Sin grupos activos.</span>'}<span class="field-hint" data-event-group-meta></span></div>
          <div class="field"><label for="eevt-salon">Sal?n</label><input id="eevt-salon" value="${ev.room||''}" placeholder="Ej. B-204"></div>
        </div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-event-edit" data-id="${ev.id}">Guardar cambios</button>
    </div>
  `, {className:'modal-compact'});
  updateEventGroupMeta();
}

function saveEventEdit(id){
  const title = $('#eevt-titulo').value.trim();
  const date = dtISO('eevt-fecha');
  const time = timeValue('eevt-hora');
  const groupId = Number($('#eevt-grupo')?.dataset.value || 0);
  const group = DB.groups.find(g=>g.id===groupId);
  const room = $('#eevt-salon')?.value.trim() || '';
  let ok = true;
  if(!title){ setError('eevt-titulo','El nombre es obligatorio.'); ok=false; } else setError('eevt-titulo','');
  if(!date){ setDtError('eevt-fecha','Selecciona la fecha.'); ok=false; } else setDtError('eevt-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }
  const ev = DB.events.find(x=>x.id===id);
  ev.title=title; ev.date=date; ev.time=time; ev.groupId=group?.id || null; ev.subjectId=group?.subjectId || null; ev.teacherId=group?.teacherId || ev.teacherId || null; ev.room=room;
  closeModal();
  toast('success','Actualizado correctamente','Los cambios se guardaron.');
  goToCalendarDate(date);
}

function deleteEvent(id){
  const ev = DB.events.find(x=>x.id===id);
  confirmModal({
    title:`¿Eliminar ${ev.type==='notice'?'aviso':'evento'}?`,
    body:`Se eliminará <strong>${ev.title}</strong> permanentemente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm:()=>{ DB.events = DB.events.filter(x=>x.id!==id); toast('success','Eliminado correctamente','El registro se eliminó.'); if(currentView==='calendar') render(); }
  });
}

function viewDay(date){
  const eventsForDay = calendarEventsForSession().filter(e=>e.date===date);
  const notesForDay = DB.notes.filter(n=>n.date===date && n.userId===SESSION.user.id).map(n=>({...n, type:'note'}));
  const items = [...eventsForDay, ...notesForDay];

  openModal(`
    <div class="modal-header"><h3>${formatDate(date)}</h3></div>
    <div class="modal-body">
      ${items.length ? items.map(ev=>{
        const isNote = ev.type==='note';
        const canManage = isNote ? true : (SESSION.role==='teacher' || SESSION.role==='admin');
        return `
        <div class="list-row">
          <span style="font-size:18px;">${ev.type==='notice'?'📢':isNote?'📝':'🎉'}</span>
          <div class="list-row-main"><strong>${ev.title}</strong><span>${ev.time?ev.time+' · ':''}${ev.info || ev.creator || ''}</span></div>
          ${canManage ? `
            <div class="row-actions">
              <button class="icon-action" data-action="${isNote?'edit-note':'edit-event'}" data-id="${ev.id}" title="Editar">✏️</button>
              <button class="icon-action danger" data-action="${isNote?'delete-note':'delete-event'}" data-id="${ev.id}" title="Eliminar">🗑️</button>
            </div>` : ''}
        </div>`;
      }).join('') : emptyState('🗓️','Sin actividades','No hay eventos ni notas para este día.')}
    </div>
    <div class="modal-footer"><button class="btn btn-dark" data-close>Cerrar</button></div>
  `);
}
