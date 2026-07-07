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

/* ============================================================
   AUTH SCREEN ROUTER
   ============================================================ */
let pendingEmail = '';

function showAuthScreen(name){
  $$('#auth-root [data-screen]').forEach(s => s.hidden = true);
  const target = document.getElementById(`screen-${name}`);
  if(target) target.hidden = false;
}

document.addEventListener('click', (e)=>{
  const gotoBtn = e.target.closest('[data-goto]');
  if(gotoBtn){
    e.preventDefault();
    showAuthScreen(gotoBtn.dataset.goto);
  }
});

// Password visibility toggles
document.addEventListener('click', (e)=>{
  const btn = e.target.closest('.pass-toggle');
  if(!btn) return;
  const input = document.getElementById(btn.dataset.toggle);
  if(!input) return;
  const isPass = input.type === 'password';
  input.type = isPass ? 'text' : 'password';
  btn.textContent = isPass ? '🙈' : '👁';
});

// Demo accounts helper toggle
document.addEventListener('DOMContentLoaded', ()=>{
  const toggleBtn = $('#demo-accounts-toggle');
  if(toggleBtn) toggleBtn.addEventListener('click', ()=>{
    const box = $('#demo-accounts');
    box.hidden = !box.hidden;
  });
});

/* ---- Simulated boot / loading screen ---- */
window.addEventListener('DOMContentLoaded', ()=>{
  showAuthScreen('loading');
  setTimeout(()=> showAuthScreen('login'), 1300);
});

/* ---- LOGIN (credentials looked up against DB, role comes from the profile) ---- */
$('#form-login').addEventListener('submit', (e)=>{
  e.preventDefault();
  const email = $('#login-email').value.trim();
  const pass = $('#login-pass').value;
  let ok = true;

  const emailCheck = validateEmailUpsin(email);
  if(!emailCheck.valid){ setError('login-email', emailCheck.message); ok=false; } else setError('login-email','');

  if(!pass){ setError('login-pass','Escribe tu contraseña.'); ok=false; } else setError('login-pass','');

  if(!ok){ toast('error','Revisa el formulario','Corrige los campos marcados antes de continuar.'); return; }

  const user = DB.usuarios.find(u => u.correo.toLowerCase() === email.toLowerCase());
  if(!user || user.password !== pass){
    setError('login-pass','Correo o contraseña incorrectos.');
    toast('error','No pudimos iniciar sesión','Verifica tu correo y contraseña.');
    return;
  }
  if(!user.activo){
    toast('error','Cuenta inactiva','Tu cuenta está inactiva. Contacta al administrador.');
    return;
  }

  const btn = e.target.querySelector('button[type="submit"]');
  btn.disabled = true; btn.textContent = 'Ingresando…';
  setTimeout(()=>{
    btn.disabled = false; btn.textContent = 'Iniciar sesión';
    login(user, user.rol);
  }, 600);
});

/* ---- REGISTER ---- */
wireNombreAutoClean('reg-name');
$('#form-register').addEventListener('submit', (e)=>{
  e.preventDefault();
  const nameRaw = $('#reg-name').value;
  const email = $('#reg-email').value.trim();
  const pass = $('#reg-pass').value;
  const pass2 = $('#reg-pass2').value;
  let ok = true;

  const nameCheck = validateNombre(nameRaw);
  if(!nameCheck.valid){ setError('reg-name', nameCheck.message); ok=false; } else { setError('reg-name',''); $('#reg-name').value = nameCheck.normalized; }

  const emailCheck = validateEmailUpsin(email);
  if(!emailCheck.valid){ setError('reg-email', emailCheck.message); ok=false; } else setError('reg-email','');

  const strongPass = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/.test(pass);
  if(!pass){ setError('reg-pass','Crea una contraseña.'); ok=false; }
  else if(!strongPass){ setError('reg-pass','Usa mínimo 8 caracteres, mayúsculas, minúsculas y un número.'); ok=false; }
  else setError('reg-pass','');

  if(!pass2){ setError('reg-pass2','Confirma tu contraseña.'); ok=false; }
  else if(pass !== pass2){ setError('reg-pass2','Las contraseñas no coinciden.'); ok=false; }
  else setError('reg-pass2','');

  if(!ok){ toast('error','No pudimos crear tu cuenta','Revisa los campos marcados en rojo.'); return; }

  pendingEmail = email;
  $('#verify-email-display').textContent = email;
  toast('success','Cuenta creada','Te enviamos un código de verificación.');
  showAuthScreen('verify');
});

/* ---- RECOVER PASSWORD — step 1: email ---- */
$('#form-recover-step1').addEventListener('submit', (e)=>{
  e.preventDefault();
  const email = $('#rec-email').value.trim();
  const emailCheck = validateEmailUpsin(email);
  if(!emailCheck.valid){ setError('rec-email', emailCheck.message); toast('error','Correo inválido', emailCheck.message); return; }
  setError('rec-email','');
  pendingEmail = email;
  $('#rec-email-display').textContent = email;
  toast('info','Código enviado', `Revisa la bandeja de ${email}`);
  showAuthScreen('recover-code');
});

/* ---- RECOVER PASSWORD — step 2: verify code only ---- */
$('#form-recover-step2').addEventListener('submit', (e)=>{
  e.preventDefault();
  const code = $$('#code-inputs input').map(i=>i.value).join('');
  if(code.length < 5){
    setError('rec-code','Ingresa el código completo de 5 dígitos.');
    toast('error','Código incompleto','Escribe los 5 dígitos que enviamos a tu correo.');
    return;
  }
  setError('rec-code','');
  toast('success','Código verificado','Ahora puedes crear tu nueva contraseña.');
  showAuthScreen('recover-newpass');
});
$('#btn-cancel-recover').addEventListener('click', ()=>{
  $('#form-recover-step2').reset();
  $$('#code-inputs input').forEach(i=>i.value='');
  showAuthScreen('login');
});

/* ---- RECOVER PASSWORD — step 3: set new password ---- */
$('#form-recover-step3').addEventListener('submit', (e)=>{
  e.preventDefault();
  const pass = $('#rec-pass').value;
  const pass2 = $('#rec-pass2').value;
  let ok = true;

  if(!pass){ setError('rec-pass','Escribe una nueva contraseña.'); ok=false; }
  else if(pass.length < 8){ setError('rec-pass','Debe tener al menos 8 caracteres.'); ok=false; }
  else setError('rec-pass','');

  if(pass !== pass2){ setError('rec-pass2','Las contraseñas no coinciden.'); ok=false; }
  else setError('rec-pass2','');

  if(!ok){ toast('error','Revisa el formulario','Corrige los campos marcados.'); return; }

  const user = DB.usuarios.find(u=>u.correo.toLowerCase()===pendingEmail.toLowerCase());
  if(user) user.password = pass;
  toast('success','Contraseña actualizada','Ya puedes iniciar sesión con tu nueva contraseña.');
  e.target.reset();
  showAuthScreen('login');
});

/* ---- Code inputs auto-advance (recover + verify) ---- */
function wireCodeInputs(containerId){
  const inputs = $$(`#${containerId} input`);
  inputs.forEach((inp, idx)=>{
    inp.addEventListener('input', ()=>{
      inp.value = inp.value.replace(/[^0-9]/g,'');
      if(inp.value && idx < inputs.length-1) inputs[idx+1].focus();
    });
    inp.addEventListener('keydown', (e)=>{
      if(e.key === 'Backspace' && !inp.value && idx>0) inputs[idx-1].focus();
    });
  });
}
wireCodeInputs('code-inputs');
wireCodeInputs('verify-code-inputs');

/* ---- VERIFY EMAIL ---- */
$('#btn-verify').addEventListener('click', ()=>{
  const code = $$('#verify-code-inputs input').map(i=>i.value).join('');
  if(code.length < 5){
    setError('verify-code','Ingresa el código completo de 5 dígitos.');
    toast('error','Código incompleto','Escribe los 5 dígitos que enviamos a tu correo.');
    return;
  }
  setError('verify-code','');
  showAuthScreen('verified');
});
$('#resend-code').addEventListener('click', (e)=>{
  e.preventDefault();
  toast('info','Código reenviado', `Enviamos un nuevo código a ${pendingEmail || 'tu correo'}`);
});

/* ============================================================
   LOGIN / LOGOUT — app shell
   ============================================================ */
function login(user, role){
  SESSION = { loggedIn:true, role, user };
  $('#auth-root').style.display = 'none';
  $('#app-root').hidden = false;

  buildSidebarNav(role);

  const roleLabel = { alumno:'Alumno', profesor:'Profesor', admin:'Administrador' }[role];
  $('#sidebar-user-name').textContent = user.nombre;
  $('#sidebar-user-role').textContent = roleLabel;
  $('#sidebar-avatar').textContent = initials(user.nombre);
  $('#topbar-avatar').textContent = initials(user.nombre);

  updateMailBadge();
  toast('success', `¡Hola, ${user.nombre}!`, `Iniciaste sesión como ${roleLabel.toLowerCase()}.`);
  navigate('inicio');
}

function logout(){
  closeModal();
  SESSION = { loggedIn:false, role:null, user:null };
  $('#app-root').hidden = true;
  $('#auth-root').style.display = 'flex';
  $('#form-login').reset();
  setError('login-email',''); setError('login-pass','');
  showAuthScreen('login');
  toast('info','Sesión cerrada','Vuelve pronto a DAINO.');
}
$('#btn-logout').addEventListener('click', ()=> confirmModal({
  title:'¿Cerrar sesión?',
  body:'Tendrás que iniciar sesión de nuevo para acceder a tu cuenta.',
  confirmText:'Cerrar sesión',
  confirmClass:'btn-danger',
  onConfirm: logout
}));

/* ---- Sidebar open/close (mobile) ---- */
const sidebar = $('#sidebar');
const overlay = $('#sidebar-overlay');
function openSidebar(){ sidebar.classList.add('open'); overlay.classList.add('show'); }
function closeSidebar(){ sidebar.classList.remove('open'); overlay.classList.remove('show'); }
$('#menu-btn').addEventListener('click', openSidebar);
$('#sidebar-close').addEventListener('click', closeSidebar);
overlay.addEventListener('click', closeSidebar);

$('#sidebar-user').addEventListener('click', ()=>{ navigate('perfil'); closeSidebar(); });
$('#topbar-avatar-btn').addEventListener('click', ()=> navigate('perfil'));

/* ---- Nav config + dynamic build per role ---- */
const NAV_ITEMS = [
  { view:'inicio',     icon:'🏠', label:'Inicio',          roles:['alumno','profesor','admin'] },
  { view:'profesores', icon:'👨‍🏫', label:'Profesores',      roles:['alumno','profesor','admin'] },
  { view:'materias',   icon:'📚', label:'Materias',        roles:['alumno','profesor','admin'] },
  { view:'calendario', icon:'📅', label:'Calendario',      roles:['alumno','profesor','admin'] },
  { view:'correo',     icon:'🔔', label:'Notificaciones',  roles:['alumno','profesor','admin'], badge:true },
  { view:'usuarios',   icon:'👥', label:'Usuarios',        roles:['admin'] },
  { view:'config',     icon:'⚙️', label:'Configuración',   roles:['admin'] },
  { view:'perfil',     icon:'👤', label:'Mi cuenta',       roles:['alumno','profesor','admin'] },
];

