/* ============================================================
   VIEW RENDERING
   ============================================================ */
const viewArea = $('#view-area');

function render(){
  viewArea.innerHTML = '';
  const wrap = document.createElement('div');
  wrap.className = 'view-fade';
  switch(currentView){
    case 'home': wrap.innerHTML = renderHome(); break;
    case 'teachers': wrap.innerHTML = renderTeachers(); break;
    case 'subjects': wrap.innerHTML = renderSubjects(); break;
    case 'calendar': wrap.innerHTML = renderCalendar(); break;
    case 'notifications': wrap.innerHTML = renderNotifications(); break;
    case 'users': wrap.innerHTML = renderUsers(); break;
    case 'faculties': wrap.innerHTML = renderFaculties(); break;
    case 'settings': wrap.innerHTML = renderSettings(); break;
    case 'profile': wrap.innerHTML = renderProfile(); break;
    default: wrap.innerHTML = renderHome();
  }
  viewArea.appendChild(wrap);
  refreshIcons(wrap);
  wireViewEvents();

  if(currentView === 'calendar' && highlightDay){
    const iso = `${calendarState.year}-${String(calendarState.month+1).padStart(2,'0')}-${String(highlightDay).padStart(2,'0')}`;
    const cell = viewArea.querySelector(`[data-date="${iso}"]`);
    if(cell){
      cell.classList.add('highlight');
      cell.scrollIntoView({behavior:'smooth', block:'center'});
      setTimeout(()=>cell.classList.remove('highlight'), 2600);
    }
    highlightDay = null;
  }
}

function roleLabelOf(r){ return { student:'Alumno', teacher:'Profesor', admin:'Administrador' }[r] || r; }
