/* ============================================================
   AUTH SCREEN ROUTER
   ============================================================ */
let pendingEmail = '';
let pendingRegistration = null;
let pendingRecoveryCode = '';
const PASSWORD_MONKEY_PROBABILITY = 0.067;
const PASSWORD_MONKEY_MODE = Math.random() < PASSWORD_MONKEY_PROBABILITY;

function setPasswordToggleState(btn, isVisible){
  btn.innerHTML = PASSWORD_MONKEY_MODE
    ? `<span class="password-monkey" aria-hidden="true">${isVisible ? '🙈' : '🐵'}</span>`
    : icon(isVisible ? 'eye-off' : 'eye');
  btn.setAttribute('aria-label', isVisible ? 'Ocultar contraseña' : 'Mostrar contraseña');
  btn.setAttribute('aria-pressed', String(isVisible));
  btn.classList.toggle('is-visible', isVisible);
  refreshIcons(btn);
}

function resetPasswordToggles(ctx=document){
  $$('.pass-toggle', ctx).forEach(btn=>{
    const input = document.getElementById(btn.dataset.toggle);
    if(input) input.type = 'password';
    setPasswordToggleState(btn, false);
  });
}

function showAuthScreen(name){
  if(name === 'register' && DB.registrationEnabled === false){
    toast('info','Registro cerrado','El autoregistro de alumnos está desactivado.');
    name = 'login';
  }
  resetPasswordToggles($('#auth-root'));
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
  setPasswordToggleState(btn, isPass);
});

function populateRegisterFacultySelect(){
  const select = $('#reg-faculty');
  if(!select) return;
  select.innerHTML = '<option value="">Selecciona tu carrera</option>' +
    (DB.faculties || []).filter(f=>f.active !== false).map(f=>`<option value="${f.id}">${f.acronym} - ${f.name}</option>`).join('');
}

function populateRegisterGroupSelect(){
  const select = $('#reg-group');
  if(!select) return;
  const facultyId = Number($('#reg-faculty')?.value || 0);
  const groups = facultyId ? (DB.studentGroups || []).filter(g=>Number(g.facultyId) === facultyId) : [];
  select.innerHTML = '<option value="">Selecciona tu grupo</option>' +
    groups.map(g=>`<option value="${g.id}">Grupo ${g.group}</option>`).join('');
}
populateRegisterFacultySelect();
populateRegisterGroupSelect();
const registerLink = document.querySelector('[data-goto="register"]');
if(registerLink) registerLink.hidden = DB.registrationEnabled === false;
document.addEventListener('change', event=>{ if(event.target.id === 'reg-faculty') populateRegisterGroupSelect(); });

/* ---- Simulated boot / loading screen ---- */
function bootAuthScreens(){
  showAuthScreen('loading');
  setTimeout(()=> showAuthScreen('login'), 1300);
}
if(document.readyState === 'loading') window.addEventListener('DOMContentLoaded', bootAuthScreens);
else bootAuthScreens();

