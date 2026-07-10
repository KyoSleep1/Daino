// API facade. View modules keep rendering from DB while all real writes go
// through this layer when mock data is disabled.
function normalizeApiBaseUrl(value){
  return String(value || 'https://api.daino.cloud').replace(/\/+$/, '');
}

function normalizeNote(note){
  if(!note) return note;
  return {
    ...note,
    date: String(note.date || '').slice(0, 10),
    time: note.time ? String(note.time).slice(0, 5) : '',
  };
}

function normalizeCalendar(calendar){
  if(!calendar) return calendar;
  return {
    ...calendar,
    groupId: Number(calendar.groupId),
    officialGroup: calendar.officialGroup || calendar.group || '',
    slots: calendar.slots || [],
    warnings: calendar.warnings || [],
  };
}

function normalizeUser(user){
  if(!user) return user;
  const existing = DB.users?.find(item=>Number(item.id) === Number(user.id));
  const normalized = {
    ...(DAINO_CONFIG.useMockData ? existing : {}),
    ...user,
    role: String(user.role || existing?.role || '').toLowerCase(),
  };
  if(!DAINO_CONFIG.useMockData) delete normalized.password;
  return normalized;
}

function normalizeBootstrap(payload){
  const data = payload || {};
  const offerings = data.courseOfferings || data.groups || [];
  const faculties = data.faculties || [];
  return {
    careers: faculties.map(f=>f.name),
    users: (data.users || []).map(normalizeUser),
    teachers: data.teachers || [],
    subjects: (data.subjects || []).map(subject=>({ ...subject, career:subject.career || '', term:subject.term || null })),
    groups: offerings.map(offering=>({
      ...offering,
      subjectId: offering.subjectId,
      teacherId: offering.teacherId,
      group: offering.group,
      students: offering.students || 0,
    })),
    studentGroups: data.studentGroups || [],
    enrollments: data.enrollments || [],
    groupCalendars: (data.schedules || data.groupCalendars || []).map(normalizeCalendar),
    notes: (data.notes || []).map(normalizeNote),
    faculties,
    academicPeriods: data.academicPeriods || [],
    activeAcademicPeriod: data.activeAcademicPeriod || null,
    registrationEnabled: data.registrationEnabled !== false,
    notifications: data.notifications || [],
  };
}

function applyBootstrapData(payload){
  const data = normalizeBootstrap(payload);
  CAREERS.splice(0, CAREERS.length, ...data.careers);
  DB.users = data.users;
  DB.teachers = data.teachers;
  DB.subjects = data.subjects;
  DB.groups = data.groups;
  DB.studentGroups = data.studentGroups;
  DB.enrollments = data.enrollments;
  DB.groupCalendars = data.groupCalendars;
  DB.notes = data.notes;
  DB.faculties = data.faculties;
  DB.academicPeriods = data.academicPeriods;
  DB.activeAcademicPeriod = data.activeAcademicPeriod;
  DB.registrationEnabled = data.registrationEnabled;
  DB.notifications = data.notifications;
}

function replaceById(items, item){
  const normalizedId = Number(item.id);
  const idx = items.findIndex(existing=>Number(existing.id) === normalizedId);
  if(idx >= 0) items[idx] = item;
  else items.push(item);
  return item;
}

function removeById(items, id){
  return items.filter(item=>Number(item.id) !== Number(id));
}

function apiErrorMessage(error){
  return error?.message || 'No se pudo completar la solicitud.';
}

const DAINO_SESSION_STORAGE_KEY = 'daino.session';

function storedDainoSession(){
  try{
    const value = window.localStorage.getItem(DAINO_SESSION_STORAGE_KEY);
    return value ? JSON.parse(value) : null;
  }catch(_error){
    return null;
  }
}

function persistDainoSession(accessToken, mockUserId=null){
  const session = accessToken
    ? { mode:'api', accessToken }
    : { mode:'mock', userId:Number(mockUserId) };
  try{ window.localStorage.setItem(DAINO_SESSION_STORAGE_KEY, JSON.stringify(session)); }
  catch(_error){}
}

function clearDainoSession(){
  try{ window.localStorage.removeItem(DAINO_SESSION_STORAGE_KEY); }
  catch(_error){}
}