function buildSidebarNav(role){
  const nav = $('.sidebar-nav');
  nav.innerHTML = NAV_ITEMS.filter(item => item.roles.includes(role)).map(item => `
    <button class="nav-item" data-view="${item.view}">
      <span class="nav-ico">${item.icon}</span>${item.label}
      ${item.badge ? `<span class="nav-badge" id="mail-badge">0</span>` : ''}
    </button>
  `).join('');
}

$('.sidebar-nav').addEventListener('click', (e)=>{
  const btn = e.target.closest('.nav-item[data-view]');
  if(!btn) return;
  navigate(btn.dataset.view);
  closeSidebar();
});

let currentView = 'inicio';
let pendingCalendarTarget = null; // {year, month, day} — set right before jumping to a specific date
let highlightDay = null;          // day number to pulse-highlight on next calendar render

function navigate(view){
  if(view === 'usuarios' || view === 'config'){
    if(SESSION.role !== 'admin'){ renderAccessDenied(); currentView='denied'; setActiveNav(null); return; }
  }
  if(view === 'calendario'){
    if(pendingCalendarTarget){
      calState.year = pendingCalendarTarget.year;
      calState.month = pendingCalendarTarget.month;
      highlightDay = pendingCalendarTarget.day;
      pendingCalendarTarget = null;
    } else {
      const now = new Date();
      calState.year = now.getFullYear();
      calState.month = now.getMonth();
      highlightDay = null;
    }
  }
  currentView = view;
  setActiveNav(view);
  render();
}
function setActiveNav(view){
  $$('.nav-item[data-view]').forEach(b => b.classList.toggle('active', b.dataset.view === view));
}

function goToCalendarDate(iso, openDetail=false){
  if(!iso) return;
  const d = new Date(iso+'T00:00:00');
  pendingCalendarTarget = { year:d.getFullYear(), month:d.getMonth(), day:d.getDate() };
  navigate('calendario');
  if(openDetail) setTimeout(()=>verDia(iso), 350);
}

/* ============================================================
   VIEW RENDERING
   ============================================================ */
const viewArea = $('#view-area');

function render(){
  viewArea.innerHTML = '';
  const wrap = document.createElement('div');
  wrap.className = 'view-fade';
  switch(currentView){
    case 'inicio': wrap.innerHTML = renderInicio(); break;
    case 'profesores': wrap.innerHTML = renderProfesores(); break;
    case 'materias': wrap.innerHTML = renderMaterias(); break;
    case 'calendario': wrap.innerHTML = renderCalendario(); break;
    case 'correo': wrap.innerHTML = renderCorreo(); break;
    case 'usuarios': wrap.innerHTML = renderUsuarios(); break;
    case 'config': wrap.innerHTML = renderConfig(); break;
    case 'perfil': wrap.innerHTML = renderPerfil(); break;
    default: wrap.innerHTML = renderInicio();
  }
  viewArea.appendChild(wrap);
  wireViewEvents();

  if(currentView === 'calendario' && highlightDay){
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

/* ---------- INICIO ---------- */
function widgetEmpty(icon, msg){
  return `<div class="widget-empty"><span class="widget-empty-ico">${icon}</span>${msg}</div>`;
}

function materiasDeProfesor(profesorId){
  return DB.grupos.filter(g=>g.profesorId===profesorId).map(g=>({...g, materia:DB.materias.find(m=>m.id===g.materiaId)}));
}

function renderInicio(){
  const nombre = SESSION.user.nombre.split(' ')[0];
  const saludo = SESSION.role === 'profesor' ? '¡Hola, Profesor!' : SESSION.role === 'admin' ? `¡Hola, Administrador!` : `¡Hola, ${nombre}!`;

  const header = `
    <div class="view-header">
      <div>
        <h1>${saludo} 👋</h1>
        <p>Esto es lo que pasa en tu comunidad DAINO hoy, ${new Date().toLocaleDateString('es-MX',{weekday:'long', day:'numeric', month:'long'})}.</p>
      </div>
      ${SESSION.role !== 'alumno' ? `<button class="btn btn-primary" data-action="open-create-evento">+ Crear evento</button>` : ''}
    </div>
  `;

  if(SESSION.role === 'profesor'){
    const misGrupos = DB.grupos.filter(g=>g.profesorId===SESSION.user.id);
    const proximosEventos = DB.eventos.filter(e=>e.tipo==='evento').sort((a,b)=>a.fecha.localeCompare(b.fecha)).slice(0,4);
    const avisos = DB.eventos.filter(e=>e.tipo==='aviso').sort((a,b)=>a.fecha.localeCompare(b.fecha)).slice(0,4);

    return header + `
      <div class="widget-grid">
        <div class="widget-card">
          <h3>🎉 Próximos eventos</h3>
          ${proximosEventos.length ? proximosEventos.map(ev=>`
            <div class="widget-pill" data-action="goto-calendario"><span>${ev.titulo}</span><span class="pill-time">${formatFecha(ev.fecha)}</span></div>
          `).join('') : widgetEmpty('🎉','Aún no tienes eventos programados.')}
        </div>

        <div class="widget-card">
          <h3>👥 Grupos</h3>
          ${misGrupos.length ? misGrupos.map(g=>{
            const mat = DB.materias.find(m=>m.id===g.materiaId);
            return `<div class="widget-pill pill-dark" data-action="ver-materia" data-id="${g.materiaId}"><span>Grupo ${g.grupo} · ${mat?mat.nombre:''}</span><span class="pill-time">${g.alumnos} alu.</span></div>`;
          }).join('') : widgetEmpty('👥','No tienes grupos asignados.')}
        </div>

        <div class="widget-card">
          <h3>📅 Calendario de mis grupos</h3>
          ${proximosEventos.length ? proximosEventos.map(ev=>`
            <div class="widget-pill" data-action="goto-calendario"><span>${ev.titulo}</span><span class="pill-time">${ev.hora||''}</span></div>
          `).join('') : widgetEmpty('📅','Sin exámenes ni actividades próximas.')}
        </div>

        <div class="widget-card">
          <h3>📢 Avisos</h3>
          ${avisos.length ? avisos.map(a=>`
            <div class="widget-pill pill-amber" data-action="ir-a-aviso" data-fecha="${a.fecha}"><span>${a.titulo}</span><span class="pill-time">${formatFecha(a.fecha)}</span></div>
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
            <div class="widget-pill" data-action="goto-calendario"><span>${ev.titulo}</span><span class="pill-time">${formatFecha(ev.fecha)}</span></div>
          `).join('') : widgetEmpty('🎉','No hay eventos programados.')}
        </div>
        <div class="widget-card">
          <h3>📢 Avisos</h3>
          ${avisos.length ? avisos.map(a=>`
            <div class="widget-pill pill-amber" data-action="ir-a-aviso" data-fecha="${a.fecha}"><span>${a.titulo}</span><span class="pill-time">${formatFecha(a.fecha)}</span></div>
          `).join('') : widgetEmpty('📢','No hay avisos por el momento.')}
        </div>
      </div>
    `;
  }

  // Alumno
  const proximosEventos = DB.eventos.slice().sort((a,b)=>a.fecha.localeCompare(b.fecha)).slice(0,4);
  const avisos = DB.eventos.filter(e=>e.tipo==='aviso').slice(0,4);
  const misProfesoresIds = [...new Set(DB.grupos.filter(g=>{
    const insc = DB.inscripciones.some(i=>i.alumnoId===SESSION.user.id && i.materiaId===g.materiaId);
    return insc && g.profesorId;
  }).map(g=>g.profesorId))];
  const misProfesores = misProfesoresIds.map(id=>DB.profesores.find(p=>p.id===id)).filter(Boolean);
  const materiasEnCurso = DB.inscripciones.filter(i=>i.alumnoId===SESSION.user.id).map(i=>DB.materias.find(m=>m.id===i.materiaId)).filter(Boolean);

  return header + `
    <div class="widget-grid">
      <div class="widget-card">
        <h3>🎉 Próximos eventos</h3>
        ${proximosEventos.length ? proximosEventos.map(ev=>`
          <div class="widget-pill" data-action="goto-calendario"><span>${ev.titulo}</span><span class="pill-time">${formatFecha(ev.fecha)}</span></div>
        `).join('') : widgetEmpty('🎉','No hay eventos próximos todavía.')}
      </div>

      <div class="widget-card">
        <h3>👨‍🏫 Mis profesores</h3>
        ${misProfesores.length ? misProfesores.map(p=>`
          <div class="widget-pill pill-dark" data-action="ver-profesor" data-id="${p.id}"><span>${p.nombre}</span><span class="pill-time">${p.academia}</span></div>
        `).join('') : widgetEmpty('👨‍🏫','Aún no tienes profesores asignados.')}
      </div>

      <div class="widget-card">
        <h3>📚 Materias en curso</h3>
        ${materiasEnCurso.length ? materiasEnCurso.map(m=>`
          <div class="widget-pill" data-action="ver-materia" data-id="${m.id}"><span>${m.nombre}</span><span class="pill-time">${m.clave}</span></div>
        `).join('') : widgetEmpty('📚','No estás inscrito en materias este cuatrimestre.')}
      </div>

      <div class="widget-card">
        <h3>📢 Avisos</h3>
        ${avisos.length ? avisos.map(a=>`
          <div class="widget-pill pill-amber" data-action="ir-a-aviso" data-fecha="${a.fecha}"><span>${a.titulo}</span><span class="pill-time">${formatFecha(a.fecha)}</span></div>
        `).join('') : widgetEmpty('📢','No hay avisos por el momento.')}
      </div>
    </div>
  `;
}

function formatFecha(iso){
  const d = new Date(iso+'T00:00:00');
  return d.toLocaleDateString('es-MX',{day:'numeric',month:'short'});
}

/* ---------- PROFESORES ---------- */
let profFilters = { materia:'', carrera:'' };
function renderProfesores(){
  const materiaNames = [...new Set(DB.grupos.map(g=>DB.materias.find(m=>m.id===g.materiaId)?.nombre).filter(Boolean))];

  const filtered = DB.profesores.filter(p=>{
    const misGrupos = DB.grupos.filter(g=>g.profesorId===p.id);
    const misMaterias = misGrupos.map(g=>DB.materias.find(m=>m.id===g.materiaId)?.nombre).filter(Boolean);
    const matchM = !profFilters.materia || misMaterias.includes(profFilters.materia);
    const matchC = !profFilters.carrera || p.carreras.includes(profFilters.carrera);
    return matchM && matchC;
  });

  return `
    <div class="view-header">
      <div><h1>Profesores</h1><p>Consulta y contacta al personal docente de tu universidad.</p></div>
      ${SESSION.role==='admin' ? `<button class="btn btn-primary" data-action="open-gestion-profesores">🛠 Gestionar profesores</button>` : ''}
    </div>

    <div class="filter-bar centered">
      ${dselHTML('prof-filter-materia', [{value:'',label:'Todas las materias'}, ...materiaNames.map(m=>({value:m,label:m}))], profFilters.materia, 'Materia')}
      ${dselHTML('prof-filter-carrera', [{value:'',label:'Todas las carreras'}, ...CARRERAS.map(c=>({value:c,label:c}))], profFilters.carrera, 'Carrera')}
    </div>

    ${filtered.length ? `<div class="grid grid-3">
      ${filtered.map(p=>{
        const misGrupos = DB.grupos.filter(g=>g.profesorId===p.id);
        const misMaterias = [...new Set(misGrupos.map(g=>DB.materias.find(m=>m.id===g.materiaId)?.nombre).filter(Boolean))];
        return `
        <div class="entity-card">
          <div class="entity-top">
            <div class="avatar-lg">${initials(p.nombre)}</div>
            <div><strong>${p.nombre}</strong><span>${p.academia}</span></div>
          </div>
          <div class="entity-tags">${misMaterias.length ? misMaterias.map(m=>`<span class="badge badge-blue">${m}</span>`).join('') : '<span class="badge badge-amber">Sin materias asignadas</span>'}</div>
          <div class="entity-actions">
            <button class="btn btn-outline btn-sm" data-action="ver-profesor" data-id="${p.id}">Ver perfil</button>
          </div>
        </div>`;
      }).join('')}
    </div>` : emptyState('🔍','Sin resultados','Prueba con otra materia o carrera.')}
  `;
}

function verPerfilProfesor(id){
  const p = DB.profesores.find(x=>x.id===id);
  const misGrupos = materiasDeProfesor(id);
  const puedeEditar = SESSION.role==='admin' || (SESSION.role==='profesor' && SESSION.user.id===p.id);
  openModal(`
    <div class="modal-header"><h3>Perfil del profesor</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <div style="text-align:center;margin-bottom:16px;">
        <div class="avatar-lg" style="margin:0 auto 10px;width:72px;height:72px;font-size:24px;">${initials(p.nombre)}</div>
        <strong style="font-size:16px;color:var(--text-heading);">${p.nombre}</strong><br>
        <span style="color:var(--gris-texto);font-size:13px;">${p.academia}</span>
      </div>
      <div class="field"><label>Correo institucional</label><input type="text" value="${p.correo}" disabled></div>
      <div class="field"><label>Teléfono</label><input type="text" value="${p.tel}" disabled></div>
      <div class="field"><label>Carreras que atiende</label><input type="text" value="${p.carreras.join(', ')}" disabled></div>
      <div class="field"><label>Biografía</label><textarea rows="3" disabled>${p.bio}</textarea></div>
      <label style="display:block;font-size:12.5px;font-weight:600;color:var(--text-heading);margin:14px 0 8px;">Materias que imparte</label>
      ${misGrupos.length ? misGrupos.map(g=>`
        <div class="grupo-row"><strong>${g.materia?g.materia.nombre:''}</strong><span>Grupo ${g.grupo} · ${g.alumnos} alumnos</span></div>
      `).join('') : `<p class="field-hint">Sin grupos asignados este periodo.</p>`}
    </div>
    <div class="modal-footer">
      ${puedeEditar ? `<button class="btn btn-outline" data-action="editar-perfil-profesor" data-id="${p.id}">Editar</button>` : ''}
      <button class="btn btn-dark" data-close>Cerrar</button>
    </div>
  `);
}

function editarPerfilProfesor(id){
  const p = DB.profesores.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar perfil</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-edit-profesor" novalidate>
        <div class="field"><label for="ep-nombre">Nombre</label><input id="ep-nombre" value="${p.nombre}"><span class="field-error" data-error-for="ep-nombre"></span></div>
        <div class="field"><label for="ep-correo">Correo institucional</label><input id="ep-correo" value="${p.correo}"><span class="field-error" data-error-for="ep-correo"></span></div>
        <div class="field"><label for="ep-tel">Teléfono</label><input id="ep-tel" value="${p.tel}"></div>
        <div class="field"><label for="ep-bio">Biografía / Perfil</label><textarea id="ep-bio" rows="3">${p.bio}</textarea></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-profesor" data-id="${p.id}">Guardar cambios</button>
    </div>
  `);
  wireNombreAutoClean('ep-nombre');
}

function guardarProfesor(id){
  const nameCheck = validateNombre($('#ep-nombre').value);
  const correo = $('#ep-correo').value.trim();
  const emailCheck = validateEmailUpsin(correo);
  let ok = true;
  if(!nameCheck.valid){ setError('ep-nombre', nameCheck.message); ok=false; } else setError('ep-nombre','');
  if(!emailCheck.valid){ setError('ep-correo', emailCheck.message); ok=false; } else setError('ep-correo','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  const p = DB.profesores.find(x=>x.id===id);
  p.nombre = nameCheck.normalized; p.correo = correo; p.tel = $('#ep-tel').value.trim(); p.bio = $('#ep-bio').value.trim();
  closeModal();
  toast('success','Perfil actualizado','Los cambios se guardaron correctamente.');
  render();
}

function gestionProfesores(){
  openModal(`
    <div class="modal-header"><h3>Gestionar profesores</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <div class="table-wrap">
        <table>
          <thead><tr><th>Nombre</th><th>Academia</th><th>Acciones</th></tr></thead>
          <tbody>
            ${DB.profesores.map(p=>`
              <tr>
                <td>${p.nombre}</td>
                <td>${p.academia}</td>
                <td class="row-actions">
                  <button class="icon-action" data-action="editar-perfil-profesor" data-id="${p.id}" title="Editar">✏️</button>
                  <button class="icon-action danger" data-action="eliminar-profesor" data-id="${p.id}" title="Eliminar">🗑️</button>
                </td>
              </tr>`).join('')}
          </tbody>
        </table>
      </div>
    </div>
    <div class="modal-footer">
      <button class="btn btn-primary" data-action="crear-profesor">+ Agregar profesor</button>
    </div>
  `);
}

function crearProfesorForm(){
  openModal(`
    <div class="modal-header"><h3>Agregar profesor</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-crear-profesor" novalidate>
        <div class="field"><label for="cp-nombre">Nombre completo</label><input id="cp-nombre" placeholder="Nombre Apellido"><span class="field-error" data-error-for="cp-nombre"></span></div>
        <div class="field"><label for="cp-correo">Correo institucional</label><input id="cp-correo" placeholder="nombre@upsin.edu.mx"><span class="field-error" data-error-for="cp-correo"></span></div>
        <div class="field"><label for="cp-academia">Academia</label><input id="cp-academia" placeholder="Matemáticas"><span class="field-error" data-error-for="cp-academia"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-nuevo-profesor">Guardar</button>
    </div>
  `);
  wireNombreAutoClean('cp-nombre');
}

function guardarNuevoProfesor(){
  const nameCheck = validateNombre($('#cp-nombre').value);
  const correo = $('#cp-correo').value.trim();
  const emailCheck = validateEmailUpsin(correo);
  const academia = $('#cp-academia').value.trim();
  let ok = true;
  if(!nameCheck.valid){ setError('cp-nombre', nameCheck.message); ok=false; } else setError('cp-nombre','');
  if(!emailCheck.valid){ setError('cp-correo', emailCheck.message); ok=false; } else setError('cp-correo','');
  if(!academia){ setError('cp-academia','Indica la academia.'); ok=false; } else setError('cp-academia','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.profesores.push({ id:Date.now(), nombre:nameCheck.normalized, correo, academia, carreras:[], materias:[], bio:'', tel:'' });
  closeModal();
  toast('success','Profesor agregado', `${nameCheck.normalized} fue registrado en el sistema.`);
  render();
}

function eliminarProfesor(id){
  const p = DB.profesores.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar profesor?',
    body:`Esta acción eliminará a <strong>${p.nombre}</strong> del sistema de forma permanente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm: ()=>{
      DB.profesores = DB.profesores.filter(x=>x.id!==id);
      toast('success','Profesor eliminado','El registro se eliminó correctamente.');
      gestionProfesores();
    }
  });
}

