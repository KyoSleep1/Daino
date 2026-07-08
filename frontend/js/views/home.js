/* ---------- INICIO ---------- */
function widgetEmpty(icon, msg){
  return `<div class="widget-empty"><span class="widget-empty-ico">${icon}</span>${msg}</div>`;
}

function subjectsByTeacher(profesorId){
  return DB.grupos.filter(g=>g.profesorId===profesorId).map(g=>({...g, materia:DB.materias.find(m=>m.id===g.materiaId)}));
}

function eventPill(ev, extraClass=''){
  return `<div class="widget-pill ${extraClass}" data-action="go-to-notice" data-fecha="${ev.fecha}"><span>${ev.titulo}</span><span class="pill-time">${eventTimingLabel(ev)}</span></div>`;
}

function renderHome(){
  const nombre = SESSION.user.nombre.split(' ')[0];
  const saludo = SESSION.role === 'profesor' ? '¡Hola, Profesor!' : SESSION.role === 'admin' ? `¡Hola, Administrador!` : `¡Hola, ${nombre}!`;

  const header = `
    <div class="view-header">
      <div>
        <h1>${saludo} 👋</h1>
        <p>Esto es lo que pasa en tu comunidad DAINO hoy, ${new Date().toLocaleDateString('es-MX',{weekday:'long', day:'numeric', month:'long'})}.</p>
      </div>
      ${SESSION.role !== 'alumno' ? `<button class="btn btn-primary" data-action="open-create-event">+ Crear evento</button>` : ''}
    </div>
  `;

  if(SESSION.role === 'profesor'){
    const misGrupos = DB.grupos.filter(g=>g.profesorId===SESSION.user.id);
    const proximosEventos = DB.eventos.filter(e=>eventBelongsToTeacher(e, SESSION.user.id)).sort((a,b)=>a.fecha.localeCompare(b.fecha)).slice(0,4);
    const avisos = DB.eventos.filter(e=>e.tipo==='aviso').sort((a,b)=>a.fecha.localeCompare(b.fecha)).slice(0,4);

    return header + `
      <div class="widget-grid">
        <div class="widget-card">
          <h3>🎉 Próximos eventos</h3>
          ${proximosEventos.length ? proximosEventos.map(ev=>`
            ${eventPill(ev)}
          `).join('') : widgetEmpty('🎉','Aún no tienes eventos programados.')}
        </div>

        <div class="widget-card">
          <h3>👥 Grupos</h3>
          ${misGrupos.length ? misGrupos.map(g=>{
            const mat = DB.materias.find(m=>m.id===g.materiaId);
            return `<div class="widget-pill pill-dark" data-action="view-subject" data-id="${g.materiaId}"><span>Grupo ${g.grupo} · ${mat?mat.nombre:''}</span><span class="pill-time">${g.alumnos} alu.</span></div>`;
          }).join('') : widgetEmpty('👥','No tienes grupos asignados.')}
        </div>

        <div class="widget-card">
          <h3>📅 Calendario de mis grupos</h3>
          ${proximosEventos.length ? proximosEventos.map(ev=>`
            <div class="widget-pill" data-action="go-to-notice" data-fecha="${ev.fecha}"><span>${describeEventAssignment(ev)}</span><span class="pill-time">${eventTimingLabel(ev)}</span></div>
          `).join('') : widgetEmpty('📅','Sin exámenes ni actividades próximas.')}
        </div>

        <div class="widget-card">
          <h3>📢 Avisos</h3>
          ${avisos.length ? avisos.map(a=>`
            <div class="widget-pill pill-amber" data-action="go-to-notice" data-fecha="${a.fecha}"><span>${a.titulo}</span><span class="pill-time">${formatDate(a.fecha)}</span></div>
          `).join('') : widgetEmpty('📢','No hay avisos por el momento.')}
        </div>
      </div>
    `;
  }

  if(SESSION.role === 'admin'){
    const avisos = DB.eventos.filter(e=>e.tipo==='aviso').sort((a,b)=>a.fecha.localeCompare(b.fecha)).slice(0,4);
    const proximosEventos = DB.eventos.filter(e=>e.tipo==='evento').sort((a,b)=>a.fecha.localeCompare(b.fecha)).slice(0,4);
    return header + `
      <div class="grid grid-4">
        <div class="card stat-card"><span class="stat-icon">👨‍🏫</span><span class="stat-label">Profesores registrados</span><span class="stat-value">${DB.profesores.length}</span></div>
        <div class="card stat-card"><span class="stat-icon">📚</span><span class="stat-label">Materias registradas</span><span class="stat-value">${DB.materias.length}</span></div>
        <div class="card stat-card"><span class="stat-icon">🎓</span><span class="stat-label">Estudiantes activos</span><span class="stat-value">${DB.usuarios.filter(u=>u.rol==='alumno'&&u.activo).length}</span></div>
        <div class="card stat-card"><span class="stat-icon">📅</span><span class="stat-label">Eventos próximos</span><span class="stat-value">${DB.eventos.length}</span></div>
      </div>
      <div class="widget-grid" style="margin-top:18px;">
        <div class="widget-card">
          <h3>🎉 Próximos eventos</h3>
          ${proximosEventos.length ? proximosEventos.map(ev=>`
            ${eventPill(ev)}
          `).join('') : widgetEmpty('🎉','No hay eventos programados.')}
        </div>
        <div class="widget-card">
          <h3>📢 Avisos</h3>
          ${avisos.length ? avisos.map(a=>`
            <div class="widget-pill pill-amber" data-action="go-to-notice" data-fecha="${a.fecha}"><span>${a.titulo}</span><span class="pill-time">${formatDate(a.fecha)}</span></div>
          `).join('') : widgetEmpty('📢','No hay avisos por el momento.')}
        </div>
      </div>
    `;
  }

  // Alumno
  const proximosEventos = DB.eventos.filter(e=>eventVisibleToStudent(e, SESSION.user.id)).sort((a,b)=>a.fecha.localeCompare(b.fecha)).slice(0,4);
  const avisos = DB.eventos.filter(e=>e.tipo==='aviso').slice(0,4);
  const misProfesoresIds = [...enrolledTeacherIds(SESSION.user.id)];
  const misProfesores = misProfesoresIds.map(id=>DB.profesores.find(p=>p.id===id)).filter(Boolean);
  const materiasEnCurso = DB.inscripciones.filter(i=>i.alumnoId===SESSION.user.id).map(i=>DB.materias.find(m=>m.id===i.materiaId)).filter(Boolean);

  return header + `
    <div class="widget-grid">
      <div class="widget-card">
        <h3>🎉 Próximos eventos</h3>
        ${proximosEventos.length ? proximosEventos.map(ev=>`
          ${eventPill(ev)}
        `).join('') : widgetEmpty('🎉','No hay eventos próximos todavía.')}
      </div>

      <div class="widget-card">
        <h3>👨‍🏫 Mis profesores</h3>
        ${misProfesores.length ? misProfesores.map(p=>`
          <div class="widget-pill pill-dark" data-action="view-teacher" data-id="${p.id}"><span>${p.nombre}</span><span class="pill-time">${p.academia}</span></div>
        `).join('') : widgetEmpty('👨‍🏫','Aún no tienes profesores asignados.')}
      </div>

      <div class="widget-card">
        <h3>📚 Materias en curso</h3>
        ${materiasEnCurso.length ? materiasEnCurso.map(m=>`
          <div class="widget-pill" data-action="view-subject" data-id="${m.id}"><span>${m.nombre}</span><span class="pill-time">${m.clave}</span></div>
        `).join('') : widgetEmpty('📚','No estás inscrito en materias este cuatrimestre.')}
      </div>

      <div class="widget-card">
        <h3>📢 Avisos</h3>
        ${avisos.length ? avisos.map(a=>`
          <div class="widget-pill pill-amber" data-action="go-to-notice" data-fecha="${a.fecha}"><span>${a.titulo}</span><span class="pill-time">${formatDate(a.fecha)}</span></div>
        `).join('') : widgetEmpty('📢','No hay avisos por el momento.')}
      </div>
    </div>
  `;
}

function formatDate(iso){
  const d = new Date(iso+'T00:00:00');
  return d.toLocaleDateString('es-MX',{day:'numeric',month:'short'});
}