/* ---- LOGIN (credentials looked up against DB, role comes from the profile) ---- */
$('#form-login').addEventListener('submit', async (e)=>{
  e.preventDefault();
  const email = $('#login-email').value.trim();
  const pass = $('#login-pass').value;
  let ok = true;

  const emailCheck = validateEmailUpsin(email);
  if(!emailCheck.valid){ setError('login-email', emailCheck.message); ok=false; } else setError('login-email','');

  if(!pass){ setError('login-pass','Escribe tu contraseña.'); ok=false; } else setError('login-pass','');

  if(!ok){ toast('error','Revisa el formulario','Corrige los campos marcados antes de continuar.'); return; }

  if(!DainoApi.useMockData){
    const btn = e.target.querySelector('button[type="submit"]');
    btn.disabled = true; btn.textContent = 'Ingresando...';
    try{
      const auth = await DainoApi.login(email, pass);
      SESSION.accessToken = auth.accessToken;
      await DainoApi.bootstrap();
      btn.disabled = false; btn.textContent = 'Iniciar sesion';
      resetPasswordToggles($('#auth-root'));
      login(auth.user, auth.role, auth.accessToken);
    }catch(error){
      btn.disabled = false; btn.textContent = 'Iniciar sesion';
      setError('login-pass','Correo o contrasena incorrectos.');
      toast('error','No pudimos iniciar sesion', apiErrorMessage(error));
    }
    return;
  }

  const user = DB.users.find(u => u.email.toLowerCase() === email.toLowerCase());
  if(!user || user.password !== pass){
    setError('login-pass','Correo o contraseña incorrectos.');
    toast('error','No pudimos iniciar sesión','Verifica tu correo y contraseña.');
    return;
  }
  if(!user.active){
    toast('error','Cuenta inactiva','Tu cuenta está inactiva. Contacta al administrador.');
    return;
  }

  const btn = e.target.querySelector('button[type="submit"]');
  btn.disabled = true; btn.textContent = 'Ingresando…';
  setTimeout(()=>{
    btn.disabled = false; btn.textContent = 'Iniciar sesión';
    resetPasswordToggles($('#auth-root'));
    login(user, user.role);
  }, 600);
});

/* ---- REGISTER ---- */
wireNameAutoClean('reg-name');
$('#form-register').addEventListener('submit', async (e)=>{
  e.preventDefault();
  const nameRaw = $('#reg-name').value;
  const email = $('#reg-email').value.trim();
  const facultyId = Number($('#reg-faculty').value || 0);
  const groupId = Number($('#reg-group').value || 0);
  const pass = $('#reg-pass').value;
  const pass2 = $('#reg-pass2').value;
  let ok = true;

  const nameCheck = validateName(nameRaw);
  if(!nameCheck.valid){ setError('reg-name', nameCheck.message); ok=false; } else { setError('reg-name',''); $('#reg-name').value = nameCheck.normalized; }

  const emailCheck = validateEmailUpsin(email);
  if(!emailCheck.valid){ setError('reg-email', emailCheck.message); ok=false; } else setError('reg-email','');
  if(emailCheck.valid && !/^\d+@upsin\.edu\.mx$/i.test(email)){
    setError('reg-email','Usa tu matrícula numérica antes de @upsin.edu.mx.'); ok=false;
  }
  if(emailCheck.valid && DB.users.some(u=>u.email.toLowerCase()===email.toLowerCase())){
    setError('reg-email','Ya existe una cuenta con ese correo.');
    ok=false;
  }

  if(!facultyId){ setError('reg-faculty','Selecciona tu carrera.'); ok=false; } else setError('reg-faculty','');
  const selectedGroup = studentGroupById(groupId);
  if(!selectedGroup){ setError('reg-group','Selecciona un grupo válido.'); ok=false; }
  else if(Number(selectedGroup.facultyId) !== facultyId){ setError('reg-group','El grupo no pertenece a la carrera seleccionada.'); ok=false; }
  else setError('reg-group','');

  const strongPass = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/.test(pass);
  if(!pass){ setError('reg-pass','Crea una contraseña.'); ok=false; }
  else if(!strongPass){ setError('reg-pass','Usa mínimo 8 caracteres, mayúsculas, minúsculas y un número.'); ok=false; }
  else setError('reg-pass','');

  if(!pass2){ setError('reg-pass2','Confirma tu contraseña.'); ok=false; }
  else if(pass !== pass2){ setError('reg-pass2','Las contraseñas no coinciden.'); ok=false; }
  else setError('reg-pass2','');

  if(!ok){ toast('error','No pudimos crear tu cuenta','Revisa los campos marcados en rojo.'); return; }

  if(!DainoApi.useMockData){
    const btn = e.target.querySelector('button[type="submit"]');
    btn.disabled = true; btn.textContent = 'Creando...';
    try{
      await DainoApi.register({
        name: nameCheck.normalized,
        email,
        password: pass,
        confirmPassword: pass2,
        facultyId,
        groupId,
      });
      pendingEmail = email;
      $('#verify-email-display').textContent = email;
      toast('success','Cuenta creada','Te enviamos un codigo de verificacion.');
      showAuthScreen('verify');
    }catch(error){
      toast('error','No pudimos crear tu cuenta', apiErrorMessage(error));
    }finally{
      btn.disabled = false; btn.textContent = 'Crear cuenta';
    }
    return;
  }

  const selectedCourseGroup = DB.groups.find(g=>sameGroupLabel(g.group, selectedGroup.group));
  const selectedSubject = DB.subjects.find(m=>m.id===selectedCourseGroup?.subjectId);
  pendingEmail = email;
  pendingRegistration = {
    id: nextId(DB.users),
    name: nameCheck.normalized,
    email: email,
    password: pass,
    role: 'student',
    studentNumber: String(Date.now()).slice(-10),
    career: selectedSubject?.career || '',
    term: selectedSubject?.term || null,
    groupId,
    active: true,
  };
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
  pendingRecoveryCode = code;
  toast('success','Código verificado','Ahora puedes crear tu nueva contraseña.');
  showAuthScreen('recover-newpass');
});
$('#btn-cancel-recover').addEventListener('click', ()=>{
  $('#form-recover-step2').reset();
  $$('#code-inputs input').forEach(i=>i.value='');
  showAuthScreen('login');
});