/* ---------- MATERIAS ---------- */
let matFilters = { carrera:'' };
function renderMaterias(){
  const filtered = DB.materias.filter(m=>{
    return !matFilters.carrera || m.carrera === matFilters.carrera;
  });

  return `
    <div class="view-header">
      <div><h1>Materias</h1><p>Explora el plan de estudios, créditos y grupos activos.</p></div>
      ${SESSION.role==='admin' ? `<button class="btn btn-primary" data-action="crear-materia">🛠 Gestionar materias</button>` : ''}
    </div>

    <div class="filter-bar centered">
      ${dselHTML('mat-filter-carrera', [{value:'',label:'Todas las carreras'}, ...CARRERAS.map(c=>({value:c,label:c}))], matFilters.carrera, 'Carrera')}
    </div>

    ${filtered.length ? `<div class="grid grid-3">
      ${filtered.map(m=>{
        const gruposDeMateria = DB.grupos.filter(g=>g.materiaId===m.id);
        const profNames = [...new Set(gruposDeMateria.map(g=>DB.profesores.find(p=>p.id===g.profesorId)?.nombre).filter(Boolean))];
        return `
        <div class="entity-card">
          <div class="entity-top">
            <div class="avatar-lg" style="background:var(--azul-principal);">${m.clave.slice(0,2)}</div>
            <div><strong>${m.nombre}</strong><span>${m.clave} · Cuat. ${m.cuatrimestre}</span></div>
          </div>
          <div class="entity-tags"><span class="badge badge-blue">${m.carrera}</span><span class="badge badge-green">${m.creditos} créditos</span></div>
          <span style="font-size:12px;color:var(--gris-texto);">👤 ${profNames.length ? profNames.join(', ') : 'Sin asignar'}</span>
          <div class="entity-actions">
            <button class="btn btn-outline btn-sm" data-action="ver-materia" data-id="${m.id}">Ver detalle</button>
          </div>
        </div>`;
      }).join('')}
    </div>` : emptyState('📚','Sin materias','No encontramos materias con esos filtros.')}
  `;
}

function verMateria(id){
  const m = DB.materias.find(x=>x.id===id);
  const gruposDeMateria = DB.grupos.filter(g=>g.materiaId===id);
  const esEstadias = m.cuatrimestre === 6;
  const puedeEditar = SESSION.role==='admin' || (SESSION.role==='profesor' && gruposDeMateria.some(g=>g.profesorId===SESSION.user.id));
  openModal(`
    <div class="modal-header"><h3>${m.nombre}</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <div class="entity-tags" style="margin-bottom:14px;">
        <span class="badge badge-blue">${m.clave}</span>
        <span class="badge badge-green">${m.creditos} créditos</span>
        <span class="badge badge-amber">${m.cuatrimestre}° cuatrimestre</span>
      </div>
      <div class="field"><label>Carrera</label><input value="${m.carrera}" disabled></div>
      <div class="field"><label>Descripción</label><textarea rows="3" disabled>${m.descripcion}</textarea></div>
      <label style="display:block;font-size:12.5px;font-weight:600;color:var(--text-heading);margin:14px 0 8px;">Grupos</label>
      ${esEstadias
        ? `<p class="field-hint">Los alumnos de 6° cuatrimestre están en estadías, por lo que esta materia no tiene grupos activos este periodo.</p>`
        : gruposDeMateria.length
          ? gruposDeMateria.map(g=>{
              const prof = DB.profesores.find(p=>p.id===g.profesorId);
              return `<div class="grupo-row"><strong>Grupo ${g.grupo}</strong><span>${prof?prof.nombre:'Sin asignar'} · ${g.alumnos} alumnos</span></div>`;
            }).join('')
          : `<p class="field-hint">No hay grupos activos para esta materia en el periodo actual.</p>`}
    </div>
    <div class="modal-footer">
      ${puedeEditar ? `<button class="btn btn-outline" data-action="editar-materia" data-id="${m.id}">Editar</button>` : ''}
      <button class="btn btn-dark" data-close>Cerrar</button>
    </div>
  `);
}