async function dainoRequest(path, options={}){
  const init = {
    method: options.method || 'GET',
    headers: options.headers ? {...options.headers} : {},
    body: options.body,
  };

  if(options.json !== undefined){
    init.headers['Content-Type'] = 'application/json';
    init.body = JSON.stringify(options.json);
  }
  if(SESSION?.accessToken) init.headers.Authorization = `Bearer ${SESSION.accessToken}`;

  const response = await dainoFetch(path, init);
  const text = await response.text();
  let payload = null;
  if(text){
    try{ payload = JSON.parse(text); }
    catch(_error){ payload = text; }
  }

  if(!response.ok){
    if(response.status === 401) clearDainoSession();
    const details = Array.isArray(payload?.details) && payload.details.length ? ` ${payload.details.join(' ')}` : '';
    const error = new Error(`${payload?.message || payload || response.statusText}${details}`.trim());
    error.status = response.status;
    throw error;
  }

  return payload;
}

async function dainoFetch(path, init){
  const configuredBase = normalizeApiBaseUrl(DAINO_CONFIG.apiBaseUrl);
  try{
    return await fetch(`${configuredBase}${path}`, init);
  }catch(error){
    throw new Error(error?.message === 'Failed to fetch'
      ? 'No se pudo conectar con el servidor. Verifica que el backend este activo y que el PDF no exceda el limite permitido.'
      : error?.message || 'No se pudo conectar con el servidor.');
  }
}

async function refreshBootstrap(){
  if(DAINO_CONFIG.useMockData) return DB;
  const payload = await dainoRequest('/bootstrap');
  applyBootstrapData(payload);
  if(SESSION?.loggedIn && SESSION.user){
    const freshUser = DB.users.find(user=>Number(user.id) === Number(SESSION.user.id));
    if(freshUser) SESSION.user = freshUser;
  }
  return DB;
}

function createMockTeacherProfile(user, extras={}){
  return {
    id: user.id,
    name: user.name,
    email: user.email,
    academy: extras.academy || user.academy || 'Sin academia',
    careers: extras.careers || [],
    subjects: extras.subjects || [],
    bio: extras.bio || '',
    phone: extras.phone || '',
    active: user.active !== false,
  };
}

function syncMockTeacherFromUser(user){
  if(user.role !== 'teacher') return null;
  const existing = DB.teachers.find(teacher=>Number(teacher.id) === Number(user.id));
  const profile = {
    ...createMockTeacherProfile(user),
    ...existing,
    id: user.id,
    name: user.name,
    email: user.email,
    academy: user.academy || existing?.academy || 'Sin academia',
    active: user.active,
  };
  replaceById(DB.teachers, profile);
  return profile;
}

function recomputeMockTeacherMetadata(){
  DB.teachers = DB.users.filter(user=>user.role === 'teacher').map(user=>{
    const existing = DB.teachers.find(teacher=>Number(teacher.id) === Number(user.id));
    const groups = DB.groups.filter(group=>Number(group.teacherId) === Number(user.id));
    const subjects = groups.map(group=>DB.subjects.find(subject=>Number(subject.id) === Number(group.subjectId))).filter(Boolean);
    return {
      ...createMockTeacherProfile(user, existing),
      careers: [...new Set(subjects.map(subject=>subject.career).filter(Boolean))],
      subjects: [...new Set(subjects.map(subject=>subject.name).filter(Boolean))],
    };
  });
}

function mockAuthResponse(user){
  return { user, role:user.role };
}

function mockCreateUser(payload){
  const id = nextId(DB.users);
  const role = payload.role;
  const created = {
    id,
    name: payload.name,
    email: payload.email,
    password: payload.password || 'Temporal123',
    role,
    studentNumber: role === 'student' ? String(Date.now()).slice(-10) : null,
    career: '',
    term: null,
    academy: role === 'teacher' ? 'Sin academia' : null,
    active: true,
  };
  DB.users.push(created);
  syncMockTeacherFromUser(created);
  if(role === 'student' && payload.groupId) setStudentGroup(created.id, payload.groupId);
  return created;
}

