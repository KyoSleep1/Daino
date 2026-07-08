/* ---------- CALENDARIO ---------- */
let calState = (()=>{ const n=new Date(); return { year:n.getFullYear(), month:n.getMonth() }; })();
const MESES = ['Enero','Febrero','Marzo','Abril','Mayo','Junio','Julio','Agosto','Septiembre','Octubre','Noviembre','Diciembre'];
const DOW = ['Dom','Lun','Mar','Mié','Jue','Vie','Sáb'];

function calendarEventsForSession(){
  if(SESSION.role === 'admin') return DB.eventos;
  if(SESSION.role === 'profesor'){
    return DB.eventos.filter(e=>e.tipo==='aviso' || eventBelongsToTeacher(e, SESSION.user.id));
  }
  return DB.eventos.filter(e=>e.tipo==='aviso' || eventVisibleToStudent(e, SESSION.user.id));
}

function renderCalendar(){
  const { year, month } = calState;
  const firstDay = new Date(year, month, 1).getDay();
  const daysInMonth = new Date(year, month+1, 0).getDate();
  const todayISO = new Date().toISOString().slice(0,10);
  const visibleEvents = calendarEventsForSession();

  let cells = '';
  for(let i=0;i<firstDay;i++) cells += `<div class="cal-cell empty"></div>`;
  for(let d=1; d<=daysInMonth; d++){
    const iso = `${year}-${String(month+1).padStart(2,'0')}-${String(d).padStart(2,'0')}`;
    const dayEvents = [...visibleEvents.filter(e=>e.fecha===iso), ...DB.notas.filter(n=>n.fecha===iso && n.usuarioId===SESSION.user.id).map(n=>({...n, tipo:'nota'}))];
    const isToday = iso === todayISO;
    cells += `<div class="cal-cell ${isToday?'today':''}" data-action="view-day" data-fecha="${iso}">
      <span class="cal-daynum">${d}</span>
      ${dayEvents.slice(0,2).map(ev=>`<div class="cal-evt tipo-${ev.tipo}">${ev.titulo}</div>`).join('')}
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
        ${SESSION.role!=='alumno' ? `<button class="btn btn-primary" data-action="open-create-event">+ Crear evento</button>` : ''}
      </div>
    </div>

    <div class="card">
      <div class="cal-toolbar">
        <div class="cal-nav">
          <button data-action="cal-prev">‹</button>
          <strong>${MESES[month]} ${year}</strong>
          <button data-action="cal-next">›</button>
        </div>
        <div style="display:flex;gap:8px;">
          ${dselHTML('cal-month-select', MESES.map((m,i)=>({value:i,label:m})), month)}
          ${dselHTML('cal-year-select', yearOptions, year)}
        </div>
      </div>
      <div class="cal-grid">
        ${DOW.map(d=>`<div class="cal-dow">${d}</div>`).join('')}
        ${cells}
      </div>
    </div>

    <div class="card" style="margin-top:20px;">
      <h3 class="section-title">Próximos avisos y eventos</h3>
      ${visibleEvents.concat(DB.notas.filter(n=>n.usuarioId===SESSION.user.id).map(n=>({...n,tipo:'nota'}))).sort((a,b)=>a.fecha.localeCompare(b.fecha)).map(ev=>`
        <div class="list-row">
          <span style="font-size:18px;">${ev.tipo==='aviso'?'📢':ev.tipo==='nota'?'📝':'🎉'}</span>
          <div class="list-row-main"><strong>${ev.titulo}</strong><span>${formatDate(ev.fecha)}${ev.hora?' · '+ev.hora:''}</span></div>
          <span class="badge ${ev.tipo==='aviso'?'badge-amber':ev.tipo==='nota'?'badge-green':'badge-blue'}">${ev.tipo==='aviso'?'Aviso':ev.tipo==='nota'?'Nota':'Evento'}</span>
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
  const titulo = $('#nota-titulo').value.trim();
  const fecha = dtISO('nota-fecha');
  const hora = timeValue('nota-hora');
  let ok = true;
  if(!titulo){ setError('nota-titulo','Escribe un título para tu nota.'); ok=false; } else setError('nota-titulo','');
  if(!fecha){ setDtError('nota-fecha','Selecciona una fecha.'); ok=false; } else setDtError('nota-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.notas.push({ id:Date.now(), usuarioId:SESSION.user.id, titulo, fecha, hora, info:$('#nota-info').value.trim() });
  closeModal();
  toast('success','Nota creada','Se agregó a tu calendario personal.');
  goToCalendarDate(fecha);
}

function editNoteModal(id){
  const n = DB.notas.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar nota</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-edit-note" class="compact-form" novalidate>
        <div class="field"><label for="enota-titulo">Título</label><input id="enota-titulo" value="${n.titulo}"><span class="field-error" data-error-for="enota-titulo"></span></div>
        <div class="form-row-2">
          <div class="field"><label>Fecha</label>${dtFieldHTML('enota-fecha', {withTime:false, initialISO:n.fecha})}<span class="field-error" data-error-for="enota-fecha"></span></div>
          <div class="field"><label for="enota-hora">Hora</label>${timeFieldHTML('enota-hora', {initialHora:n.hora||'09:00'})}</div>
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
  const titulo = $('#enota-titulo').value.trim();
  const fecha = dtISO('enota-fecha');
  const hora = timeValue('enota-hora');
  let ok = true;
  if(!titulo){ setError('enota-titulo','El título es obligatorio.'); ok=false; } else setError('enota-titulo','');
  if(!fecha){ setDtError('enota-fecha','Selecciona una fecha.'); ok=false; } else setDtError('enota-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }
  const n = DB.notas.find(x=>x.id===id);
  n.titulo=titulo; n.fecha=fecha; n.hora=hora; n.info=$('#enota-info').value.trim();
  closeModal();
  toast('success','Nota actualizada','Los cambios se guardaron correctamente.');
  goToCalendarDate(fecha);
}

function deleteNote(id){
  const n = DB.notas.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar nota?',
    body:`Se eliminará <strong>${n.titulo}</strong> permanentemente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm:()=>{ DB.notas = DB.notas.filter(x=>x.id!==id); toast('success','Nota eliminada','El registro se eliminó correctamente.'); if(currentView==='calendar') render(); }
  });
}

function eventGroupOptions(){
  const groups = SESSION.role === 'profesor'
    ? DB.grupos.filter(g=>g.profesorId===SESSION.user.id)
    : DB.grupos.filter(g=>g.profesorId);
  return groups.map(g=>{
    const subject = DB.materias.find(m=>m.id===g.materiaId);
    const teacher = DB.profesores.find(p=>p.id===g.profesorId);
    return { value:g.id, label:`${subject?subject.nombre:'Materia'} · Grupo ${g.grupo} · ${teacher?teacher.nombre:'Sin profesor'}` };
  });
}

function updateEventGroupMeta(){
  const groupId = Number(document.getElementById('evt-grupo')?.dataset.value || document.getElementById('eevt-grupo')?.dataset.value);
  const group = DB.grupos.find(g=>g.id===groupId);
  const meta = document.querySelector('[data-event-group-meta]');
  if(!group || !meta) return;
  const subject = DB.materias.find(m=>m.id===group.materiaId);
  const teacher = DB.profesores.find(p=>p.id===group.profesorId);
  meta.textContent = `${subject?subject.nombre:'Materia'} · ${teacher?teacher.nombre:'Sin profesor'}`;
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
          <div class="field"><label>Tipo</label>${dselHTML('evt-tipo', [{value:'evento',label:'Evento'},{value:'aviso',label:'Aviso general'}], 'evento')}</div>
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
  const titulo = $('#evt-titulo').value.trim();
  const fecha = dtISO('evt-fecha');
  const hora = timeValue('evt-hora');
  const tipo = $('#evt-tipo').dataset.value || 'evento';
  const groupId = Number($('#evt-grupo')?.dataset.value || 0);
  const group = DB.grupos.find(g=>g.id===groupId);
  const salon = $('#evt-salon')?.value.trim() || '';
  let ok = true;
  if(!titulo){ setError('evt-titulo','El nombre del evento es obligatorio.'); ok=false; } else setError('evt-titulo','');
  if(!fecha){ setDtError('evt-fecha','Selecciona la fecha del evento.'); ok=false; } else setDtError('evt-fecha','');
  if(tipo==='evento' && SESSION.role==='profesor' && !group){ toast('error','Falta el grupo','Selecciona el grupo y materia del evento.'); ok=false; }
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.eventos.push({ id:Date.now(), tipo, titulo, fecha, hora, creador:SESSION.user.nombre, grupoId:group?.id || null, materiaId:group?.materiaId || null, profesorId:group?.profesorId || (SESSION.role==='profesor' ? SESSION.user.id : null), salon });
  closeModal();
  toast('success','Evento publicado','Todos los usuarios podr?n verlo en su calendario.');
  goToCalendarDate(fecha);
}

function editEventModal(id){
  const ev = DB.eventos.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar ${ev.tipo==='aviso'?'aviso':'evento'}</h3><button class="modal-close" data-close>x</button></div>
    <div class="modal-body">
      <form id="form-edit-event" class="compact-form" novalidate>
        <div class="field"><label for="eevt-titulo">Nombre</label><input id="eevt-titulo" value="${ev.titulo}"><span class="field-error" data-error-for="eevt-titulo"></span></div>
        <div class="form-row-2">
          <div class="field"><label>Fecha</label>${dtFieldHTML('eevt-fecha', {withTime:false, initialISO:ev.fecha})}<span class="field-error" data-error-for="eevt-fecha"></span></div>
          <div class="field"><label for="eevt-hora">Hora</label>${timeFieldHTML('eevt-hora', {initialHora:ev.hora||'09:00'})}</div>
        </div>
        <div class="form-row-2">
          <div class="field"><label>Grupo y materia</label>${eventGroupOptions().length ? dselHTML('eevt-grupo', eventGroupOptions(), ev.grupoId || eventGroupOptions()[0].value, 'Grupo').replace('class="dsel dsel-inline"', 'class="dsel dsel-inline event-group-select"') : '<span class="field-hint">Sin grupos activos.</span>'}<span class="field-hint" data-event-group-meta></span></div>
          <div class="field"><label for="eevt-salon">Sal?n</label><input id="eevt-salon" value="${ev.salon||''}" placeholder="Ej. B-204"></div>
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
  const titulo = $('#eevt-titulo').value.trim();
  const fecha = dtISO('eevt-fecha');
  const hora = timeValue('eevt-hora');
  const groupId = Number($('#eevt-grupo')?.dataset.value || 0);
  const group = DB.grupos.find(g=>g.id===groupId);
  const salon = $('#eevt-salon')?.value.trim() || '';
  let ok = true;
  if(!titulo){ setError('eevt-titulo','El nombre es obligatorio.'); ok=false; } else setError('eevt-titulo','');
  if(!fecha){ setDtError('eevt-fecha','Selecciona la fecha.'); ok=false; } else setDtError('eevt-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }
  const ev = DB.eventos.find(x=>x.id===id);
  ev.titulo=titulo; ev.fecha=fecha; ev.hora=hora; ev.grupoId=group?.id || null; ev.materiaId=group?.materiaId || null; ev.profesorId=group?.profesorId || ev.profesorId || null; ev.salon=salon;
  closeModal();
  toast('success','Actualizado correctamente','Los cambios se guardaron.');
  goToCalendarDate(fecha);
}

function deleteEvent(id){
  const ev = DB.eventos.find(x=>x.id===id);
  confirmModal({
    title:`¿Eliminar ${ev.tipo==='aviso'?'aviso':'evento'}?`,
    body:`Se eliminará <strong>${ev.titulo}</strong> permanentemente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm:()=>{ DB.eventos = DB.eventos.filter(x=>x.id!==id); toast('success','Eliminado correctamente','El registro se eliminó.'); if(currentView==='calendar') render(); }
  });
}

function viewDay(fecha){
  const eventosDia = calendarEventsForSession().filter(e=>e.fecha===fecha);
  const notasDia = DB.notas.filter(n=>n.fecha===fecha && n.usuarioId===SESSION.user.id).map(n=>({...n, tipo:'nota'}));
  const items = [...eventosDia, ...notasDia];

  openModal(`
    <div class="modal-header"><h3>${formatDate(fecha)}</h3></div>
    <div class="modal-body">
      ${items.length ? items.map(ev=>{
        const isNota = ev.tipo==='nota';
        const puedeGestionar = isNota ? true : (SESSION.role==='profesor' || SESSION.role==='admin');
        return `
        <div class="list-row">
          <span style="font-size:18px;">${ev.tipo==='aviso'?'📢':isNota?'📝':'🎉'}</span>
          <div class="list-row-main"><strong>${ev.titulo}</strong><span>${ev.hora?ev.hora+' · ':''}${ev.info || ev.creador || ''}</span></div>
          ${puedeGestionar ? `
            <div class="row-actions">
              <button class="icon-action" data-action="${isNota?'edit-note':'edit-event'}" data-id="${ev.id}" title="Editar">✏️</button>
              <button class="icon-action danger" data-action="${isNota?'delete-note':'delete-event'}" data-id="${ev.id}" title="Eliminar">🗑️</button>
            </div>` : ''}
        </div>`;
      }).join('') : emptyState('🗓️','Sin actividades','No hay eventos ni notas para este día.')}
    </div>
    <div class="modal-footer"><button class="btn btn-dark" data-close>Cerrar</button></div>
  `);
}