function editarMateria(id){
  const m = DB.materias.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar materia</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-edit-materia" novalidate>
        <div class="field"><label for="em-nombre">Nombre</label><input id="em-nombre" value="${m.nombre}"><span class="field-error" data-error-for="em-nombre"></span></div>
        <div class="field"><label for="em-clave">Clave (general, no de un grupo)</label><input id="em-clave" value="${m.clave}"><span class="field-error" data-error-for="em-clave"></span></div>
        <div class="field"><label for="em-creditos">Créditos</label><input id="em-creditos" type="number" min="1" value="${m.creditos}"></div>
        <div class="field"><label for="em-desc">Descripción</label><textarea id="em-desc" rows="3">${m.descripcion}</textarea></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-materia" data-id="${m.id}">Guardar cambios</button>
    </div>
  `);
}

function guardarMateria(id){
  const nombre = $('#em-nombre').value.trim();
  const clave = $('#em-clave').value.trim();
  let ok = true;
  if(!nombre){ setError('em-nombre','El nombre es obligatorio.'); ok=false; } else setError('em-nombre','');
  if(!clave){ setError('em-clave','La clave es obligatoria.'); ok=false; } else setError('em-clave','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  const m = DB.materias.find(x=>x.id===id);
  m.nombre=nombre; m.clave=clave; m.creditos=Number($('#em-creditos').value)||m.creditos; m.descripcion=$('#em-desc').value.trim();
  closeModal();
  toast('success','Materia actualizada','Los cambios se guardaron correctamente.');
  render();
}

function crearMateriaForm(){
  openModal(`
    <div class="modal-header"><h3>Gestionar materias</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <div class="table-wrap">
        <table>
          <thead><tr><th>Materia</th><th>Clave</th><th>Acciones</th></tr></thead>
          <tbody>
            ${DB.materias.map(m=>`
              <tr>
                <td>${m.nombre}</td>
                <td>${m.clave}</td>
                <td class="row-actions">
                  <button class="icon-action" data-action="editar-materia" data-id="${m.id}" title="Editar">✏️</button>
                  <button class="icon-action danger" data-action="eliminar-materia" data-id="${m.id}" title="Eliminar">🗑️</button>
                </td>
              </tr>`).join('')}
          </tbody>
        </table>
      </div>
    </div>
    <div class="modal-footer">
      <button class="btn btn-primary" data-action="crear-materia-nueva">+ Agregar materia</button>
    </div>
  `);
}

function crearMateriaNuevaForm(){
  openModal(`
    <div class="modal-header"><h3>Nueva materia</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-nueva-materia" novalidate>
        <div class="field"><label for="nm-nombre">Nombre de la materia</label><input id="nm-nombre" placeholder="Algoritmos Avanzados"><span class="field-error" data-error-for="nm-nombre"></span></div>
        <div class="field"><label for="nm-clave">Clave general</label><input id="nm-clave" placeholder="Ej. ALG-AVZ"><span class="field-hint">Un código para la materia en general — no de un grupo en particular.</span><span class="field-error" data-error-for="nm-clave"></span></div>
        <div class="field"><label for="nm-carrera">Carrera</label>
          <select id="nm-carrera"><option value="">Selecciona una carrera</option>${CARRERAS.map(c=>`<option>${c}</option>`).join('')}</select>
          <span class="field-error" data-error-for="nm-carrera"></span>
        </div>
        <div class="field"><label for="nm-cuatrimestre">Cuatrimestre</label><input id="nm-cuatrimestre" type="number" min="1" max="9" placeholder="5"></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-nueva-materia">Guardar</button>
    </div>
  `);
}

function guardarNuevaMateria(){
  const nombre = $('#nm-nombre').value.trim();
  const clave = $('#nm-clave').value.trim();
  const carrera = $('#nm-carrera').value.trim();
  let ok = true;
  if(!nombre){ setError('nm-nombre','Escribe el nombre.'); ok=false; } else setError('nm-nombre','');
  if(!clave){ setError('nm-clave','La clave es obligatoria.'); ok=false; } else setError('nm-clave','');
  if(!carrera){ setError('nm-carrera','Indica la carrera.'); ok=false; } else setError('nm-carrera','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.materias.push({ id:Date.now(), nombre, clave, carrera, cuatrimestre:Number($('#nm-cuatrimestre').value)||1, creditos:6, descripcion:'' });
  closeModal();
  toast('success','Materia creada', `${nombre} fue agregada al plan de estudios.`);
  render();
}

function eliminarMateria(id){
  const m = DB.materias.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar materia?',
    body:`Se eliminará <strong>${m.nombre}</strong> permanentemente del sistema.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm: ()=>{
      DB.materias = DB.materias.filter(x=>x.id!==id);
      DB.grupos = DB.grupos.filter(g=>g.materiaId!==id);
      toast('success','Materia eliminada','El registro se eliminó correctamente.');
      crearMateriaForm();
    }
  });
}

/* ---------- CALENDARIO ---------- */
let calState = (()=>{ const n=new Date(); return { year:n.getFullYear(), month:n.getMonth() }; })();
const MESES = ['Enero','Febrero','Marzo','Abril','Mayo','Junio','Julio','Agosto','Septiembre','Octubre','Noviembre','Diciembre'];
const DOW = ['Dom','Lun','Mar','Mié','Jue','Vie','Sáb'];

function renderCalendario(){
  const { year, month } = calState;
  const firstDay = new Date(year, month, 1).getDay();
  const daysInMonth = new Date(year, month+1, 0).getDate();
  const todayISO = new Date().toISOString().slice(0,10);

  let cells = '';
  for(let i=0;i<firstDay;i++) cells += `<div class="cal-cell empty"></div>`;
  for(let d=1; d<=daysInMonth; d++){
    const iso = `${year}-${String(month+1).padStart(2,'0')}-${String(d).padStart(2,'0')}`;
    const dayEvents = [...DB.eventos.filter(e=>e.fecha===iso), ...DB.notas.filter(n=>n.fecha===iso && n.usuarioId===SESSION.user.id).map(n=>({...n, tipo:'nota'}))];
    const isToday = iso === todayISO;
    cells += `<div class="cal-cell ${isToday?'today':''}" data-action="ver-dia" data-fecha="${iso}">
      <span class="cal-daynum">${d}</span>
      ${dayEvents.slice(0,2).map(ev=>`<div class="cal-evt tipo-${ev.tipo}">${ev.titulo}</div>`).join('')}
      ${dayEvents.length>2 ? `<div class="cal-evt">+${dayEvents.length-2} más</div>` : ''}
    </div>`;
  }

  const calYearMin = year - 2, calYearMax = year + 3 > (new Date().getFullYear()+3) ? year+3 : new Date().getFullYear()+3;
  const yearOptions = [];
  for(let y = new Date().getFullYear()-2; y <= new Date().getFullYear()+3; y++) yearOptions.push({value:y,label:String(y)});

  return `
    <div class="view-header">
      <div><h1>Calendario escolar</h1><p>Fechas importantes, avisos y eventos de tu comunidad.</p></div>
      <div style="display:flex;gap:10px;flex-wrap:wrap;">
        <button class="btn btn-outline" data-action="abrir-crear-nota">📝 Crear nota</button>
        ${SESSION.role!=='alumno' ? `<button class="btn btn-primary" data-action="open-create-evento">+ Crear evento</button>` : ''}
      </div>
    </div>

    <div class="card">
      <div class="cal-toolbar">
        <div class="cal-nav">
          <button data-action="cal-prev">‹</button>
          <strong>${MESES[month]} ${year}</strong>
          <button data-action="cal-next">›</button>
        </div>
        <div style="display:flex;gap:8px;">
          ${dselHTML('cal-month-select', MESES.map((m,i)=>({value:i,label:m})), month)}
          ${dselHTML('cal-year-select', yearOptions, year)}
        </div>
      </div>
      <div class="cal-grid">
        ${DOW.map(d=>`<div class="cal-dow">${d}</div>`).join('')}
        ${cells}
      </div>
    </div>

    <div class="card" style="margin-top:20px;">
      <h3 class="section-title">Próximos avisos y eventos</h3>
      ${DB.eventos.concat(DB.notas.filter(n=>n.usuarioId===SESSION.user.id).map(n=>({...n,tipo:'nota'}))).sort((a,b)=>a.fecha.localeCompare(b.fecha)).map(ev=>`
        <div class="list-row">
          <span style="font-size:18px;">${ev.tipo==='aviso'?'📢':ev.tipo==='nota'?'📝':'🎉'}</span>
          <div class="list-row-main"><strong>${ev.titulo}</strong><span>${formatFecha(ev.fecha)}${ev.hora?' · '+ev.hora:''}</span></div>
          <span class="badge ${ev.tipo==='aviso'?'badge-amber':ev.tipo==='nota'?'badge-green':'badge-blue'}">${ev.tipo==='aviso'?'Aviso':ev.tipo==='nota'?'Nota':'Evento'}</span>
        </div>`).join('')}
    </div>
  `;
}

function crearNotaModal(){
  openModal(`
    <div class="modal-header"><h3>Crear nota</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-crear-nota" novalidate>
        <div class="field"><label for="nota-titulo">Título</label><input id="nota-titulo" placeholder="Repasar tema para el examen"><span class="field-error" data-error-for="nota-titulo"></span></div>
        <div class="field"><label>Fecha</label>${dtFieldHTML('nota-fecha', {withTime:false})}<span class="field-error" data-error-for="nota-fecha"></span></div>
        <div class="field"><label for="nota-info">Información</label><textarea id="nota-info" rows="3" placeholder="Detalles de tu nota…"></textarea></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-nota">Guardar</button>
    </div>
  `);
}

function guardarNota(){
  const titulo = $('#nota-titulo').value.trim();
  const fecha = dtISO('nota-fecha');
  let ok = true;
  if(!titulo){ setError('nota-titulo','Escribe un título para tu nota.'); ok=false; } else setError('nota-titulo','');
  if(!fecha){ setDtError('nota-fecha','Selecciona una fecha.'); ok=false; } else setDtError('nota-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.notas.push({ id:Date.now(), usuarioId:SESSION.user.id, titulo, fecha, info:$('#nota-info').value.trim() });
  closeModal();
  toast('success','Nota creada','Se agregó a tu calendario personal.');
  goToCalendarDate(fecha);
}

function editarNotaModal(id){
  const n = DB.notas.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar nota</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-editar-nota" novalidate>
        <div class="field"><label for="enota-titulo">Título</label><input id="enota-titulo" value="${n.titulo}"><span class="field-error" data-error-for="enota-titulo"></span></div>
        <div class="field"><label>Fecha</label>${dtFieldHTML('enota-fecha', {withTime:false, initialISO:n.fecha})}<span class="field-error" data-error-for="enota-fecha"></span></div>
        <div class="field"><label for="enota-info">Información</label><textarea id="enota-info" rows="3">${n.info||''}</textarea></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-edicion-nota" data-id="${n.id}">Guardar cambios</button>
    </div>
  `);
}

function guardarEdicionNota(id){
  const titulo = $('#enota-titulo').value.trim();
  const fecha = dtISO('enota-fecha');
  let ok = true;
  if(!titulo){ setError('enota-titulo','El título es obligatorio.'); ok=false; } else setError('enota-titulo','');
  if(!fecha){ setDtError('enota-fecha','Selecciona una fecha.'); ok=false; } else setDtError('enota-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }
  const n = DB.notas.find(x=>x.id===id);
  n.titulo=titulo; n.fecha=fecha; n.info=$('#enota-info').value.trim();
  closeModal();
  toast('success','Nota actualizada','Los cambios se guardaron correctamente.');
  goToCalendarDate(fecha);
}

function eliminarNota(id){
  const n = DB.notas.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar nota?',
    body:`Se eliminará <strong>${n.titulo}</strong> permanentemente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm:()=>{ DB.notas = DB.notas.filter(x=>x.id!==id); toast('success','Nota eliminada','El registro se eliminó correctamente.'); if(currentView==='calendario') render(); }
  });
}