function mockDeleteUser(id){
  const user = DB.users.find(item=>Number(item.id) === Number(id));
  if(!user) return;
  if(user.role === 'student'){
    const enrollment = studentGroupEnrollment(user.id);
    if(enrollment?.groupId) adjustAcademicGroupStudentCount(enrollment.groupId, -1);
    DB.enrollments = DB.enrollments.filter(item=>Number(item.studentId) !== Number(user.id));
  }
  if(user.role === 'teacher'){
    DB.teachers = removeById(DB.teachers, id);
    DB.groups.forEach(group=>{
      if(Number(group.teacherId) === Number(id)) group.teacherId = null;
    });
  }
  DB.users = removeById(DB.users, id);
}

function mockUpdateUser(id, payload){
  const user = DB.users.find(item=>Number(item.id) === Number(id));
  if(!user) throw new Error('El usuario no existe.');
  const { groupId, ...userPayload } = payload;
  const previousRole = user.role;
  const nextRole = userPayload.role || previousRole;

  if(previousRole === 'teacher' && nextRole !== 'teacher' && DB.groups.some(group=>Number(group.teacherId) === Number(user.id))){
    throw new Error('No se puede cambiar el rol de un profesor con materias asignadas.');
  }
  if(previousRole === 'student' && nextRole !== 'student'){
    const enrollment = studentGroupEnrollment(user.id);
    if(enrollment?.groupId) adjustAcademicGroupStudentCount(enrollment.groupId, -1);
    DB.enrollments = DB.enrollments.filter(item=>Number(item.studentId) !== Number(user.id));
  }
  if(previousRole === 'teacher' && nextRole !== 'teacher') DB.teachers = removeById(DB.teachers, user.id);

  Object.assign(user, userPayload, { role:nextRole });
  if(previousRole !== nextRole && nextRole === 'student'){
    user.studentNumber = String(Date.now()).slice(-10);
    user.career = '';
    user.term = null;
    user.academy = null;
  }
  if(previousRole !== nextRole && nextRole === 'teacher'){
    user.studentNumber = null;
    user.career = '';
    user.term = null;
    user.academy = 'Sin academia';
  }
  if(nextRole === 'student' && groupId) setStudentGroup(user.id, groupId);
  syncMockTeacherFromUser(user);
  recomputeMockTeacherMetadata();
  return user;
}

function mockDeleteSubject(id){
  DB.subjects = removeById(DB.subjects, id);
  const groupIds = DB.groups.filter(group=>Number(group.subjectId) === Number(id)).map(group=>Number(group.id));
  DB.groups = DB.groups.filter(group=>Number(group.subjectId) !== Number(id));
  DB.groupCalendars = (DB.groupCalendars || []).filter(calendar=>!groupIds.includes(Number(calendar.groupId)));
  recomputeMockTeacherMetadata();
}

function mockCalendarFromPdf(groupId, file){
  const group = DB.groups.find(item=>Number(item.id) === Number(groupId));
  const existing = (DB.groupCalendars || [])[0];
  const now = new Date().toISOString();
  return normalizeCalendar({
    id: nextId(DB.groupCalendars || []),
    groupId,
    sourceFilename: file?.name || 'horario-mock.pdf',
    period: 'periodo mock',
    program: 'Horario mock de desarrollo',
    officialGroup: group ? `Grupo ${group.group}` : String(groupId),
    tutor: '',
    sourcePage: 1,
    sourcePageCount: 1,
    uploadedAt: now,
    uploadedBy: SESSION.user?.id || null,
    warnings: ['Horario simulado porque los mock data no parsean PDF.'],
    slots: existing?.slots?.length ? existing.slots.slice(0, 10) : [],
  });
}

