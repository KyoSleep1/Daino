/* ============================================================
   LOGIN / LOGOUT — app shell
   ============================================================ */
function login(user, role, accessToken=null, options={}){
  SESSION = { loggedIn:true, role, user, accessToken };
  persistDainoSession(accessToken, user.id);
  $('#auth-root').style.display = 'none';
  $('#app-root').hidden = false;

  buildSidebarNav(role);

  const roleLabel = { student:'Alumno', teacher:'Profesor', admin:'Administrador' }[role];
  $('#sidebar-user-name').textContent = user.name;
  $('#sidebar-user-role').textContent = roleLabel;
  $('#sidebar-avatar').textContent = initials(user.name);
  $('#topbar-avatar').textContent = initials(user.name);

  updateMailBadge();
  if(!options.silent) toast('success', `¡Hola, ${user.name}!`, `Iniciaste sesión como ${roleLabel.toLowerCase()}.`);
  navigate('home');
}

function logout(){
  closeModal();
  clearDainoSession();
  SESSION = { loggedIn:false, role:null, user:null, accessToken:null };
  $('#app-root').hidden = true;
  $('#auth-root').style.display = 'flex';
  $('#form-login').reset();
  setError('login-email',''); setError('login-pass','');
  showAuthScreen('login');
  toast('info','Sesión cerrada','Vuelve pronto a Daino.');
}

async function restorePersistedSession(){
  const saved = storedDainoSession();
  if(DAINO_CONFIG.useMockData){
    const user = saved?.mode === 'mock' && Number.isFinite(Number(saved.userId))
      ? DB.users.find(item=>Number(item.id) === Number(saved.userId))
      : null;
    if(!user || !user.active){
      clearDainoSession();
      return false;
    }
    login(user, user.role, null, { silent:true });
    return true;
  }
  if(!saved?.accessToken) return false;
  SESSION.accessToken = saved.accessToken;
  try{
    const auth = await DainoApi.me();
    await DainoApi.bootstrap();
    const freshUser = DB.users.find(user=>Number(user.id) === Number(auth.user.id)) || auth.user;
    login(freshUser, auth.role, saved.accessToken, { silent:true });
    return true;
  }catch(_error){
    clearDainoSession();
    SESSION = { loggedIn:false, role:null, user:null, accessToken:null };
    return false;
  }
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

$('#sidebar-user').addEventListener('click', ()=>{ navigate('profile'); closeSidebar(); });
$('#topbar-avatar-btn').addEventListener('click', ()=> navigate('profile'));

/* ---- Nav config + dynamic build per role ---- */
const NAV_ITEMS = [
  { view:'home', icon:'house', label:'Inicio', roles:['student','teacher','admin'] },
  { view:'teachers', icon:'presentation', label:'Profesores', roles:['student','teacher','admin'] },
  { view:'subjects', icon:'book-open', label:'Materias', roles:['student','teacher','admin'] },
  { view:'calendar', icon:'calendar-days', label:'Calendario', roles:['student','teacher','admin'] },
  { view:'notifications', icon:'bell', label:'Notificaciones', roles:['student','teacher','admin'], badge:true },
  { view:'users', icon:'users', label:'Usuarios', roles:['admin'] },
  { view:'faculties', icon:'landmark', label:'Facultades', roles:['admin'] },
  { view:'settings', icon:'settings', label:'Configuración', roles:['admin'] },
  { view:'profile', icon:'user', label:'Mi cuenta', roles:['student','teacher','admin'] },
];

function buildSidebarNav(role){
  const nav = $('.sidebar-nav');
  nav.innerHTML = NAV_ITEMS.filter(item => item.roles.includes(role)).map(item => `
    <button class="nav-item" data-view="${item.view}">
      <span class="nav-ico">${icon(item.icon)}</span>${item.label}
      ${item.badge ? `<span class="nav-badge" id="mail-badge" hidden>0</span>` : ''}
    </button>
  `).join('');
  refreshIcons(nav);
}

$('.sidebar-nav').addEventListener('click', (e)=>{
  const btn = e.target.closest('.nav-item[data-view]');
  if(!btn) return;
  navigate(btn.dataset.view);
  closeSidebar();
});

let currentView = 'home';
let pendingCalendarTarget = null; // {year, month, day} — set right before jumping to a specific date
let highlightDay = null;          // day number to pulse-highlight on next calendar render

function navigate(view){
  if(view === 'users' || view === 'faculties' || view === 'settings'){
    if(SESSION.role !== 'admin'){ renderAccessDenied(); currentView='denied'; setActiveNav(null); return; }
  }
  if(view === 'calendar'){
    if(pendingCalendarTarget){
      calendarState.year = pendingCalendarTarget.year;
      calendarState.month = pendingCalendarTarget.month;
      highlightDay = pendingCalendarTarget.day;
      pendingCalendarTarget = null;
    } else {
      const now = new Date();
      calendarState.year = now.getFullYear();
      calendarState.month = now.getMonth();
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
  navigate('calendar');
  if(openDetail) setTimeout(()=>viewDay(iso), 350);
}
