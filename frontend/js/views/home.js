/* ---------- INICIO ---------- */
function widgetEmpty(icon, msg){
  return `<div class="widget-empty"><span class="widget-empty-ico">${icon}</span>${msg}</div>`;
}

function subjectsByTeacher(teacherId){
  return DB.groups.filter(g=>g.teacherId===teacherId).map(g=>({...g, subject:DB.subjects.find(m=>m.id===g.subjectId)}));
}

function eventPill(ev, extraClass=''){
  return `<div class="widget-pill ${extraClass}" data-action="go-to-notice" data-date="${ev.date}"><span>${ev.title}</span><span class="pill-time">${eventTimingLabel(ev)}</span></div>`;
}

function renderHome(){
  const name = SESSION.user.name.split(' ')[0];
  const greeting = SESSION.role === 'teacher' ? '¡Hola, Profesor!' : SESSION.role === 'admin' ? `¡Hola, Administrador!` : `¡Hola, ${name}!`;

  const header = `
    <div class="view-header">
      <div>
        <h1>${greeting} 👋</h1>
        <p>Esto es lo que pasa en tu comunidad DAINO hoy, ${new Date().toLocaleDateString('es-MX',{weekday:'long', day:'numeric', month:'long'})}.</p>
      </div>
      ${SESSION.role !== 'student' ? `<button class="btn btn-primary" data-action="open-create-event">+ Crear evento</button>` : ''}
    </div>
  `;

  if(SESSION.role === 'teacher'){
    const myGroups = DB.groups.filter(g=>g.teacherId===SESSION.user.id);
    const upcomingEvents = DB.events.filter(e=>eventBelongsToTeacher(e, SESSION.user.id)).sort((a,b)=>a.date.localeCompare(b.date)).slice(0,4);
    const notices = DB.events.filter(e=>e.type==='notice').sort((a,b)=>a.date.localeCompare(b.date)).slice(0,4);

    return header + `
      <div class="widget-grid">
        <div class="widget-card">
          <h3>🎉 Próximos eventos</h3>
          ${upcomingEvents.length ? upcomingEvents.map(ev=>`
            ${eventPill(ev)}
          `).join('') : widgetEmpty('🎉','Aún no tienes eventos programados.')}
        </div>

        <div class="widget-card">
          <h3>👥 Grupos</h3>
          ${myGroups.length ? myGroups.map(g=>{
            const subject = DB.subjects.find(m=>m.id===g.subjectId);
            return `<div class="widget-pill pill-dark" data-action="view-subject" data-id="${g.subjectId}"><span>Grupo ${g.group} · ${subject?subject.name:''}</span><span class="pill-time">${g.students} alu.</span></div>`;
          }).join('') : widgetEmpty('👥','No tienes grupos asignados.')}
        </div>

        <div class="widget-card">
          <h3>📅 Calendario de mis grupos</h3>
          ${upcomingEvents.length ? upcomingEvents.map(ev=>`
            <div class="widget-pill" data-action="go-to-notice" data-date="${ev.date}"><span>${describeEventAssignment(ev)}</span><span class="pill-time">${eventTimingLabel(ev)}</span></div>
          `).join('') : widgetEmpty('📅','Sin exámenes ni actividades próximas.')}
        </div>

        <div class="widget-card">
          <h3>📢 Avisos</h3>
          ${notices.length ? notices.map(a=>`
            <div class="widget-pill pill-amber" data-action="go-to-notice" data-date="${a.date}"><span>${a.title}</span><span class="pill-time">${formatDate(a.date)}</span></div>
          `).join('') : widgetEmpty('📢','No hay avisos por el momento.')}
        </div>
      </div>
    `;
  }

  if(SESSION.role === 'admin'){
    const notices = DB.events.filter(e=>e.type==='notice').sort((a,b)=>a.date.localeCompare(b.date)).slice(0,4);
    const upcomingEvents = DB.events.filter(e=>e.type==='event').sort((a,b)=>a.date.localeCompare(b.date)).slice(0,4);
    return header + `
      <div class="grid grid-4">
        <div class="card stat-card"><span class="stat-icon">👨‍🏫</span><span class="stat-label">Profesores registrados</span><span class="stat-value">${DB.teachers.length}</span></div>
        <div class="card stat-card"><span class="stat-icon">📚</span><span class="stat-label">Materias registradas</span><span class="stat-value">${DB.subjects.length}</span></div>
        <div class="card stat-card"><span class="stat-icon">🎓</span><span class="stat-label">Estudiantes activos</span><span class="stat-value">${DB.users.filter(u=>u.role==='student'&&u.active).length}</span></div>
        <div class="card stat-card"><span class="stat-icon">📅</span><span class="stat-label">Eventos próximos</span><span class="stat-value">${DB.events.length}</span></div>
      </div>
      <div class="widget-grid" style="margin-top:18px;">
        <div class="widget-card">
          <h3>🎉 Próximos eventos</h3>
          ${upcomingEvents.length ? upcomingEvents.map(ev=>`
            ${eventPill(ev)}
          `).join('') : widgetEmpty('🎉','No hay eventos programados.')}
        </div>
        <div class="widget-card">
          <h3>📢 Avisos</h3>
          ${notices.length ? notices.map(a=>`
            <div class="widget-pill pill-amber" data-action="go-to-notice" data-date="${a.date}"><span>${a.title}</span><span class="pill-time">${formatDate(a.date)}</span></div>
          `).join('') : widgetEmpty('📢','No hay avisos por el momento.')}
        </div>
      </div>
    `;
  }

  // Alumno
  const upcomingEvents = DB.events.filter(e=>eventVisibleToStudent(e, SESSION.user.id)).sort((a,b)=>a.date.localeCompare(b.date)).slice(0,4);
  const notices = DB.events.filter(e=>e.type==='notice').slice(0,4);
  const myTeacherIds = [...enrolledTeacherIds(SESSION.user.id)];
  const myTeachers = myTeacherIds.map(id=>DB.teachers.find(p=>p.id===id)).filter(Boolean);
  const currentSubjects = DB.enrollments.filter(i=>i.studentId===SESSION.user.id).map(i=>DB.subjects.find(m=>m.id===i.subjectId)).filter(Boolean);

  return header + `
    <div class="widget-grid">
      <div class="widget-card">
        <h3>🎉 Próximos eventos</h3>
        ${upcomingEvents.length ? upcomingEvents.map(ev=>`
          ${eventPill(ev)}
        `).join('') : widgetEmpty('🎉','No hay eventos próximos todavía.')}
      </div>

      <div class="widget-card">
        <h3>👨‍🏫 Mis profesores</h3>
        ${myTeachers.length ? myTeachers.map(p=>`
          <div class="widget-pill pill-dark" data-action="view-teacher" data-id="${p.id}"><span>${p.name}</span><span class="pill-time">${p.academy}</span></div>
        `).join('') : widgetEmpty('👨‍🏫','Aún no tienes profesores asignados.')}
      </div>

      <div class="widget-card">
        <h3>📚 Materias en curso</h3>
        ${currentSubjects.length ? currentSubjects.map(m=>`
          <div class="widget-pill" data-action="view-subject" data-id="${m.id}"><span>${m.name}</span><span class="pill-time">${m.code}</span></div>
        `).join('') : widgetEmpty('📚','No estás inscrito en materias este cuatrimestre.')}
      </div>

      <div class="widget-card">
        <h3>📢 Avisos</h3>
        ${notices.length ? notices.map(a=>`
          <div class="widget-pill pill-amber" data-action="go-to-notice" data-date="${a.date}"><span>${a.title}</span><span class="pill-time">${formatDate(a.date)}</span></div>
        `).join('') : widgetEmpty('📢','No hay avisos por el momento.')}
      </div>
    </div>
  `;
}

function formatDate(iso){
  const d = new Date(iso+'T00:00:00');
  return d.toLocaleDateString('es-MX',{day:'numeric',month:'short'});
}
