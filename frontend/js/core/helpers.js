  // ============================================================
// DAINO — App logic (prototipo frontend, sin backend real)
// ============================================================

/* ---------- Helpers ---------- */
const $ = (sel, ctx=document) => ctx.querySelector(sel);
const $$ = (sel, ctx=document) => Array.from(ctx.querySelectorAll(sel));
const initials = (name) => name.split(' ').filter(w=>w.length>1 || /[A-Za-zÁ-ú]/.test(w)).slice(0,2).map(w=>w[0]).join('').toUpperCase();

function toast(type, title, msg){
  const root = $('#toast-root');
  const el = document.createElement('div');
  el.className = `toast ${type}`;
  const icon = { success:'✅', error:'⚠️', warn:'🔔', info:'ℹ️' }[type] || 'ℹ️';
  el.innerHTML = `<span class="toast-ico">${icon}</span><div><strong>${title}</strong><span>${msg||''}</span></div>`;
  root.appendChild(el);
  setTimeout(()=>{ el.classList.add('hide'); setTimeout(()=>el.remove(), 260); }, 3800);
}

function setError(inputId, msg){
  const input = document.getElementById(inputId);
  const errEl = document.querySelector(`[data-error-for="${inputId}"]`);
  if(input) input.classList.toggle('invalid', !!msg);
  if(input && !msg) input.classList.add('valid');
  if(errEl) errEl.textContent = msg || '';
}

/* ---- Email validation: must be a real-looking address on @upsin.edu.mx ---- */
function validateEmailUpsin(raw){
  const v = (raw||'').trim();
  if(!v) return { valid:false, message:'Escribe tu correo institucional.' };
  const generalRe = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
  if(!generalRe.test(v)) return { valid:false, message:'Ese correo no es válido.' };
  const domain = v.split('@')[1].toLowerCase();
  if(domain !== EMAIL_DOMAIN) return { valid:false, message:`Ese correo no es válido como correo institucional de UPSIN. Usa tu correo @${EMAIL_DOMAIN}.` };
  return { valid:true, message:'' };
}

/* ---- Nombre completo validation + auto-normalization ---- */
function normalizeName(raw){
  const collapsed = raw.replace(/\s+/g,' ').trim();
  return collapsed.split(' ').map(w=>{
    if(!w) return w;
    return w.split('-').map(part=>{
      if(!part) return part;
      return part.charAt(0).toLocaleUpperCase('es') + part.slice(1).toLocaleLowerCase('es');
    }).join('-');
  }).join(' ');
}

function validateName(raw){
  const collapsed = (raw||'').replace(/\s+/g,' ').trim();
  if(!collapsed) return { valid:false, message:'Escribe tu nombre completo.' };
  if(collapsed.length < 8) return { valid:false, message:'El nombre debe tener al menos 8 caracteres.' };
  if(collapsed.length > 80) return { valid:false, message:'El nombre no puede superar los 80 caracteres.' };
  const validChars = /^[A-Za-zÁÉÍÓÚáéíóúÑñÜü' -]+$/;
  if(!validChars.test(collapsed)) return { valid:false, message:'Solo se permiten letras, espacios, guiones y apóstrofes (sin números ni símbolos).' };
  const wordCount = collapsed.split(' ').filter(Boolean).length;
  if(wordCount < 3) return { valid:false, message:'Escribe tu nombre completo (mínimo 3 palabras).' };
  return { valid:true, message:'', normalized: normalizeName(collapsed) };
}

// Live-collapse of double spaces while typing a name field
function wireNameAutoClean(inputId){
  const el = document.getElementById(inputId);
  if(!el || el.dataset.autocleanWired) return;
  el.dataset.autocleanWired = '1';
  el.addEventListener('input', ()=>{
    const cursor = el.selectionStart;
    const before = el.value;
    const after = before.replace(/ {2,}/g,' ');
    if(before !== after){
      el.value = after;
      const diff = before.length - after.length;
      el.selectionStart = el.selectionEnd = Math.max(0, cursor - diff);
    }
  });
}

function nextId(items){
  return Math.max(0, ...items.map(item=>Number(item.id)||0)) + 1;
}

function normalizeGroupLabel(value){
  return String(value||'').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'').replace(/[^a-z0-9-]/g,'');
}

function sameAcademicGroup(leftGroupId, rightGroupId){
  const left = DB.groups.find(g=>g.id===Number(leftGroupId));
  const right = DB.groups.find(g=>g.id===Number(rightGroupId));
  return !!left && !!right && normalizeGroupLabel(left.group) === normalizeGroupLabel(right.group);
}