const DainoApi = {
  get useMockData(){ return DAINO_CONFIG.useMockData; },

  async bootstrap(){
    if(this.useMockData) return DB;
    return refreshBootstrap();
  },

  async me(){
    if(this.useMockData) return null;
    const response = await dainoRequest('/auth/me');
    return { user:normalizeUser(response.user), role:String(response.role).toLowerCase() };
  },

  async login(email, password){
    if(this.useMockData){
      const user = DB.users.find(item=>item.email.toLowerCase() === email.toLowerCase());
      if(!user || user.password !== password) throw new Error('Correo o contrasena incorrectos.');
      if(!user.active) throw new Error('Tu cuenta esta inactiva. Contacta al administrador.');
      return mockAuthResponse(user);
    }
    const response = await dainoRequest('/auth/login', { method:'POST', json:{ email, password } });
    replaceById(DB.users, normalizeUser(response.user));
    return { user:normalizeUser(response.user), role:String(response.role).toLowerCase(), accessToken:response.accessToken };
  },

  async register(payload){
    if(this.useMockData){
      const selectedGroup = DB.studentGroups.find(group=>Number(group.id) === Number(payload.groupId));
      const selectedOffering = DB.groups.find(group=>normalizeGroupLabel(group.group) === normalizeGroupLabel(selectedGroup?.group));
      const selectedSubject = DB.subjects.find(subject=>Number(subject.id) === Number(selectedOffering?.subjectId));
      const user = {
        id: nextId(DB.users),
        name: payload.name,
        email: payload.email,
        password: payload.password,
        role: 'student',
        studentNumber: String(Date.now()).slice(-10),
        career: selectedSubject?.career || '',
        term: selectedSubject?.term || null,
        active: true,
      };
      pendingRegistration = { ...user, groupId: Number(payload.groupId) };
      return { user, status:'pending_verification' };
    }
    return dainoRequest('/auth/register', { method:'POST', json:payload });
  },

  async verifyRegistration(email, code){
    if(this.useMockData){
      if(!pendingRegistration) throw new Error('No hay un registro pendiente para ese correo.');
      const { groupId, ...user } = pendingRegistration;
      if(!DB.users.some(item=>item.email.toLowerCase() === user.email.toLowerCase())){
        DB.users.push(user);
        setStudentGroup(user.id, groupId);
      }
      pendingRegistration = null;
      return mockAuthResponse(user);
    }
    const response = await dainoRequest('/auth/verify', { method:'POST', json:{ email, code } });
    return { user:normalizeUser(response.user), role:String(response.role).toLowerCase(), accessToken:response.accessToken };
  },

  async recoverPassword(payload){
    if(this.useMockData){
      const user = DB.users.find(item=>item.email.toLowerCase() === payload.email.toLowerCase());
      if(!user) throw new Error('No existe una cuenta con ese correo.');
      user.password = payload.password;
      return user;
    }
    return dainoRequest('/auth/recover-password', { method:'POST', json:payload });
  },

  async createUser(payload){
    if(this.useMockData) return mockCreateUser(payload);
    const user = normalizeUser(await dainoRequest('/users', { method:'POST', json:payload }));
    await refreshBootstrap();
    return user;
  },

  async updateUser(id, payload){
    if(this.useMockData){
      return mockUpdateUser(id, payload);
    }
    const user = normalizeUser(await dainoRequest(`/users/${id}`, { method:'PUT', json:payload }));
    await refreshBootstrap();
    return user;
  },

  async deleteUser(id){
    if(this.useMockData){ mockDeleteUser(id); return null; }
    await dainoRequest(`/users/${id}`, { method:'DELETE' });
    await refreshBootstrap();
    return null;
  },

  async updateStudentGroup(userId, groupId){
    if(this.useMockData) return setStudentGroup(userId, groupId);
    const enrollment = await dainoRequest(`/users/${userId}/group`, {
      method:'PATCH',
      json:{ facultyId:studentGroupById(groupId)?.facultyId, groupId },
    });
    await refreshBootstrap();
    return enrollment;
  },

  async updateProfile(id, payload){
    if(this.useMockData){
      const user = DB.users.find(item=>Number(item.id) === Number(id));
      Object.assign(user, payload);
      syncMockTeacherFromUser(user);
      return user;
    }
    const user = normalizeUser(await dainoRequest(`/users/${id}/profile`, { method:'PATCH', json:payload }));
    await refreshBootstrap();
    return user;
  },

  async updateSettings(payload){
    if(this.useMockData){ DB.registrationEnabled = payload.registrationEnabled; return payload; }
    const settings = await dainoRequest('/settings', { method:'PATCH', json:payload });
    DB.registrationEnabled = settings.registrationEnabled;
    const registerLink=document.querySelector('[data-goto="register"]');
    if(registerLink) registerLink.hidden=!settings.registrationEnabled;
    return settings;
  },

  async changePassword(id, payload){
    if(this.useMockData){
      const user = DB.users.find(item=>Number(item.id) === Number(id));
      if(!user || user.password !== payload.currentPassword) throw new Error('La contrasena actual no es correcta.');
      user.password = payload.password;
      return user;
    }
    return dainoRequest(`/users/${id}/password`, { method:'PATCH', json:payload });
  },

  async createTeacher(payload){
    if(this.useMockData){
      const user = mockCreateUser({ name:payload.name, email:payload.email, role:'teacher' });
      user.academy = payload.academy;
      return syncMockTeacherFromUser(user);
    }
    const teacher = await dainoRequest('/teachers', { method:'POST', json:payload });
    await refreshBootstrap();
    return teacher;
  },

  async updateTeacher(id, payload){
    if(this.useMockData){
      const teacher = DB.teachers.find(item=>Number(item.id) === Number(id));
      Object.assign(teacher, payload);
      const user = DB.users.find(item=>Number(item.id) === Number(id));
      if(user) Object.assign(user, { name:payload.name, email:payload.email, academy:payload.academy });
      recomputeMockTeacherMetadata();
      return teacher;
    }
    const teacher = await dainoRequest(`/teachers/${id}`, { method:'PUT', json:payload });
    await refreshBootstrap();
    return teacher;
  },

  async deleteTeacher(id){
    if(this.useMockData){ mockDeleteUser(id); recomputeMockTeacherMetadata(); return null; }
    await dainoRequest(`/teachers/${id}`, { method:'DELETE' });
    await refreshBootstrap();
    return null;
  },

  async createSubject(payload){
    if(this.useMockData){
      const created = { id:nextId(DB.subjects), credits:6, description:'', ...payload };
      DB.subjects.push(created);
      return created;
    }
    const subject = await dainoRequest('/subjects', { method:'POST', json:payload });
    await refreshBootstrap();
    return subject;
  },

  async updateSubject(id, payload){
    if(this.useMockData){
      const subject = DB.subjects.find(item=>Number(item.id) === Number(id));
      Object.assign(subject, payload);
      return subject;
    }
    const subject = await dainoRequest(`/subjects/${id}`, { method:'PUT', json:payload });
    await refreshBootstrap();
    return subject;
  },

  async deleteSubject(id){
    if(this.useMockData){ mockDeleteSubject(id); return null; }
    await dainoRequest(`/subjects/${id}`, { method:'DELETE' });
    await refreshBootstrap();
    return null;
  },

  async createCourseOffering(payload){
    if(this.useMockData){
      const group = studentGroupById(payload.groupId);
      const created = { id:nextId(DB.groups), ...payload, group:group?.group || '', students:0 };
      DB.groups.push(created);
      return created;
    }
    const offering = await dainoRequest('/course-offerings', { method:'POST', json:payload });
    await refreshBootstrap();
    return offering;
  },

  async deleteCourseOffering(id){
    if(this.useMockData){ DB.groups = removeById(DB.groups, id); return null; }
    await dainoRequest(`/course-offerings/${id}`, { method:'DELETE' });
    await refreshBootstrap();
    return null;
  },

  async createFaculty(payload){
    if(this.useMockData){
      const created = { id:nextId(DB.faculties), ...payload };
      DB.faculties.push(created);
      return created;
    }
    const faculty = await dainoRequest('/faculties', { method:'POST', json:payload });
    await refreshBootstrap();
    return faculty;
  },

  async updateFaculty(id, payload){
    if(this.useMockData){
      const faculty = DB.faculties.find(item=>Number(item.id) === Number(id));
      Object.assign(faculty, payload);
      return faculty;
    }
    const faculty = await dainoRequest(`/faculties/${id}`, { method:'PUT', json:payload });
    await refreshBootstrap();
    return faculty;
  },

  async deleteFaculty(id){
    if(this.useMockData){ DB.faculties = removeById(DB.faculties, id); return null; }
    await dainoRequest(`/faculties/${id}`, { method:'DELETE' });
    await refreshBootstrap();
    return null;
  },

  async createNote(payload){
    if(this.useMockData){
      const note = normalizeNote({ id:nextId(DB.notes), ...payload });
      DB.notes.push(note);
      return note;
    }
    const { userId, ...request } = payload;
    const note = normalizeNote(await dainoRequest('/notes', { method:'POST', json:request }));
    replaceById(DB.notes, note);
    return note;
  },

  async updateNote(id, payload){
    if(this.useMockData){
      const note = DB.notes.find(item=>Number(item.id) === Number(id));
      Object.assign(note, normalizeNote(payload));
      return note;
    }
    const { userId, ...request } = payload;
    const note = normalizeNote(await dainoRequest(`/notes/${id}`, { method:'PUT', json:request }));
    replaceById(DB.notes, note);
    return note;
  },

  async deleteNote(id){
    if(this.useMockData){ DB.notes = removeById(DB.notes, id); return null; }
    await dainoRequest(`/notes/${id}`, { method:'DELETE' });
    DB.notes = removeById(DB.notes, id);
    return null;
  },

  async uploadSchedules(file, periodId){
    if(this.useMockData){
      const groupId=DB.studentGroups[0]?.id;
      const calendar = mockCalendarFromPdf(groupId, file);
      upsertGroupCalendar(calendar);
      return {schedules:[calendar],warnings:[]};
    }
    const body = new FormData();
    body.append('file', file);
    if(periodId) body.append('periodId', periodId);
    const result = await dainoRequest('/schedules/upload', { method:'POST', body });
    const schedules=(result.schedules||[]).map(normalizeCalendar);
    schedules.forEach(upsertGroupCalendar);
    return {schedules,warnings:result.warnings||[]};
  },

  async resolveScheduleSlot(scheduleId, slotId, courseOfferingId, room){
    if(this.useMockData) return null;
    const schedule = normalizeCalendar(await dainoRequest(`/schedules/${scheduleId}/slots/${slotId}`, { method:'PATCH', json:{ courseOfferingId, room } }));
    upsertGroupCalendar(schedule); return schedule;
  },

  async resolveScheduleWarning(scheduleId, warningId){
    if(this.useMockData) return null;
    const schedule = normalizeCalendar(await dainoRequest(`/schedules/${scheduleId}/warnings/${warningId}/resolve`, { method:'PATCH' }));
    upsertGroupCalendar(schedule); return schedule;
  },

  async publishSchedule(scheduleId){
    if(this.useMockData) return null;
    const schedule = normalizeCalendar(await dainoRequest(`/schedules/${scheduleId}/publish`, { method:'PATCH' }));
    upsertGroupCalendar(schedule); return schedule;
  },

  async createNotification(payload){
    if(this.useMockData){
      const created={id:nextId(DB.notifications),sender:SESSION.user?.name || 'Sistema Daino',subject:payload.title,preview:payload.message,type:payload.type,read:false};
      DB.notifications.unshift(created); return created;
    }
    const notification = await dainoRequest('/notifications', { method:'POST', json:payload });
    await refreshBootstrap(); return notification;
  },

  async openNotification(id){
    if(this.useMockData){
      const notification = DB.notifications.find(item=>Number(item.id) === Number(id));
      if(notification) notification.read = true;
      return notification;
    }
    const notification = await dainoRequest(`/notifications/${id}/read`, { method:'PATCH' });
    replaceById(DB.notifications, notification);
    return notification;
  },

  async markAllNotificationsRead(){
    if(this.useMockData){
      DB.notifications.forEach(notification=>{ notification.read = true; });
      return null;
    }
    await dainoRequest('/notifications/read-all', { method:'PATCH' });
    DB.notifications.forEach(notification=>{ notification.read = true; });
    return null;
  },
};

async function initializeDainoData(){
  if(DAINO_CONFIG.useMockData) return DB;
  try{
    applyBootstrapData(await dainoRequest('/bootstrap/catalog'));
  }catch(error){
    // A missing or expired session must leave the public login page usable.
    if(error.status !== 401 && error.status !== 403) throw error;
  }
  return DB;
}
