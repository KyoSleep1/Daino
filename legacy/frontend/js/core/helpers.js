  // ============================================================
// Daino — Application logic (frontend prototype without a real backend)
// ============================================================

/* ---------- Helpers ---------- */
const $ = (sel, ctx=document) => ctx.querySelector(sel);
const $$ = (sel, ctx=document) => Array.from(ctx.querySelectorAll(sel));
const initials = (name) => name.split(' ').filter(w=>w.length>1 || /[A-Za-zÁ-ú]/.test(w)).slice(0,2).map(w=>w[0]).join('').toUpperCase();
const LIST_PAGE_SIZE = 6;
const LIST_PAGE_STATE = { subjects:1, teachers:1, users:1 };

const LEGACY_ICON_NAMES = {
  '🏠':'house','👨‍🏫':'presentation','📚':'book-open','📅':'calendar-days','🔔':'bell','👥':'users',
  '⚙️':'settings','👤':'user','🚪':'log-out','🏛️':'landmark','✏️':'pencil','🗑️':'trash-2',
  '📝':'notebook-pen','📢':'megaphone','🎓':'graduation-cap','🌙':'moon','🔒':'lock-keyhole',
  '🔍':'search','📭':'inbox','🗓️':'calendar-x','⚠️':'triangle-alert','✓':'circle-check','✕':'x',
  '📥':'inbox','🔵':'circle','✔️':'check-check','🎉':'party-popper','📘':'book-open','☰':'menu',
  '‹':'chevron-left','›':'chevron-right','▾':'chevron-down','👋':'hand','🛠':'wrench',
  '📄':'file-text','📎':'paperclip','⏰':'clock','📍':'map-pin','✉️':'mail','➕':'plus'
};
function icon(name, className=''){
  const resolved = LEGACY_ICON_NAMES[name] || name;
  return `<i data-lucide="${resolved}" class="app-icon ${className}" aria-hidden="true"></i>`;
}
function refreshIcons(root=document){
  const walker=document.createTreeWalker(root,NodeFilter.SHOW_TEXT);
  const nodes=[]; let node;
  while((node=walker.nextNode())) if(Object.keys(LEGACY_ICON_NAMES).some(token=>node.nodeValue.includes(token))) nodes.push(node);
  nodes.forEach(textNode=>{
    const fragment=document.createDocumentFragment();
    const pattern=new RegExp(`(${Object.keys(LEGACY_ICON_NAMES).sort((a,b)=>b.length-a.length).map(token=>token.replace(/[.*+?^${}()|[\]\\]/g,'\\$&')).join('|')})`,'g');
    textNode.nodeValue.split(pattern).filter(Boolean).forEach(part=>{
      const name=LEGACY_ICON_NAMES[part];
      if(!name) fragment.appendChild(document.createTextNode(part));
      else { const holder=document.createElement('span'); holder.innerHTML=icon(name); fragment.appendChild(holder.firstChild); }
    });
    textNode.replaceWith(fragment);
  });
  if(window.lucide) window.lucide.createIcons({root,attrs:{'stroke-width':1.8}});
}

function clampPage(page, totalItems, pageSize=LIST_PAGE_SIZE){
  const totalPages = Math.max(1, Math.ceil(totalItems / pageSize));
  return Math.min(Math.max(1, Number(page) || 1), totalPages);
}

function pageSlice(items, page, pageSize=LIST_PAGE_SIZE){
  const safePage = clampPage(page, items.length, pageSize);
  return items.slice((safePage - 1) * pageSize, safePage * pageSize);
}

function paginationHTML(key, page, totalItems, pageSize=LIST_PAGE_SIZE){
  if(totalItems <= pageSize) return '';
  const safePage = clampPage(page, totalItems, pageSize);
  const totalPages = Math.ceil(totalItems / pageSize);
  return `<div class="pagination-bar" aria-label="Paginación">
    <span>${(safePage - 1) * pageSize + 1}-${Math.min(safePage * pageSize, totalItems)} de ${totalItems}</span>
    <div class="pagination-actions">
      <button class="icon-action" data-action="paginate-list" data-page-key="${key}" data-page="${safePage - 1}" ${safePage === 1 ? 'disabled' : ''} title="Página anterior">${icon('chevron-left')}</button>
      <strong>${safePage} / ${totalPages}</strong>
      <button class="icon-action" data-action="paginate-list" data-page-key="${key}" data-page="${safePage + 1}" ${safePage === totalPages ? 'disabled' : ''} title="Página siguiente">${icon('chevron-right')}</button>
    </div>
  </div>`;
}