/* ---- RECOVER PASSWORD — step 3: set new password ---- */
$('#form-recover-step3').addEventListener('submit', async (e)=>{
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

  if(!DainoApi.useMockData){
    const btn = e.target.querySelector('button[type="submit"]');
    btn.disabled = true; btn.textContent = 'Restableciendo...';
    try{
      await DainoApi.recoverPassword({
        email: pendingEmail,
        code: pendingRecoveryCode,
        password: pass,
        confirmPassword: pass2,
      });
      toast('success','Contrasena actualizada','Ya puedes iniciar sesion con tu nueva contrasena.');
      e.target.reset();
      showAuthScreen('login');
    }catch(error){
      toast('error','No se pudo actualizar', apiErrorMessage(error));
    }finally{
      btn.disabled = false; btn.textContent = 'Restablecer contrasena';
    }
    return;
  }

  const user = DB.users.find(u=>u.email.toLowerCase()===pendingEmail.toLowerCase());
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
$('#btn-verify').addEventListener('click', async ()=>{
  const code = $$('#verify-code-inputs input').map(i=>i.value).join('');
  if(code.length < 5){
    setError('verify-code','Ingresa el código completo de 5 dígitos.');
    toast('error','Código incompleto','Escribe los 5 dígitos que enviamos a tu correo.');
    return;
  }
  setError('verify-code','');
  if(!DainoApi.useMockData){
    const btn = $('#btn-verify');
    btn.disabled = true; btn.textContent = 'Verificando...';
    try{
      await DainoApi.verifyRegistration(pendingEmail, code);
      pendingRegistration = null;
      $('#form-register').reset();
      populateRegisterGroupSelect();
      $$('#verify-code-inputs input').forEach(i=>i.value='');
      showAuthScreen('verified');
    }catch(error){
      toast('error','No se pudo verificar', apiErrorMessage(error));
    }finally{
      btn.disabled = false; btn.textContent = 'Verificar';
    }
    return;
  }
  if(pendingRegistration && !DB.users.some(u=>u.email.toLowerCase()===pendingRegistration.email.toLowerCase())){
    const { groupId, ...user } = pendingRegistration;
    DB.users.push(user);
    setStudentGroup(user.id, groupId);
  }
  pendingRegistration = null;
  $('#form-register').reset();
  populateRegisterGroupSelect();
  $$('#verify-code-inputs input').forEach(i=>i.value='');
  showAuthScreen('verified');
});
$('#resend-code').addEventListener('click', (e)=>{
  e.preventDefault();
  toast('info','Código reenviado', `Enviamos un nuevo código a ${pendingEmail || 'tu correo'}`);
});
