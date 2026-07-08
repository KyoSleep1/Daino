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
    case 'settings': wrap.innerHTML = renderSettings(); break;
    case 'profile': wrap.innerHTML = renderProfile(); break;
    default: wrap.innerHTML = renderHome();
  }
  viewArea.appendChild(wrap);
  wireViewEvents();

  if(currentView === 'calendar' && highlightDay){
    const iso = `${calState.year}-${String(calState.month+1).padStart(2,'0')}-${String(highlightDay).padStart(2,'0')}`;
    const cell = viewArea.querySelector(`[data-fecha="${iso}"]`);
    if(cell){
      cell.classList.add('highlight');
      cell.scrollIntoView({behavior:'smooth', block:'center'});
      setTimeout(()=>cell.classList.remove('highlight'), 2600);
    }
    highlightDay = null;
  }
}

function roleLabelOf(r){ return { alumno:'Alumno', profesor:'Profesor', admin:'Administrador' }[r] || r; }
