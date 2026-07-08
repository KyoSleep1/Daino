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

function studentEnrollment(userId, subjectId){
  return DB.enrollments.find(i=>i.studentId===userId && i.subjectId===subjectId);
}

function studentEnrollments(userId){
  return DB.enrollments.filter(i=>i.studentId===userId);
}

function enrolledSubjectIds(userId){
  return new Set(studentEnrollments(userId).map(i=>i.subjectId));
}

function enrolledTeacherIds(userId){
  const ids = new Set();
  studentEnrollments(userId).forEach(enrollment=>{
    DB.groups
      .filter(g=>g.subjectId===enrollment.subjectId && (!enrollment.groupId || g.id===enrollment.groupId))
      .forEach(g=>{ if(g.teacherId) ids.add(g.teacherId); });
  });
  return ids;
}

function eventGroup(ev){
  if(ev.groupId) return DB.groups.find(g=>g.id===ev.groupId);
  const title = (ev.title||'').toLowerCase();
  return DB.groups.find(g=>{
    const subject = DB.subjects.find(m=>m.id===g.subjectId);
    return subject && title.includes(g.group.toLowerCase()) && title.includes(subject.name.toLowerCase());
  });
}

function eventSubject(ev){
  if(ev.subjectId) return DB.subjects.find(m=>m.id===ev.subjectId);
  const group = eventGroup(ev);
  if(group) return DB.subjects.find(m=>m.id===group.subjectId);
  const title = (ev.title||'').toLowerCase();
  return DB.subjects.find(m=>title.includes(m.name.toLowerCase()));
}

function eventBelongsToTeacher(ev, teacherId){
  if(ev.type !== 'event') return false;
  if(ev.teacherId && ev.teacherId !== teacherId) return false;
  const group = eventGroup(ev);
  if(group) return group.teacherId === teacherId;
  const subject = eventSubject(ev);
  if(subject) return DB.groups.some(g=>g.teacherId===teacherId && g.subjectId===subject.id);
  return ev.teacherId === teacherId;
}

function eventVisibleToStudent(ev, userId){
  if(ev.type !== 'event') return false;
  const enrollments = studentEnrollments(userId);
  if(ev.groupId){
    const group = eventGroup(ev);
    return enrollments.some(i=>i.groupId===ev.groupId || (!i.groupId && group && i.subjectId===group.subjectId));
  }
  if(ev.subjectId) return !!studentEnrollment(userId, ev.subjectId);
  const subject = eventSubject(ev);
  if(subject) return !!studentEnrollment(userId, subject.id);
  return true;
}

function eventTimingLabel(ev){
  const todayISO = new Date().toISOString().slice(0,10);
  return ev.date === todayISO && ev.time ? ev.time : formatDate(ev.date);
}

function describeEventAssignment(ev){
  const subject = eventSubject(ev);
  const group = eventGroup(ev);
  const room = ev.room ? ` · Salón ${ev.room}` : '';
  if(subject && group) return `${subject.name} · Grupo ${group.group}${room}`;
  if(subject) return `${subject.name}${room}`;
  return ev.creator || 'DAINO';
}