function toast(type, title, msg){
  const root = $('#toast-root');
  const el = document.createElement('div');
  el.className = `toast ${type}`;
  el.innerHTML = `<span class="toast-ico" aria-hidden="true"></span><div><strong>${title}</strong><span>${msg||''}</span></div>`;
  root.appendChild(el);
  refreshIcons(el);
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

function sameGroupLabel(left, right){
  return normalizeGroupLabel(left) === normalizeGroupLabel(right);
}

function studentGroupById(groupId){
  return (DB.studentGroups || []).find(g=>Number(g.id) === Number(groupId));
}

function courseGroupById(groupId){
  return DB.groups.find(g=>Number(g.id) === Number(groupId));
}

function sameCourseAcademicGroup(leftGroupId, rightGroupId){
  const left = studentGroupById(leftGroupId) || courseGroupById(leftGroupId);
  const right = studentGroupById(rightGroupId) || courseGroupById(rightGroupId);
  return !!left && !!right && sameGroupLabel(left.group, right.group);
}

function sameStudentCourseGroup(studentGroupId, courseGroupId){
  const studentGroup = studentGroupById(studentGroupId);
  const courseGroup = courseGroupById(courseGroupId);
  return !!studentGroup && !!courseGroup && sameGroupLabel(studentGroup.group, courseGroup.group);
}

function academicGroupOptions(){
  if((DB.studentGroups || []).length){
    return DB.studentGroups.map(g=>({ value:g.id, label:`Grupo ${g.group}` }));
  }
  const seen = new Set();
  return DB.groups.filter(g=>{
    const key = normalizeGroupLabel(g.group);
    if(seen.has(key)) return false;
    seen.add(key);
    return true;
  }).map(g=>({ value:g.id, label:`Grupo ${g.group}` }));
}

function courseGroupOptions(){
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
  return enrollment?.groupId ? studentGroupById(enrollment.groupId) || courseGroupById(enrollment.groupId) : null;
}

function academicSubjectIdsForGroup(groupId){
  const group = studentGroupById(groupId) || courseGroupById(groupId);
  if(!group) return new Set();
  return new Set(DB.groups.filter(g=>sameGroupLabel(g.group, group.group)).map(g=>g.subjectId));
}

function academicTeacherIdsForGroup(groupId){
  const group = studentGroupById(groupId) || courseGroupById(groupId);
  if(!group) return new Set();
  return new Set(DB.groups
    .filter(g=>sameGroupLabel(g.group, group.group) && g.teacherId)
    .map(g=>g.teacherId));
}

function setStudentGroup(userId, groupId){
  const user = DB.users.find(u=>u.id===userId);
  const group = studentGroupById(groupId) || courseGroupById(groupId);
  if(!user || !group) return null;
  const courseGroup = DB.groups.find(g=>sameGroupLabel(g.group, group.group));
  const subject = DB.subjects.find(m=>m.id===courseGroup?.subjectId);
  const current = studentGroupEnrollment(userId);
  if(current && current.groupId && !sameGroupLabel(assignedStudentGroup(userId)?.group, group.group)){
    adjustAcademicGroupStudentCount(current.groupId, -1);
  }
  if(!current){
    DB.enrollments.push({ studentId:userId, groupId:group.id, career:subject?.career || user.career || '' });
    adjustAcademicGroupStudentCount(group.id, 1);
  }else{
    if(!current.groupId || !sameGroupLabel(assignedStudentGroup(userId)?.group, group.group)) adjustAcademicGroupStudentCount(group.id, 1);
    current.groupId = group.id;
    current.career = subject?.career || current.career || user.career || '';
  }
  user.career = subject?.career || user.career || '';
  user.term = subject?.term || user.term || null;
  return studentGroupEnrollment(userId);
}

function adjustAcademicGroupStudentCount(groupId, delta){
  const group = studentGroupById(groupId) || courseGroupById(groupId);
  if(!group) return;
  DB.groups
    .filter(g=>sameGroupLabel(g.group, group.group))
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
    return (DB.groupCalendars || []).filter(calendar=>teacherGroups.some(g=>sameCourseAcademicGroup(g.id, calendar.groupId)));
  }
  const enrollment = studentGroupEnrollment(SESSION.user.id);
  return (DB.groupCalendars || []).filter(calendar=>enrollment?.groupId && sameStudentCourseGroup(enrollment.groupId, calendar.groupId));
}

function upsertGroupCalendar(calendar){
  DB.groupCalendars = DB.groupCalendars || [];
  const idx = DB.groupCalendars.findIndex(existing=>Number(existing.groupId)===Number(calendar.groupId));
  if(idx >= 0) DB.groupCalendars[idx] = calendar;
  else DB.groupCalendars.push(calendar);
}