function crearEventoModal(){
  openModal(`
    <div class="modal-header"><h3>Crear evento</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-crear-evento" novalidate>
        <div class="field"><label for="evt-titulo">Nombre del evento</label><input id="evt-titulo" placeholder="Examen Parcial, Taller, etc."><span class="field-error" data-error-for="evt-titulo"></span></div>
        <div class="field"><label>Fecha y hora</label>${dtFieldHTML('evt-fecha', {withTime:true})}<span class="field-error" data-error-for="evt-fecha"></span></div>
        <div class="field"><label>Tipo</label>${dselHTML('evt-tipo', [{value:'evento',label:'Evento'},{value:'aviso',label:'Aviso general'}], 'evento')}</div>
      </form>
      <p class="field-hint">Este evento se enviará a todos los usuarios de la comunidad DAINO.</p>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-evento">Guardar y publicar</button>
    </div>
  `);
}

function guardarEvento(){
  const titulo = $('#evt-titulo').value.trim();
  const fecha = dtISO('evt-fecha');
  const hora = dt24Hour('evt-fecha');
  const tipo = $('#evt-tipo').dataset.value || 'evento';
  let ok = true;
  if(!titulo){ setError('evt-titulo','El nombre del evento es obligatorio.'); ok=false; } else setError('evt-titulo','');
  if(!fecha){ setDtError('evt-fecha','Selecciona la fecha y hora del evento.'); ok=false; } else setDtError('evt-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.eventos.push({ id:Date.now(), tipo, titulo, fecha, hora, creador:SESSION.user.nombre });
  closeModal();
  toast('success','Evento publicado','Todos los usuarios podrán verlo en su calendario.');
  goToCalendarDate(fecha);
}

function editarEventoModal(id){
  const ev = DB.eventos.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar ${ev.tipo==='aviso'?'aviso':'evento'}</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-editar-evento" novalidate>
        <div class="field"><label for="eevt-titulo">Nombre</label><input id="eevt-titulo" value="${ev.titulo}"><span class="field-error" data-error-for="eevt-titulo"></span></div>
        <div class="field"><label>Fecha y hora</label>${dtFieldHTML('eevt-fecha', {withTime:true, initialISO:ev.fecha, initialHora:ev.hora||'09:00'})}<span class="field-error" data-error-for="eevt-fecha"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-edicion-evento" data-id="${ev.id}">Guardar cambios</button>
    </div>
  `);
}

function guardarEdicionEvento(id){
  const titulo = $('#eevt-titulo').value.trim();
  const fecha = dtISO('eevt-fecha');
  const hora = dt24Hour('eevt-fecha');
  let ok = true;
  if(!titulo){ setError('eevt-titulo','El nombre es obligatorio.'); ok=false; } else setError('eevt-titulo','');
  if(!fecha){ setDtError('eevt-fecha','Selecciona la fecha y hora.'); ok=false; } else setDtError('eevt-fecha','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }
  const ev = DB.eventos.find(x=>x.id===id);
  ev.titulo=titulo; ev.fecha=fecha; ev.hora=hora;
  closeModal();
  toast('success','Actualizado correctamente','Los cambios se guardaron.');
  goToCalendarDate(fecha);
}

function eliminarEvento(id){
  const ev = DB.eventos.find(x=>x.id===id);
  confirmModal({
    title:`¿Eliminar ${ev.tipo==='aviso'?'aviso':'evento'}?`,
    body:`Se eliminará <strong>${ev.titulo}</strong> permanentemente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm:()=>{ DB.eventos = DB.eventos.filter(x=>x.id!==id); toast('success','Eliminado correctamente','El registro se eliminó.'); if(currentView==='calendario') render(); }
  });
}

function verDia(fecha){
  const eventosDia = DB.eventos.filter(e=>e.fecha===fecha);
  const notasDia = DB.notas.filter(n=>n.fecha===fecha && n.usuarioId===SESSION.user.id).map(n=>({...n, tipo:'nota'}));
  const items = [...eventosDia, ...notasDia];

  openModal(`
    <div class="modal-header"><h3>${formatFecha(fecha)}</h3></div>
    <div class="modal-body">
      ${items.length ? items.map(ev=>{
        const isNota = ev.tipo==='nota';
        const puedeGestionar = isNota ? true : (SESSION.role==='profesor' || SESSION.role==='admin');
        return `
        <div class="list-row">
          <span style="font-size:18px;">${ev.tipo==='aviso'?'📢':isNota?'📝':'🎉'}</span>
          <div class="list-row-main"><strong>${ev.titulo}</strong><span>${ev.hora?ev.hora+' · ':''}${ev.info || ev.creador || ''}</span></div>
          ${puedeGestionar ? `
            <div class="row-actions">
              <button class="icon-action" data-action="${isNota?'editar-nota':'editar-evento'}" data-id="${ev.id}" title="Editar">✏️</button>
              <button class="icon-action danger" data-action="${isNota?'eliminar-nota':'eliminar-evento'}" data-id="${ev.id}" title="Eliminar">🗑️</button>
            </div>` : ''}
        </div>`;
      }).join('') : emptyState('🗓️','Sin actividades','No hay eventos ni notas para este día.')}
    </div>
    <div class="modal-footer"><button class="btn btn-dark" data-close>Cerrar</button></div>
  `);
}

/* ---------- NOTIFICACIONES (antes "Correo") ---------- */
let mailFolder = 'todos';
function renderCorreo(){
  const list = mailFolder==='nuevos' ? DB.correos.filter(c=>!c.leido) : DB.correos;
  const iconMap = { sistema:'⚙️', evento:'🎉', nota:'📝', persona:'👤' };

  return `
    <div class="view-header">
      <div><h1>Notificaciones</h1><p>Consulta los avisos, recordatorios y novedades de la plataforma.</p></div>
    </div>

    <div class="mail-layout">
      <div class="card mail-folders">
        <button class="mail-folder-btn ${mailFolder==='todos'?'active':''}" data-action="mail-folder" data-folder="todos">📥 Todas <span>${DB.correos.length}</span></button>
        <button class="mail-folder-btn ${mailFolder==='nuevos'?'active':''}" data-action="mail-folder" data-folder="nuevos">🔵 Nuevas <span>${DB.correos.filter(c=>!c.leido).length}</span></button>
        <button class="mail-folder-btn" data-action="marcar-todos-leidos">✔️ Marcar todo leído</button>
      </div>

      <div class="card" style="padding:0;">
        ${list.length ? list.map(c=>`
          <div class="mail-item ${!c.leido?'unread':''}" data-action="abrir-correo" data-id="${c.id}">
            <span class="mail-type-ico">${iconMap[c.tipo]}</span>
            <div class="mail-item-body">
              <span class="mail-from">${c.de}</span>
              <div class="mail-subject">${c.asunto}</div>
              <div class="mail-preview">${c.preview}</div>
            </div>
            <span class="mail-time">${c.hora}</span>
          </div>`).join('') : `<div style="padding:20px;">${emptyState('📭','Sin notificaciones','No tienes notificaciones en esta carpeta.')}</div>`}
      </div>
    </div>
  `;
}

function abrirCorreo(id){
  const c = DB.correos.find(x=>x.id===id);
  c.leido = true;
  updateMailBadge();
  openModal(`
    <div class="modal-header"><h3>${c.asunto}</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <p style="font-size:12.5px;color:var(--gris-texto);margin-bottom:14px;"><strong style="color:var(--text-heading);">${c.de}</strong> · ${c.hora}</p>
      <p style="font-size:13.5px;line-height:1.6;color:var(--text-body);">${c.preview} Este es contenido de ejemplo del prototipo para mostrar cómo se vería la notificación completa dentro de DAINO.</p>
    </div>
    <div class="modal-footer">
      <button class="btn btn-dark" data-close>Cerrar</button>
    </div>
  `);
  if(currentView==='correo') render();
}

function updateMailBadge(){
  const n = DB.correos.filter(c=>!c.leido).length;
  const badge = $('#mail-badge');
  if(!badge) return;
  if(n>0){ badge.style.display='inline-block'; badge.textContent = n; } else { badge.style.display='none'; }
}

/* ---------- USUARIOS (admin) ---------- */
function renderUsuarios(){
  return `
    <div class="view-header">
      <div><h1>Gestión de usuarios</h1><p>Administra a los usuarios del sistema DAINO.</p></div>
      <button class="btn btn-primary" data-action="crear-usuario">+ Crear usuario</button>
    </div>
    <div class="card">
      <div class="table-wrap">
        <table>
          <thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Estado</th><th>Acciones</th></tr></thead>
          <tbody>
            ${DB.usuarios.map(u=>`
              <tr>
                <td>${u.nombre}</td>
                <td>${u.correo}</td>
                <td><span class="badge badge-blue">${roleLabelOf(u.rol)}</span></td>
                <td><span class="badge ${u.activo?'badge-green':'badge-red'}">${u.activo?'Activo':'Inactivo'}</span></td>
                <td class="row-actions">
                  <button class="icon-action" data-action="editar-usuario" data-id="${u.id}" title="Editar">✏️</button>
                  <button class="icon-action danger" data-action="eliminar-usuario" data-id="${u.id}" title="Eliminar">🗑️</button>
                </td>
              </tr>`).join('')}
          </tbody>
        </table>
      </div>
    </div>
  `;
}

function crearUsuarioModal(){
  openModal(`
    <div class="modal-header"><h3>Crear usuario</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-crear-usuario" novalidate>
        <div class="field"><label for="cu-nombre">Nombre completo</label><input id="cu-nombre" placeholder="Nombre Apellido"><span class="field-error" data-error-for="cu-nombre"></span></div>
        <div class="field"><label for="cu-correo">Correo institucional</label><input id="cu-correo" placeholder="nombre@upsin.edu.mx"><span class="field-error" data-error-for="cu-correo"></span></div>
        <div class="field"><label>Rol</label>${dselHTML('cu-rol', [{value:'alumno',label:'Alumno'},{value:'profesor',label:'Profesor'},{value:'admin',label:'Administrador'}], 'alumno')}</div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-usuario">Crear usuario</button>
    </div>
  `);
  wireNombreAutoClean('cu-nombre');
}

