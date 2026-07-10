/* ============================================================
   GLOBAL CLICK DELEGATION (data-action router)
   ============================================================ */
document.addEventListener('click', (e)=>{
  if(e.target.closest('[data-close]')){ closeModal(); return; }

  const actionEl = e.target.closest('[data-action]');
  if(!actionEl) return;
  const action = actionEl.dataset.action;
  const id = actionEl.dataset.id ? Number(actionEl.dataset.id) || actionEl.dataset.id : null;

  switch(action){
    case 'view-teacher': viewTeacherProfile(id); break;
    case 'edit-teacher-profile': editTeacherProfile(id); break;
    case 'save-teacher': saveTeacher(id); break;
    case 'open-manage-teachers': manageTeachers(); break;
    case 'create-teacher': showCreateTeacherForm(); break;
    case 'save-new-teacher': saveNewTeacher(); break;
    case 'delete-teacher': deleteTeacher(id); break;

    case 'view-subject': viewSubject(id); break;
    case 'edit-subject': editSubject(id); break;
    case 'save-subject': saveSubject(id); break;
    case 'manage-subjects': manageSubjects(); break;
    case 'create-subject': showCreateSubjectForm(); break;
    case 'save-new-subject': saveNewSubject(); break;
    case 'delete-subject': deleteSubject(id); break;
    case 'manage-offerings': manageOfferings(); break;
    case 'create-offering': createOfferingModal(); break;
    case 'save-offering': saveOffering(); break;
    case 'delete-offering': deleteOffering(id); break;
    case 'toggle-my-subjects': subjectFilters.mine = !subjectFilters.mine; LIST_PAGE_STATE.subjects = 1; render(); break;
    case 'toggle-my-teachers': teacherFilters.mine = !teacherFilters.mine; LIST_PAGE_STATE.teachers = 1; render(); break;

    case 'cal-prev': calendarState.month--; if(calendarState.month<0){calendarState.month=11;calendarState.year--;} render(); break;
    case 'cal-next': calendarState.month++; if(calendarState.month>11){calendarState.month=0;calendarState.year++;} render(); break;
    case 'open-create-note': createNoteModal(); break;
    case 'save-note': saveNote(); break;
    case 'edit-note': editNoteModal(id); break;
    case 'save-note-edit': saveNoteEdit(id); break;
    case 'delete-note': deleteNote(id); break;
    case 'open-group-calendar-upload': groupCalendarUploadModal(); break;
    case 'save-group-calendar-upload': saveGroupCalendarUpload(); break;
    case 'review-schedule': reviewSchedule(id); break;
    case 'publish-schedule': publishSchedule(id); break;
    case 'resolve-schedule-slot': resolveScheduleSlot(Number(actionEl.dataset.scheduleId), Number(actionEl.dataset.slotId)); break;
    case 'resolve-schedule-warning': resolveScheduleWarning(Number(actionEl.dataset.scheduleId), Number(actionEl.dataset.warningId)); break;
    case 'resolve-schedule-warnings': resolveScheduleWarnings(Number(actionEl.dataset.scheduleId), actionEl.dataset.warningIds); break;
    case 'view-day': viewDay(actionEl.dataset.date); break;
    case 'go-to-notice': goToCalendarDate(actionEl.dataset.date, true); break;

    case 'mail-folder': mailFolder = actionEl.dataset.folder; render(); break;
    case 'open-notification': openNotification(id); break;
    case 'mark-all-read': markAllNotificationsRead(); break;
    case 'create-notification': createNotificationModal(); break;
    case 'save-notification': saveNotification(); break;

    case 'create-user': createUserModal(); break;
    case 'save-user': saveUser(); break;
    case 'delete-user': deleteUser(id); break;
    case 'edit-user': editUserModal(id); break;
    case 'save-user-edit': saveUserEdit(id); break;
    case 'save-settings': saveSettings(); break;
    case 'create-faculty': createFacultyModal(); break;
    case 'save-new-faculty': saveNewFaculty(); break;
    case 'edit-faculty': editFacultyModal(id); break;
    case 'save-faculty-edit': saveFacultyEdit(id); break;
    case 'delete-faculty': deleteFaculty(id); break;

    case 'edit-my-profile': editMyProfileModal(); break;
    case 'save-my-profile': saveMyProfile(); break;
    case 'change-password': changePasswordModal(); break;
    case 'save-new-password': saveNewPassword(); break;

    case 'goto-home': navigate('home'); break;
    case 'goto-calendar': navigate('calendar'); break;
    case 'goto-calendar-detail': goToCalendarDate(actionEl.dataset.date, true); break;
    case 'goto-subjects': navigate('subjects'); break;
    case 'paginate-list':
      LIST_PAGE_STATE[actionEl.dataset.pageKey] = Number(actionEl.dataset.page) || 1;
      render();
      break;
  }
});

/* Filter bar listeners re-wired every render */
function wireViewEvents(){
  registerDsel('prof-filter-materia', (val)=>{ teacherFilters.subject = val; LIST_PAGE_STATE.teachers = 1; render(); });
  registerDsel('prof-filter-carrera', (val)=>{ teacherFilters.career = val; LIST_PAGE_STATE.teachers = 1; render(); });
  registerDsel('mat-filter-carrera', (val)=>{ subjectFilters.career = val; LIST_PAGE_STATE.subjects = 1; render(); });
  registerDsel('cal-month-select', (val)=>{ calendarState.month = Number(val); render(); });
  registerDsel('cal-year-select', (val)=>{ calendarState.year = Number(val); render(); });
  registerDsel('cal-schedule-group', (val)=>{ calendarScheduleGroupId = Number(val); render(); });

  const bell = $('#btn-bell');
  if(bell) bell.onclick = ()=>{ navigate('notifications'); };

  const darkToggle = $('#dark-mode-toggle');
  if(darkToggle) darkToggle.addEventListener('change', ()=>{
    applyTheme(darkToggle.checked ? 'dark' : 'light');
    toast('info', darkToggle.checked ? 'Modo oscuro activado' : 'Modo claro activado', 'Tu preferencia se guardó en este navegador.');
  });
}

function debounce(fn, wait){
  let t;
  return (...args)=>{ clearTimeout(t); t = setTimeout(()=>fn(...args), wait); };
}
