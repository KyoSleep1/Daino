/* ---------- USUARIOS (admin) ---------- */
function renderUsers(){
  return `
    <div class="view-header">
      <div><h1>Gestión de usuarios</h1><p>Administra a los usuarios del sistema Daino.</p></div>
      <button class="btn btn-primary" data-action="create-user">+ Crear usuario</button>
    </div>
    <div class="card">
      <div class="table-wrap">
        <table>
          <thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Grupo</th><th>Estado</th><th>Acciones</th></tr></thead>
          <tbody>
            ${DB.users.map(u=>`
              <tr>
                <td>${u.name}</td>
                <td>${u.email}</td>
                <td><span class="badge badge-blue">${roleLabelOf(u.role)}</span></td>
                <td>${u.role==='student' ? (assignedStudentGroup(u.id)?.group || 'Sin grupo') : '—'}</td>
                <td><span class="badge ${u.active?'badge-green':'badge-red'}">${u.active?'Activo':'Inactivo'}</span></td>
                <td class="row-actions">
                  <button class="icon-action" data-action="edit-user" data-id="${u.id}" title="Editar">✏️</button>
                  <button class="icon-action danger" data-action="delete-user" data-id="${u.id}" title="Eliminar">🗑️</button>
                </td>
              </tr>`).join('')}
          </tbody>
        </table>
      </div>
    </div>
  `;
}

function createUserModal(){
  openModal(`
    <div class="modal-header"><h3>Crear usuario</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-crear-usuario" novalidate>
        <div class="field"><label for="cu-nombre">Nombre completo</label><input id="cu-nombre" placeholder="Nombre Apellido"><span class="field-error" data-error-for="cu-nombre"></span></div>
        <div class="field"><label for="cu-correo">Correo institucional</label><input id="cu-correo" placeholder="nombre@upsin.edu.mx"><span class="field-error" data-error-for="cu-correo"></span></div>
        <div class="field"><label>Rol</label>${dselHTML('cu-rol', [{value:'student',label:'Alumno'},{value:'teacher',label:'Profesor'},{value:'admin',label:'Administrador'}], 'student')}</div>
        <div class="field"><label>Grupo del alumno</label>${dselHTML('cu-grupo', academicGroupOptions(), academicGroupOptions()[0]?.value || '', 'Grupo')}<span class="field-error" data-error-for="cu-grupo"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-user">Crear usuario</button>
    </div>
  `);
  wireNameAutoClean('cu-nombre');
}

async function saveUser(){
  const nameCheck = validateName($('#cu-nombre').value);
  const email = $('#cu-correo').value.trim();
  const emailCheck = validateEmailUpsin(email);
  let ok = true;
  if(!nameCheck.valid){ setError('cu-nombre', nameCheck.message); ok=false; } else setError('cu-nombre','');
  if(!emailCheck.valid){ setError('cu-correo', emailCheck.message); ok=false; } else setError('cu-correo','');
  const role = $('#cu-rol').dataset.value;
  const groupId = Number($('#cu-grupo')?.dataset.value || 0);
  if(role === 'student' && !DB.groups.some(g=>g.id===groupId)){ setError('cu-grupo','Selecciona un grupo válido.'); ok=false; } else setError('cu-grupo','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  try{
    const created = await DainoApi.createUser({ name:nameCheck.normalized, email, role });
    if(role === 'student') await DainoApi.updateStudentGroup(created.id, groupId);
    closeModal();
    toast('success','Usuario creado', `${nameCheck.normalized} fue registrado correctamente.`);
    render();
  }catch(error){
    toast('error','No se pudo guardar', apiErrorMessage(error));
  }
}

function deleteUser(id){
  const u = DB.users.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar usuario?',
    body:`Se eliminará a <strong>${u.name}</strong> del sistema de forma permanente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm: async ()=>{
      try{
        await DainoApi.deleteUser(id);
        toast('success','Usuario eliminado','El registro se eliminó correctamente.');
        render();
      }catch(error){
        toast('error','No se pudo eliminar', apiErrorMessage(error));
      }
    }
  });
}

function editUserModal(id){
  const u = DB.users.find(x=>x.id===id);
  const assignedGroup = u.role === 'student' ? assignedStudentGroup(u.id) : null;
  const roleOptions = [{value:'student',label:'Alumno'},{value:'teacher',label:'Profesor'},{value:'admin',label:'Administrador'}];
  openModal(`
    <div class="modal-header"><h3>Editar usuario</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-editar-usuario" novalidate>
        <div class="field"><label for="eu-nombre">Nombre</label><input id="eu-nombre" value="${u.name}"><span class="field-error" data-error-for="eu-nombre"></span></div>
        <div class="field"><label for="eu-correo">Correo</label><input id="eu-correo" value="${u.email}"><span class="field-error" data-error-for="eu-correo"></span></div>
        <div class="field"><label>Rol</label>${u.id === SESSION.user.id
          ? `<input value="${roleLabelOf(u.role)}" disabled><span class="field-hint">No puedes cambiar tu propio rol.</span>`
          : dselHTML('eu-rol', roleOptions, u.role)}</div>
        <div class="field" id="eu-grupo-field" ${u.role === 'student' ? '' : 'hidden'}><label>Grupo del alumno</label>${dselHTML('eu-grupo', academicGroupOptions(), assignedGroup?.id || academicGroupOptions()[0]?.value || '', 'Grupo')}<span class="field-error" data-error-for="eu-grupo"></span></div>
        <div class="field">
          <label>Cuenta activa</label>
          <label class="toggle"><input type="checkbox" id="eu-activo" ${u.active?'checked':''}><span class="toggle-slider"></span></label>
        </div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-user-edit" data-id="${u.id}">Guardar</button>
    </div>
  `);
  wireNameAutoClean('eu-nombre');
  if(u.id !== SESSION.user.id) registerDsel('eu-rol', role=>{ $('#eu-grupo-field').hidden = role !== 'student'; });
}

async function saveUserEdit(id){
  const nameCheck = validateName($('#eu-nombre').value);
  const email = $('#eu-correo').value.trim();
  const emailCheck = validateEmailUpsin(email);
  let ok = true;
  if(!nameCheck.valid){ setError('eu-nombre', nameCheck.message); ok=false; } else setError('eu-nombre','');
  if(!emailCheck.valid){ setError('eu-correo', emailCheck.message); ok=false; } else setError('eu-correo','');
  const u = DB.users.find(x=>x.id===id);
  const role = $('#eu-rol')?.dataset.value || u.role;
  const groupId = Number($('#eu-grupo')?.dataset.value || 0);
  if(role === 'student' && !DB.groups.some(g=>g.id===groupId)){ setError('eu-grupo','Selecciona un grupo válido.'); ok=false; } else setError('eu-grupo','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  try{
    await DainoApi.updateUser(id, {
      name: nameCheck.normalized,
      email,
      role,
      active: $('#eu-activo').checked,
    });
    if(role === 'student') await DainoApi.updateStudentGroup(u.id, groupId);
    closeModal();
    toast('success','Usuario actualizado','Los cambios se guardaron correctamente.');
    render();
  }catch(error){
    toast('error','No se pudo guardar', apiErrorMessage(error));
  }
}