function guardarUsuario(){
  const nameCheck = validateNombre($('#cu-nombre').value);
  const correo = $('#cu-correo').value.trim();
  const emailCheck = validateEmailUpsin(correo);
  let ok = true;
  if(!nameCheck.valid){ setError('cu-nombre', nameCheck.message); ok=false; } else setError('cu-nombre','');
  if(!emailCheck.valid){ setError('cu-correo', emailCheck.message); ok=false; } else setError('cu-correo','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.usuarios.push({ id:Date.now(), nombre:nameCheck.normalized, correo, password:'Temporal123', rol:$('#cu-rol').dataset.value, activo:true });
  closeModal();
  toast('success','Usuario creado', `${nameCheck.normalized} fue registrado correctamente.`);
  render();
}

function eliminarUsuario(id){
  const u = DB.usuarios.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar usuario?',
    body:`Se eliminará a <strong>${u.nombre}</strong> del sistema de forma permanente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm:()=>{ DB.usuarios = DB.usuarios.filter(x=>x.id!==id); toast('success','Usuario eliminado','El registro se eliminó correctamente.'); render(); }
  });
}

function editarUsuarioModal(id){
  const u = DB.usuarios.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar usuario</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-editar-usuario" novalidate>
        <div class="field"><label for="eu-nombre">Nombre</label><input id="eu-nombre" value="${u.nombre}"><span class="field-error" data-error-for="eu-nombre"></span></div>
        <div class="field"><label for="eu-correo">Correo</label><input id="eu-correo" value="${u.correo}"><span class="field-error" data-error-for="eu-correo"></span></div>
        <div class="field">
          <label>Cuenta activa</label>
          <label class="toggle"><input type="checkbox" id="eu-activo" ${u.activo?'checked':''}><span class="toggle-slider"></span></label>
        </div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-edicion-usuario" data-id="${u.id}">Guardar</button>
    </div>
  `);
  wireNombreAutoClean('eu-nombre');
}

function guardarEdicionUsuario(id){
  const nameCheck = validateNombre($('#eu-nombre').value);
  const correo = $('#eu-correo').value.trim();
  const emailCheck = validateEmailUpsin(correo);
  let ok = true;
  if(!nameCheck.valid){ setError('eu-nombre', nameCheck.message); ok=false; } else setError('eu-nombre','');
  if(!emailCheck.valid){ setError('eu-correo', emailCheck.message); ok=false; } else setError('eu-correo','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  const u = DB.usuarios.find(x=>x.id===id);
  u.nombre=nameCheck.normalized; u.correo=correo; u.activo=$('#eu-activo').checked;
  closeModal();
  toast('success','Usuario actualizado','Los cambios se guardaron correctamente.');
  render();
}

/* ---------- CONFIGURACIÓN (admin) ---------- */
function renderConfig(){
  return `
    <div class="view-header"><div><h1>Configuración general</h1><p>Ajustes globales de la plataforma DAINO.</p></div></div>
    <div class="grid grid-2">
      <div class="card">
        <h3 class="section-title">Facultades</h3>
        ${DB.facultades.map(f=>`
          <div class="list-row">
            <span style="font-size:18px;">🏛️</span>
            <div class="list-row-main"><strong>${f.nombre}</strong></div>
            <div class="row-actions">
              <button class="icon-action" data-action="editar-facultad" data-id="${f.id}" title="Editar">✏️</button>
              <button class="icon-action danger" data-action="eliminar-facultad" data-id="${f.id}" title="Eliminar">🗑️</button>
            </div>
          </div>`).join('')}
        <button class="btn btn-outline btn-sm" style="margin-top:10px;" data-action="crear-facultad">+ Agregar facultad</button>
      </div>
      <div class="card">
        <h3 class="section-title">Notificaciones del sistema</h3>
        <div class="list-row"><div class="list-row-main"><strong>Avisos de mantenimiento</strong><span>Enviar por correo automáticamente</span></div>
          <label class="toggle"><input type="checkbox" checked><span class="toggle-slider"></span></label></div>
        <div class="list-row"><div class="list-row-main"><strong>Recordatorios de eventos</strong><span>24 horas antes del evento</span></div>
          <label class="toggle"><input type="checkbox" checked><span class="toggle-slider"></span></label></div>
        <div class="list-row"><div class="list-row-main"><strong>Registro abierto</strong><span>Permitir autoregistro de alumnos</span></div>
          <label class="toggle"><input type="checkbox"><span class="toggle-slider"></span></label></div>
      </div>
    </div>
    <div style="margin-top:20px;text-align:right;">
      <button class="btn btn-primary" data-action="guardar-config">Guardar cambios</button>
    </div>
  `;
}

function crearFacultadModal(){
  openModal(`
    <div class="modal-header"><h3>Agregar facultad</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-crear-facultad" novalidate>
        <div class="field"><label for="fac-nombre">Nombre de la facultad</label><input id="fac-nombre" placeholder="Facultad de…"><span class="field-error" data-error-for="fac-nombre"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-nueva-facultad">Guardar</button>
    </div>
  `);
}

function guardarNuevaFacultad(){
  const nombre = $('#fac-nombre').value.trim();
  if(!nombre){ setError('fac-nombre','Escribe el nombre de la facultad.'); toast('error','Falta información','Escribe un nombre.'); return; }
  DB.facultades.push({ id:Date.now(), nombre });
  closeModal();
  toast('success','Facultad agregada', `${nombre} fue registrada.`);
  render();
}

function editarFacultadModal(id){
  const f = DB.facultades.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar facultad</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-editar-facultad" novalidate>
        <div class="field"><label for="fac-edit-nombre">Nombre</label><input id="fac-edit-nombre" value="${f.nombre}"><span class="field-error" data-error-for="fac-edit-nombre"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-edicion-facultad" data-id="${f.id}">Guardar</button>
    </div>
  `);
}

function guardarEdicionFacultad(id){
  const nombre = $('#fac-edit-nombre').value.trim();
  if(!nombre){ setError('fac-edit-nombre','El nombre es obligatorio.'); toast('error','Falta información','Escribe un nombre.'); return; }
  const f = DB.facultades.find(x=>x.id===id);
  f.nombre = nombre;
  closeModal();
  toast('success','Facultad actualizada','Los cambios se guardaron correctamente.');
  render();
}

function eliminarFacultad(id){
  const f = DB.facultades.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar facultad?',
    body:`Se eliminará <strong>${f.nombre}</strong> permanentemente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm:()=>{ DB.facultades = DB.facultades.filter(x=>x.id!==id); toast('success','Facultad eliminada','El registro se eliminó correctamente.'); render(); }
  });
}

/* ---------- PERFIL ---------- */
function renderPerfil(){
  const u = SESSION.user;
  return `
    <div class="view-header"><div><h1>Mi cuenta</h1><p>Consulta y actualiza tu información personal.</p></div></div>
    <div class="grid grid-2" style="align-items:start;">
      <div class="card">
        <div style="text-align:center;margin-bottom:16px;">
          <div class="avatar-lg" style="margin:0 auto 10px;width:76px;height:76px;font-size:26px;">${initials(u.nombre)}</div>
          <strong style="font-size:16px;">${u.nombre}</strong><br><span style="color:var(--gris-texto);font-size:13px;">${roleLabelOf(SESSION.role)}</span>
        </div>
        <div class="field"><label>Correo institucional</label><input value="${u.correo}" disabled></div>
        ${u.matricula ? `<div class="field"><label>Matrícula</label><input value="${u.matricula}" disabled></div>` : ''}
        ${u.carrera ? `<div class="field"><label>Carrera</label><input value="${u.carrera}" disabled></div>` : ''}
        ${u.academia ? `<div class="field"><label>Academia</label><input value="${u.academia}" disabled></div>` : ''}
        <button class="btn btn-outline btn-block" data-action="editar-mi-perfil">Editar información</button>
      </div>
      <div class="card">
        <h3 class="section-title">Seguridad</h3>
        <p style="font-size:13px;color:var(--gris-texto);margin-bottom:14px;">Actualiza tu contraseña periódicamente para mantener tu cuenta segura.</p>
        <button class="btn btn-dark btn-block" data-action="cambiar-contrasena">Cambiar contraseña</button>
      </div>

      <div class="card">
        <h3 class="section-title">Preferencias de la aplicación</h3>
        <div class="list-row">
          <span style="font-size:18px;">🌙</span>
          <div class="list-row-main"><strong>Modo oscuro</strong><span>Cambia la apariencia de DAINO para reducir el brillo.</span></div>
          <label class="toggle"><input type="checkbox" id="dark-mode-toggle" ${getStoredTheme()==='dark'?'checked':''}><span class="toggle-slider"></span></label>
        </div>
      </div>
    </div>
  `;
}

function editarMiPerfilModal(){
  const u = SESSION.user;
  openModal(`
    <div class="modal-header"><h3>Editar mi información</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-mi-perfil" novalidate>
        <div class="field"><label for="mp-nombre">Nombre</label><input id="mp-nombre" value="${u.nombre}"><span class="field-error" data-error-for="mp-nombre"></span></div>
        <div class="field"><label for="mp-correo">Correo</label><input id="mp-correo" value="${u.correo}"><span class="field-error" data-error-for="mp-correo"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-mi-perfil">Guardar</button>
    </div>
  `);
  wireNombreAutoClean('mp-nombre');
}