function academicGroupOptions(){
  const seen = new Set();
  return DB.groups.filter(g=>{
    const key = normalizeGroupLabel(g.group);
    if(seen.has(key)) return false;
    seen.add(key);
    return true;
  }).map(g=>({ value:g.id, label:`Grupo ${g.group}` }));
}

function studentGroupEnrollment(userId){
  return DB.enrollments.find(i=>i.studentId===userId);
}

function assignedStudentGroup(userId){
  const enrollment = studentGroupEnrollment(userId);
  return enrollment?.groupId ? DB.groups.find(g=>g.id===enrollment.groupId) : null;
}

function academicSubjectIdsForGroup(groupId){
  const group = DB.groups.find(g=>g.id===Number(groupId));
  if(!group) return new Set();
  return new Set(DB.groups.filter(g=>normalizeGroupLabel(g.group)===normalizeGroupLabel(group.group)).map(g=>g.subjectId));
}

function academicTeacherIdsForGroup(groupId){
  const group = DB.groups.find(g=>g.id===Number(groupId));
  if(!group) return new Set();
  return new Set(DB.groups
    .filter(g=>normalizeGroupLabel(g.group)===normalizeGroupLabel(group.group) && g.teacherId)
    .map(g=>g.teacherId));
}

function setStudentGroup(userId, groupId){
  const user = DB.users.find(u=>u.id===userId);
  const group = DB.groups.find(g=>g.id===Number(groupId));
  if(!user || !group) return null;
  const subject = DB.subjects.find(m=>m.id===group.subjectId);
  const current = studentGroupEnrollment(userId);
  if(current && current.groupId && !sameAcademicGroup(current.groupId, group.id)){
    adjustAcademicGroupStudentCount(current.groupId, -1);
  }
  if(!current){
    DB.enrollments.push({ studentId:userId, groupId:group.id, career:subject?.career || user.career || '' });
    adjustAcademicGroupStudentCount(group.id, 1);
  }else{
    if(!current.groupId || !sameAcademicGroup(current.groupId, group.id)) adjustAcademicGroupStudentCount(group.id, 1);
    current.groupId = group.id;
    current.career = subject?.career || current.career || user.career || '';
  }
  user.career = subject?.career || user.career || '';
  user.term = subject?.term || user.term || null;
  return studentGroupEnrollment(userId);
}

function adjustAcademicGroupStudentCount(groupId, delta){
  const group = DB.groups.find(g=>g.id===Number(groupId));
  if(!group) return;
  DB.groups
    .filter(g=>normalizeGroupLabel(g.group)===normalizeGroupLabel(group.group))
    .forEach(g=>{ g.students = Math.max(0, (g.students||0) + delta); });
}

function studentEnrollment(userId, subjectId){
  const enrollment = studentGroupEnrollment(userId);
  if(!enrollment?.groupId) return null;
  return academicSubjectIdsForGroup(enrollment.groupId).has(subjectId) ? {...enrollment, subjectId} : null;
}

function studentEnrollments(userId){
  const enrollment = studentGroupEnrollment(userId);
  if(!enrollment?.groupId) return [];
  return [...academicSubjectIdsForGroup(enrollment.groupId)].map(subjectId=>({...enrollment, subjectId}));
}

function enrolledSubjectIds(userId){
  return new Set(studentEnrollments(userId).map(i=>i.subjectId));
}

function enrolledTeacherIds(userId){
  const enrollment = studentGroupEnrollment(userId);
  return enrollment?.groupId ? academicTeacherIdsForGroup(enrollment.groupId) : new Set();
}

function visibleGroupCalendarsForSession(){
  if(SESSION.role === 'admin') return DB.groupCalendars || [];
  if(SESSION.role === 'teacher'){
    const teacherGroups = DB.groups.filter(g=>g.teacherId===SESSION.user.id);
    return (DB.groupCalendars || []).filter(calendar=>teacherGroups.some(g=>sameAcademicGroup(g.id, calendar.groupId)));
  }
  const enrollment = studentGroupEnrollment(SESSION.user.id);
  return (DB.groupCalendars || []).filter(calendar=>enrollment?.groupId && sameAcademicGroup(enrollment.groupId, calendar.groupId));
}

function upsertGroupCalendar(calendar){
  DB.groupCalendars = DB.groupCalendars || [];
  const idx = DB.groupCalendars.findIndex(existing=>sameAcademicGroup(existing.groupId, calendar.groupId));
  if(idx >= 0) DB.groupCalendars[idx] = calendar;
  else DB.groupCalendars.push(calendar);
}
