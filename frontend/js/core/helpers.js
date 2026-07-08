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
function normalizeNombre(raw){
  const collapsed = raw.replace(/\s+/g,' ').trim();
  return collapsed.split(' ').map(w=>{
    if(!w) return w;
    return w.split('-').map(part=>{
      if(!part) return part;
      return part.charAt(0).toLocaleUpperCase('es') + part.slice(1).toLocaleLowerCase('es');
    }).join('-');
  }).join(' ');
}

function validateNombre(raw){
  const collapsed = (raw||'').replace(/\s+/g,' ').trim();
  if(!collapsed) return { valid:false, message:'Escribe tu nombre completo.' };
  if(collapsed.length < 8) return { valid:false, message:'El nombre debe tener al menos 8 caracteres.' };
  if(collapsed.length > 80) return { valid:false, message:'El nombre no puede superar los 80 caracteres.' };
  const validChars = /^[A-Za-zÁÉÍÓÚáéíóúÑñÜü' -]+$/;
  if(!validChars.test(collapsed)) return { valid:false, message:'Solo se permiten letras, espacios, guiones y apóstrofes (sin números ni símbolos).' };
  const wordCount = collapsed.split(' ').filter(Boolean).length;
  if(wordCount < 3) return { valid:false, message:'Escribe tu nombre completo (mínimo 3 palabras).' };
  return { valid:true, message:'', normalized: normalizeNombre(collapsed) };
}

// Live-collapse of double spaces while typing a name field
function wireNombreAutoClean(inputId){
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
  return DB.inscripciones.find(i=>i.alumnoId===userId && i.materiaId===subjectId);
}

function studentEnrollments(userId){
  return DB.inscripciones.filter(i=>i.alumnoId===userId);
}

function enrolledSubjectIds(userId){
  return new Set(studentEnrollments(userId).map(i=>i.materiaId));
}

function enrolledTeacherIds(userId){
  const ids = new Set();
  studentEnrollments(userId).forEach(enrollment=>{
    DB.grupos
      .filter(g=>g.materiaId===enrollment.materiaId && (!enrollment.grupoId || g.id===enrollment.grupoId))
      .forEach(g=>{ if(g.profesorId) ids.add(g.profesorId); });
  });
  return ids;
}

function eventGroup(ev){
  if(ev.grupoId) return DB.grupos.find(g=>g.id===ev.grupoId);
  const title = (ev.titulo||'').toLowerCase();
  return DB.grupos.find(g=>{
    const subject = DB.materias.find(m=>m.id===g.materiaId);
    return subject && title.includes(g.grupo.toLowerCase()) && title.includes(subject.nombre.toLowerCase());
  });
}

function eventSubject(ev){
  if(ev.materiaId) return DB.materias.find(m=>m.id===ev.materiaId);
  const group = eventGroup(ev);
  if(group) return DB.materias.find(m=>m.id===group.materiaId);
  const title = (ev.titulo||'').toLowerCase();
  return DB.materias.find(m=>title.includes(m.nombre.toLowerCase()));
}

function eventBelongsToTeacher(ev, teacherId){
  if(ev.tipo !== 'evento') return false;
  if(ev.profesorId && ev.profesorId !== teacherId) return false;
  const group = eventGroup(ev);
  if(group) return group.profesorId === teacherId;
  const subject = eventSubject(ev);
  if(subject) return DB.grupos.some(g=>g.profesorId===teacherId && g.materiaId===subject.id);
  return ev.profesorId === teacherId;
}

function eventVisibleToStudent(ev, userId){
  if(ev.tipo !== 'evento') return false;
  const enrollments = studentEnrollments(userId);
  if(ev.grupoId){
    const group = eventGroup(ev);
    return enrollments.some(i=>i.grupoId===ev.grupoId || (!i.grupoId && group && i.materiaId===group.materiaId));
  }
  if(ev.materiaId) return !!studentEnrollment(userId, ev.materiaId);
  const subject = eventSubject(ev);
  if(subject) return !!studentEnrollment(userId, subject.id);
  return true;
}

function eventTimingLabel(ev){
  const todayISO = new Date().toISOString().slice(0,10);
  return ev.fecha === todayISO && ev.hora ? ev.hora : formatDate(ev.fecha);
}

function describeEventAssignment(ev){
  const subject = eventSubject(ev);
  const group = eventGroup(ev);
  const room = ev.salon ? ` · Salón ${ev.salon}` : '';
  if(subject && group) return `${subject.nombre} · Grupo ${group.grupo}${room}`;
  if(subject) return `${subject.nombre}${room}`;
  return ev.creador || 'DAINO';
}