function guardarMiPerfil(){
  const nameCheck = validateNombre($('#mp-nombre').value);
  const correo = $('#mp-correo').value.trim();
  const emailCheck = validateEmailUpsin(correo);
  let ok = true;
  if(!nameCheck.valid){ setError('mp-nombre', nameCheck.message); ok=false; } else setError('mp-nombre','');
  if(!emailCheck.valid){ setError('mp-correo', emailCheck.message); ok=false; } else setError('mp-correo','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  SESSION.user.nombre = nameCheck.normalized; SESSION.user.correo = correo;
  $('#sidebar-user-name').textContent = nameCheck.normalized;
  $('#sidebar-avatar').textContent = initials(nameCheck.normalized);
  $('#topbar-avatar').textContent = initials(nameCheck.normalized);
  closeModal();
  toast('success','Perfil actualizado','Tu información se guardó correctamente.');
  render();
}

function cambiarContrasenaModal(){
  openModal(`
    <div class="modal-header"><h3>Cambiar contraseña</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-cambiar-pass" novalidate>
        <div class="field"><label for="pw-actual">Contraseña actual</label><input id="pw-actual" type="password"><span class="field-error" data-error-for="pw-actual"></span></div>
        <div class="field"><label for="pw-nueva">Nueva contraseña</label>
          <div class="pass-wrap"><input id="pw-nueva" type="password"><button type="button" class="pass-toggle" data-toggle="pw-nueva" aria-label="Mostrar contraseña">👁</button></div>
          <span class="field-error" data-error-for="pw-nueva"></span>
        </div>
        <div class="field"><label for="pw-confirmar">Confirmar contraseña</label>
          <div class="pass-wrap"><input id="pw-confirmar" type="password"><button type="button" class="pass-toggle" data-toggle="pw-confirmar" aria-label="Mostrar contraseña">👁</button></div>
          <span class="field-error" data-error-for="pw-confirmar"></span>
        </div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="guardar-nueva-pass">Guardar</button>
    </div>
  `);
}

function guardarNuevaPass(){
  const actual = $('#pw-actual').value;
  const nueva = $('#pw-nueva').value;
  const conf = $('#pw-confirmar').value;
  let ok = true;
  if(!actual){ setError('pw-actual','Escribe tu contraseña actual.'); ok=false; }
  else if(actual !== SESSION.user.password){ setError('pw-actual','La contraseña actual no es correcta.'); ok=false; }
  else setError('pw-actual','');
  if(!nueva || nueva.length<8){ setError('pw-nueva','Debe tener al menos 8 caracteres.'); ok=false; } else setError('pw-nueva','');
  if(nueva !== conf){ setError('pw-confirmar','Las contraseñas no coinciden.'); ok=false; } else setError('pw-confirmar','');
  if(!ok){ toast('error','No se pudo actualizar','Revisa los campos marcados.'); return; }

  SESSION.user.password = nueva;
  closeModal();
  toast('success','Contraseña actualizada','Tu contraseña se cambió correctamente.');
}

/* ---------- Access denied / 404 ---------- */
function renderAccessDenied(){
  viewArea.innerHTML = `
    <div class="status-view">
      <div class="status-emoji">🔒</div>
      <h2>Acceso denegado</h2>
      <p>No tienes permisos para entrar a esta página.</p>
      <button class="btn btn-primary" data-action="goto-inicio">Volver al inicio</button>
    </div>`;
  wireViewEvents();
}

function emptyState(icon, title, desc){
  return `<div class="empty-state"><div class="empty-ico">${icon}</div><strong>${title}</strong><p>${desc}</p></div>`;
}

/* ============================================================
   MODAL SYSTEM
   ============================================================ */
const modalRoot = $('#modal-root');
const modalBackdrop = $('#modal-backdrop');

function openModal(innerHTML, opts={}){
  modalRoot.innerHTML = `<div class="modal ${opts.small?'small':''}" id="active-modal">${innerHTML}</div>`;
  modalBackdrop.hidden = false;
  requestAnimationFrame(()=>{
    modalBackdrop.classList.add('show');
    $('#active-modal').classList.add('show');
  });
}
function closeModal(){
  const m = $('#active-modal');
  if(!m) return;
  m.classList.remove('show');
  modalBackdrop.classList.remove('show');
  setTimeout(()=>{ modalRoot.innerHTML=''; modalBackdrop.hidden = true; }, 200);
}
modalBackdrop.addEventListener('click', closeModal);
document.addEventListener('keydown', (e)=>{ if(e.key === 'Escape') closeModal(); });

function confirmModal({title, body, confirmText='Confirmar', confirmClass='btn-primary', onConfirm}){
  openModal(`
    <div class="modal-body" style="text-align:center;padding-top:26px;">
      <div class="modal-icon warn">⚠️</div>
      <h3 style="margin:0 0 8px;color:var(--text-heading);">${title}</h3>
      <p style="color:var(--gris-texto);font-size:13.5px;">${body}</p>
    </div>
    <div class="modal-footer" style="justify-content:center;">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn ${confirmClass}" id="confirm-action-btn">${confirmText}</button>
    </div>
  `, {small:true});
  $('#confirm-action-btn').addEventListener('click', ()=>{ closeModal(); onConfirm(); });
}

/* ============================================================
   CUSTOM SELECT (dsel) — rounded dropdown replacing native <select>
   ============================================================ */
const DSEL_HANDLERS = {};

function dselHTML(id, options, selectedValue, placeholder){
  const sel = options.find(o=>String(o.value)===String(selectedValue));
  const label = sel ? sel.label : (placeholder || 'Selecciona');
  return `
    <div class="dsel dsel-inline" id="${id}" data-value="${selectedValue!=null?selectedValue:''}">
      <button type="button" class="dsel-btn"><span class="dsel-label">${label}</span><span class="dsel-chevron">▾</span></button>
      <div class="dsel-menu">
        ${options.map(o=>`<div class="dsel-option ${String(o.value)===String(selectedValue)?'selected':''}" data-value="${o.value}">${o.label}</div>`).join('')}
      </div>
    </div>`;
}

function registerDsel(id, onChange){ DSEL_HANDLERS[id] = onChange; }

document.addEventListener('click', (e)=>{
  const dselBtn = e.target.closest('.dsel-btn');
  if(dselBtn){
    const dsel = dselBtn.closest('.dsel');
    const wasOpen = dsel.classList.contains('open');
    $$('.dsel.open').forEach(d=>{ if(d!==dsel) d.classList.remove('open'); });
    dsel.classList.toggle('open', !wasOpen);
    return;
  }
  const opt = e.target.closest('.dsel-option');
  if(opt){
    const dsel = opt.closest('.dsel');
    const value = opt.dataset.value;
    dsel.dataset.value = value;
    const labelEl = $('.dsel-label', dsel);
    if(labelEl) labelEl.textContent = opt.textContent;
    $$('.dsel-option', dsel).forEach(o=>o.classList.remove('selected'));
    opt.classList.add('selected');
    dsel.classList.remove('open');
    const handler = DSEL_HANDLERS[dsel.id];
    if(handler) handler(value);
    return;
  }
  if(!e.target.closest('.dsel')){
    $$('.dsel.open').forEach(d=>d.classList.remove('open'));
  }
});

/* ============================================================
   CUSTOM DATE / DATETIME PICKER
   ============================================================ */
const DT_STATE = {};
const DT_MIN_YEAR = new Date().getFullYear();
const DT_MAX_YEAR = DT_MIN_YEAR + 2;

function dtFieldHTML(fieldId, opts={}){
  const now = new Date();
  let year = now.getFullYear(), month = now.getMonth(), day = null, hour=9, minute=0, ampm='AM';
  if(opts.initialISO){
    const d = new Date(opts.initialISO+'T00:00:00');
    year = d.getFullYear(); month = d.getMonth(); day = d.getDate();
  }
  if(opts.initialHora){
    const [h,m] = opts.initialHora.split(':').map(Number);
    ampm = h>=12 ? 'PM':'AM';
    hour = h % 12; if(hour===0) hour = 12;
    minute = m||0;
  }
  DT_STATE[fieldId] = { year, month, day, hour, minute, ampm, withTime: !!opts.withTime };
  return `
    <div class="dt-popover-wrap">
      <div class="dt-field ${day?'':'placeholder'}" data-dt-open="${fieldId}" id="${fieldId}-display">
        <span class="dt-ico">📅</span><span class="dt-text">${day ? formatDtDisplay(fieldId) : 'Selecciona fecha'+(opts.withTime?' y hora':'')}</span>
      </div>
      <div class="dt-popover" id="${fieldId}-popover"></div>
    </div>`;
}

function formatDtDisplay(fieldId){
  const s = DT_STATE[fieldId];
  if(!s || !s.day) return '';
  const d = new Date(s.year, s.month, s.day);
  let txt = d.toLocaleDateString('es-MX', {day:'numeric', month:'long', year:'numeric'});
  if(s.withTime){
    const h = String(s.hour).padStart(2,'0');
    const m = String(s.minute).padStart(2,'0');
    txt += ` · ${h}:${m} ${s.ampm==='AM'?'a. m.':'p. m.'}`;
  }
  return txt;
}

function dtISO(fieldId){
  const s = DT_STATE[fieldId];
  if(!s || !s.day) return '';
  return `${s.year}-${String(s.month+1).padStart(2,'0')}-${String(s.day).padStart(2,'0')}`;
}
function dt24Hour(fieldId){
  const s = DT_STATE[fieldId];
  if(!s || !s.withTime) return '';
  let h = s.hour % 12;
  if(s.ampm === 'PM') h += 12;
  return `${String(h).padStart(2,'0')}:${String(s.minute).padStart(2,'0')}`;
}

function setDtError(fieldId, msg){
  const display = document.getElementById(`${fieldId}-display`);
  const errEl = document.querySelector(`[data-error-for="${fieldId}"]`);
  if(display) display.style.borderColor = msg ? 'var(--rojo)' : '';
  if(errEl) errEl.textContent = msg || '';
}

function renderDtPopoverBody(fieldId){
  const s = DT_STATE[fieldId];
  const firstDay = new Date(s.year, s.month, 1).getDay();
  const daysInMonth = new Date(s.year, s.month+1, 0).getDate();
  const monthOptions = MESES.map((m,i)=>({value:i,label:m}));
  const yearOptions = [];
  for(let y=DT_MIN_YEAR; y<=DT_MAX_YEAR; y++) yearOptions.push({value:y,label:String(y)});

  const atMin = s.year===DT_MIN_YEAR && s.month===0;
  const atMax = s.year===DT_MAX_YEAR && s.month===11;

  let daysHTML = '';
  for(let i=0;i<firstDay;i++) daysHTML += `<div class="dt-day empty"></div>`;
  const today = new Date();
  for(let d=1; d<=daysInMonth; d++){
    const isToday = today.getFullYear()===s.year && today.getMonth()===s.month && today.getDate()===d;
    const isSelected = s.day === d;
    daysHTML += `<button type="button" class="dt-day ${isSelected?'selected':''} ${isToday?'today':''}" data-dt-day="${d}">${d}</button>`;
  }

  let timeHTML = '';
  if(s.withTime){
    const hourOpts = Array.from({length:12},(_,i)=>({value:i+1,label:String(i+1)}));
    const minOpts = [0,15,30,45].map(m=>({value:m,label:String(m).padStart(2,'0')}));
    const ampmOpts = [{value:'AM',label:'a. m.'},{value:'PM',label:'p. m.'}];
    timeHTML = `
      <div class="dt-time-row">
        ${dselHTML(`${fieldId}-hour`, hourOpts, s.hour)}
        ${dselHTML(`${fieldId}-min`, minOpts, s.minute)}
        ${dselHTML(`${fieldId}-ampm`, ampmOpts, s.ampm)}
      </div>`;
  }

  return `
    <div class="dt-popover-head">
      <button type="button" class="dt-nav-btn" data-dt-nav="-1" data-field="${fieldId}" ${atMin?'disabled':''}>‹</button>
      ${dselHTML(`${fieldId}-month`, monthOptions, s.month)}
      ${dselHTML(`${fieldId}-year`, yearOptions, s.year)}
      <button type="button" class="dt-nav-btn" data-dt-nav="1" data-field="${fieldId}" ${atMax?'disabled':''}>›</button>
    </div>
    <div class="dt-days-grid">
      ${DOW.map(d=>`<div class="dt-dow">${d[0]}</div>`).join('')}
      ${daysHTML}
    </div>
    ${timeHTML}
    <div class="dt-popover-footer">
      <button type="button" class="btn btn-ghost btn-sm" data-dt-cancel="${fieldId}">Cancelar</button>
      <button type="button" class="btn btn-primary btn-sm" data-dt-accept="${fieldId}">Aceptar</button>
    </div>
  `;
}

function wireDtPopoverHandlers(fieldId){
  registerDsel(`${fieldId}-month`, (val)=>{
    DT_STATE[fieldId].month = Number(val);
    clampDtDay(fieldId);
    refreshDtPopover(fieldId);
  });
  registerDsel(`${fieldId}-year`, (val)=>{
    DT_STATE[fieldId].year = Number(val);
    clampDtDay(fieldId);
    refreshDtPopover(fieldId);
  });
  if(DT_STATE[fieldId].withTime){
    registerDsel(`${fieldId}-hour`, (val)=>{ DT_STATE[fieldId].hour = Number(val); });
    registerDsel(`${fieldId}-min`, (val)=>{ DT_STATE[fieldId].minute = Number(val); });
    registerDsel(`${fieldId}-ampm`, (val)=>{ DT_STATE[fieldId].ampm = val; });
  }
}

function clampDtDay(fieldId){
  const s = DT_STATE[fieldId];
  const daysInMonth = new Date(s.year, s.month+1, 0).getDate();
  if(s.day && s.day > daysInMonth) s.day = null;
}

function refreshDtPopover(fieldId){
  const pop = document.getElementById(`${fieldId}-popover`);
  if(!pop) return;
  pop.innerHTML = renderDtPopoverBody(fieldId);
  wireDtPopoverHandlers(fieldId);
}

function toggleDtPopover(fieldId){
  const pop = document.getElementById(`${fieldId}-popover`);
  if(!pop) return;
  const isOpen = pop.classList.contains('show');
  $$('.dt-popover.show').forEach(p=>p.classList.remove('show'));
  $$('.dsel.open').forEach(d=>d.classList.remove('open'));
  if(!isOpen){
    pop.innerHTML = renderDtPopoverBody(fieldId);
    wireDtPopoverHandlers(fieldId);
    pop.classList.add('show');
  }
}
function closeDtPopover(fieldId){
  const pop = document.getElementById(`${fieldId}-popover`);
  if(pop) pop.classList.remove('show');
}

document.addEventListener('click', (e)=>{
  const openTrigger = e.target.closest('[data-dt-open]');
  if(openTrigger){ toggleDtPopover(openTrigger.dataset.dtOpen); return; }

  const dayBtn = e.target.closest('[data-dt-day]');
  if(dayBtn && dayBtn.closest('.dt-popover')){
    const pop = dayBtn.closest('.dt-popover');
    const fieldId = pop.id.replace('-popover','');
    DT_STATE[fieldId].day = Number(dayBtn.dataset.dtDay);
    refreshDtPopover(fieldId);
    return;
  }

  const navBtn = e.target.closest('[data-dt-nav]');
  if(navBtn){
    const fieldId = navBtn.dataset.field;
    const delta = Number(navBtn.dataset.dtNav);
    const s = DT_STATE[fieldId];
    let newMonth = s.month + delta, newYear = s.year;
    if(newMonth<0){ newMonth=11; newYear--; }
    if(newMonth>11){ newMonth=0; newYear++; }
    if(newYear < DT_MIN_YEAR || newYear > DT_MAX_YEAR) return;
    s.month = newMonth; s.year = newYear;
    clampDtDay(fieldId);
    refreshDtPopover(fieldId);
    return;
  }

  const cancelBtn = e.target.closest('[data-dt-cancel]');
  if(cancelBtn){ closeDtPopover(cancelBtn.dataset.dtCancel); return; }

  const acceptBtn = e.target.closest('[data-dt-accept]');
  if(acceptBtn){
    const fieldId = acceptBtn.dataset.dtAccept;
    if(!DT_STATE[fieldId].day){
      toast('error','Falta la fecha','Selecciona un día en el calendario.');
      return;
    }
    const display = document.getElementById(`${fieldId}-display`);
    display.classList.remove('placeholder');
    display.querySelector('.dt-text').textContent = formatDtDisplay(fieldId);
    setDtError(fieldId, '');
    closeDtPopover(fieldId);
    return;
  }

  if(!e.target.closest('.dt-popover-wrap')){
    $$('.dt-popover.show').forEach(p=>p.classList.remove('show'));
  }
});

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
    case 'ver-profesor': verPerfilProfesor(id); break;
    case 'editar-perfil-profesor': editarPerfilProfesor(id); break;
    case 'guardar-profesor': guardarProfesor(id); break;
    case 'open-gestion-profesores': gestionProfesores(); break;
    case 'crear-profesor': crearProfesorForm(); break;
    case 'guardar-nuevo-profesor': guardarNuevoProfesor(); break;
    case 'eliminar-profesor': eliminarProfesor(id); break;

    case 'ver-materia': verMateria(id); break;
    case 'editar-materia': editarMateria(id); break;
    case 'guardar-materia': guardarMateria(id); break;
    case 'crear-materia': crearMateriaForm(); break;
    case 'crear-materia-nueva': crearMateriaNuevaForm(); break;
    case 'guardar-nueva-materia': guardarNuevaMateria(); break;
    case 'eliminar-materia': eliminarMateria(id); break;

    case 'cal-prev': calState.month--; if(calState.month<0){calState.month=11;calState.year--;} render(); break;
    case 'cal-next': calState.month++; if(calState.month>11){calState.month=0;calState.year++;} render(); break;
    case 'abrir-crear-nota': crearNotaModal(); break;
    case 'guardar-nota': guardarNota(); break;
    case 'editar-nota': editarNotaModal(id); break;
    case 'guardar-edicion-nota': guardarEdicionNota(id); break;
    case 'eliminar-nota': eliminarNota(id); break;
    case 'open-create-evento': crearEventoModal(); break;
    case 'guardar-evento': guardarEvento(); break;
    case 'editar-evento': editarEventoModal(id); break;
    case 'guardar-edicion-evento': guardarEdicionEvento(id); break;
    case 'eliminar-evento': eliminarEvento(id); break;
    case 'ver-dia': verDia(actionEl.dataset.fecha); break;
    case 'ir-a-aviso': goToCalendarDate(actionEl.dataset.fecha, true); break;

    case 'mail-folder': mailFolder = actionEl.dataset.folder; render(); break;
    case 'abrir-correo': abrirCorreo(id); break;
    case 'marcar-todos-leidos': DB.correos.forEach(c=>c.leido=true); updateMailBadge(); render(); toast('success','Listo','Todas las notificaciones se marcaron como leídas.'); break;

    case 'crear-usuario': crearUsuarioModal(); break;
    case 'guardar-usuario': guardarUsuario(); break;
    case 'eliminar-usuario': eliminarUsuario(id); break;
    case 'editar-usuario': editarUsuarioModal(id); break;
    case 'guardar-edicion-usuario': guardarEdicionUsuario(id); break;
    case 'guardar-config': toast('success','Configuración guardada','Los cambios se aplicaron correctamente.'); break;
    case 'crear-facultad': crearFacultadModal(); break;
    case 'guardar-nueva-facultad': guardarNuevaFacultad(); break;
    case 'editar-facultad': editarFacultadModal(id); break;
    case 'guardar-edicion-facultad': guardarEdicionFacultad(id); break;
    case 'eliminar-facultad': eliminarFacultad(id); break;

    case 'editar-mi-perfil': editarMiPerfilModal(); break;
    case 'guardar-mi-perfil': guardarMiPerfil(); break;
    case 'cambiar-contrasena': cambiarContrasenaModal(); break;
    case 'guardar-nueva-pass': guardarNuevaPass(); break;

    case 'goto-inicio': navigate('inicio'); break;
    case 'goto-calendario': navigate('calendario'); break;
    case 'goto-materias': navigate('materias'); break;
  }
});

