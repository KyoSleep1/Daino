/* ---------- PERFIL ---------- */
function renderProfile(){
  const u = SESSION.user;
  const assignedGroup = SESSION.role === 'student' ? assignedStudentGroup(u.id) : null;
  return `
    <div class="view-header"><div><h1>Mi cuenta</h1><p>Consulta y actualiza tu información personal.</p></div></div>
    <div class="grid grid-2" style="align-items:start;">
      <div class="card">
        <div style="text-align:center;margin-bottom:16px;">
          <div class="avatar-lg" style="margin:0 auto 10px;width:76px;height:76px;font-size:26px;">${initials(u.name)}</div>
          <strong style="font-size:16px;">${u.name}</strong><br><span style="color:var(--gris-texto);font-size:13px;">${roleLabelOf(SESSION.role)}</span>
        </div>
        <div class="field"><label>Correo institucional</label><input value="${u.email}" disabled></div>
        ${u.studentNumber ? `<div class="field"><label>Matrícula</label><input value="${u.studentNumber}" disabled></div>` : ''}
        ${assignedGroup ? `<div class="field"><label>Grupo</label><input value="Grupo ${assignedGroup.group}" disabled></div>` : ''}
        ${u.career ? `<div class="field"><label>Carrera</label><input value="${u.career}" disabled></div>` : ''}
        ${u.academy ? `<div class="field"><label>Academia</label><input value="${u.academy}" disabled></div>` : ''}
        <button class="btn btn-outline btn-block" data-action="edit-my-profile">Editar información</button>
      </div>
      <div class="card">
        <h3 class="section-title">Seguridad</h3>
        <p style="font-size:13px;color:var(--gris-texto);margin-bottom:14px;">Actualiza tu contraseña periódicamente para mantener tu cuenta segura.</p>
        <button class="btn btn-dark btn-block" data-action="change-password">Cambiar contraseña</button>
      </div>

      <div class="card">
        <h3 class="section-title">Preferencias de la aplicación</h3>
        <div class="list-row">
          <span style="font-size:18px;">🌙</span>
          <div class="list-row-main"><strong>Modo oscuro</strong><span>Cambia la apariencia de Daino para reducir el brillo.</span></div>
          <label class="toggle"><input type="checkbox" id="dark-mode-toggle" ${getStoredTheme()==='dark'?'checked':''}><span class="toggle-slider"></span></label>
        </div>
      </div>
    </div>
  `;
}

function editMyProfileModal(){
  const u = SESSION.user;
  openModal(`
    <div class="modal-header"><h3>Editar mi información</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-mi-perfil" novalidate>
        <div class="field"><label for="mp-nombre">Nombre</label><input id="mp-nombre" value="${u.name}"><span class="field-error" data-error-for="mp-nombre"></span></div>
        <div class="field"><label for="mp-correo">Correo</label><input id="mp-correo" value="${u.email}" ${SESSION.role === 'student' ? 'disabled' : ''}><span class="field-hint">${SESSION.role === 'student' ? 'El correo institucional de los alumnos no se puede modificar.' : ''}</span><span class="field-error" data-error-for="mp-correo"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-my-profile">Guardar</button>
    </div>
  `);
  wireNameAutoClean('mp-nombre');
}

async function saveMyProfile(){
  const nameCheck = validateName($('#mp-nombre').value);
  const email = SESSION.role === 'student' ? SESSION.user.email : $('#mp-correo').value.trim();
  const emailCheck = validateEmailUpsin(email);
  let ok = true;
  if(!nameCheck.valid){ setError('mp-nombre', nameCheck.message); ok=false; } else setError('mp-nombre','');
  if(!emailCheck.valid){ setError('mp-correo', emailCheck.message); ok=false; } else setError('mp-correo','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  try{
    const updated = await DainoApi.updateProfile(SESSION.user.id, { name:nameCheck.normalized, email });
    SESSION.user = { ...SESSION.user, ...updated };
  }catch(error){
    toast('error','No se pudo guardar', apiErrorMessage(error));
    return;
  }
  SESSION.user.name = nameCheck.normalized; SESSION.user.email = email;
  $('#sidebar-user-name').textContent = nameCheck.normalized;
  $('#sidebar-avatar').textContent = initials(nameCheck.normalized);
  $('#topbar-avatar').textContent = initials(nameCheck.normalized);
  closeModal();
  toast('success','Perfil actualizado','Tu información se guardó correctamente.');
  render();
}

function changePasswordModal(){
  openModal(`
    <div class="modal-header"><h3>Cambiar contraseña</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-cambiar-pass" novalidate>
        <div class="field"><label for="pw-actual">Contraseña actual</label>
          <div class="pass-wrap"><input id="pw-actual" type="password"><button type="button" class="pass-toggle" data-toggle="pw-actual" aria-label="Mostrar contraseña">👁</button></div>
          <span class="field-error" data-error-for="pw-actual"></span>
        </div>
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
      <button class="btn btn-primary" data-action="save-new-password">Guardar</button>
    </div>
  `);
  resetPasswordToggles($('#modal-root'));
}

async function saveNewPassword(){
  const current = $('#pw-actual').value;
  const nextPassword = $('#pw-nueva').value;
  const conf = $('#pw-confirmar').value;
  let ok = true;
  if(!current){ setError('pw-actual','Escribe tu contraseña actual.'); ok=false; }
  else if(DainoApi.useMockData && current !== SESSION.user.password){ setError('pw-actual','La contraseña actual no es correcta.'); ok=false; }
  else setError('pw-actual','');
  if(!nextPassword || nextPassword.length<8){ setError('pw-nueva','Debe tener al menos 8 caracteres.'); ok=false; } else setError('pw-nueva','');
  if(nextPassword !== conf){ setError('pw-confirmar','Las contraseñas no coinciden.'); ok=false; } else setError('pw-confirmar','');
  if(!ok){ toast('error','No se pudo actualizar','Revisa los campos marcados.'); return; }

  try{
    await DainoApi.changePassword(SESSION.user.id, {
      currentPassword: current,
      password: nextPassword,
      confirmPassword: conf,
    });
  }catch(error){
    toast('error','No se pudo actualizar', apiErrorMessage(error));
    return;
  }
  if(DainoApi.useMockData) SESSION.user.password = nextPassword;
  closeModal();
  toast('success','Contraseña actualizada','Tu contraseña se cambió correctamente.');
}