/* Filter bar listeners re-wired every render */
function wireViewEvents(){
  registerDsel('prof-filter-materia', (val)=>{ profFilters.materia = val; render(); });
  registerDsel('prof-filter-carrera', (val)=>{ profFilters.carrera = val; render(); });
  registerDsel('mat-filter-carrera', (val)=>{ matFilters.carrera = val; render(); });
  registerDsel('cal-month-select', (val)=>{ calState.month = Number(val); render(); });
  registerDsel('cal-year-select', (val)=>{ calState.year = Number(val); render(); });

  const bell = $('#btn-bell');
  if(bell) bell.onclick = ()=>{ navigate('correo'); };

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

/* ============================================================
   GLOBAL SEARCH
   ============================================================ */
const searchInput = $('#global-search');
const searchResultsBox = $('#search-results');

function runGlobalSearch(q){
  q = q.trim().toLowerCase();
  if(!q){ searchResultsBox.hidden = true; searchResultsBox.innerHTML=''; return; }

  const profMatches = DB.profesores.filter(p =>
    p.nombre.toLowerCase().includes(q) || p.academia.toLowerCase().includes(q) ||
    materiasDeProfesor(p.id).some(g=>g.materia && g.materia.nombre.toLowerCase().includes(q)) ||
    p.carreras.some(c=>c.toLowerCase().includes(q))
  ).slice(0,4);

  const matMatches = DB.materias.filter(m =>
    m.nombre.toLowerCase().includes(q) || m.clave.toLowerCase().includes(q) || m.carrera.toLowerCase().includes(q)
  ).slice(0,4);

  const mailMatches = DB.correos.filter(c =>
    c.asunto.toLowerCase().includes(q) || c.de.toLowerCase().includes(q) || c.preview.toLowerCase().includes(q)
  ).slice(0,4);

  const total = profMatches.length + matMatches.length + mailMatches.length;
  if(!total){
    searchResultsBox.innerHTML = `<div class="search-empty">Sin resultados para “${escapeHtml(q)}”.</div>`;
    searchResultsBox.hidden = false;
    return;
  }

  let html = '';
  if(profMatches.length){
    html += `<div class="search-result-group"><div class="search-result-group-label">Profesores</div>
      ${profMatches.map(p=>`<div class="search-result-item" data-search-action="profesor" data-id="${p.id}">👨‍🏫 ${p.nombre} <span class="res-sub">· ${p.academia}</span></div>`).join('')}
    </div>`;
  }
  if(matMatches.length){
    html += `<div class="search-result-group"><div class="search-result-group-label">Materias</div>
      ${matMatches.map(m=>`<div class="search-result-item" data-search-action="materia" data-id="${m.id}">📘 ${m.nombre} <span class="res-sub">· ${m.clave}</span></div>`).join('')}
    </div>`;
  }
  if(mailMatches.length){
    html += `<div class="search-result-group"><div class="search-result-group-label">Notificaciones</div>
      ${mailMatches.map(c=>`<div class="search-result-item" data-search-action="correo" data-id="${c.id}">🔔 ${c.asunto} <span class="res-sub">· ${c.de}</span></div>`).join('')}
    </div>`;
  }
  searchResultsBox.innerHTML = html;
  searchResultsBox.hidden = false;
}

function escapeHtml(s){ const d=document.createElement('div'); d.textContent=s; return d.innerHTML; }

if(searchInput){
  searchInput.addEventListener('input', debounce(()=> runGlobalSearch(searchInput.value), 200));
  searchInput.addEventListener('focus', ()=>{ if(searchInput.value.trim()) runGlobalSearch(searchInput.value); });
}
document.addEventListener('click', (e)=>{
  if(!e.target.closest('#search-wrap')){ searchResultsBox.hidden = true; }
});
searchResultsBox?.addEventListener('click', (e)=>{
  const item = e.target.closest('[data-search-action]');
  if(!item) return;
  const id = Number(item.dataset.id);
  const kind = item.dataset.searchAction;
  searchResultsBox.hidden = true;
  searchInput.value = '';
  if(kind==='profesor'){ navigate('profesores'); verPerfilProfesor(id); }
  else if(kind==='materia'){ navigate('materias'); verMateria(id); }
  else if(kind==='correo'){ navigate('correo'); abrirCorreo(id); }
});

/* ============================================================
   DARK MODE
   ============================================================ */
function applyTheme(theme){
  document.documentElement.setAttribute('data-theme', theme === 'dark' ? 'dark' : 'light');
  try{ localStorage.setItem('daino-theme', theme); }catch(e){}
}
function getStoredTheme(){
  try{ return localStorage.getItem('daino-theme') || 'light'; }catch(e){ return 'light'; }
}
applyTheme(getStoredTheme());

/* Init mail badge on load */
updateMailBadge();
