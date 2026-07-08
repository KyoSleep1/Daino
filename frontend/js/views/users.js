/* ---------- USUARIOS (admin) ---------- */
function renderUsers(){
  return `
    <div class="view-header">
      <div><h1>Gestión de usuarios</h1><p>Administra a los usuarios del sistema DAINO.</p></div>
      <button class="btn btn-primary" data-action="create-user">+ Crear usuario</button>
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
        <div class="field"><label>Rol</label>${dselHTML('cu-rol', [{value:'alumno',label:'Alumno'},{value:'profesor',label:'Profesor'},{value:'admin',label:'Administrador'}], 'alumno')}</div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-user">Crear usuario</button>
    </div>
  `);
  wireNombreAutoClean('cu-nombre');
}

function saveUser(){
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

function deleteUser(id){
  const u = DB.usuarios.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar usuario?',
    body:`Se eliminará a <strong>${u.nombre}</strong> del sistema de forma permanente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm:()=>{ DB.usuarios = DB.usuarios.filter(x=>x.id!==id); toast('success','Usuario eliminado','El registro se eliminó correctamente.'); render(); }
  });
}

function editUserModal(id){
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
      <button class="btn btn-primary" data-action="save-user-edit" data-id="${u.id}">Guardar</button>
    </div>
  `);
  wireNombreAutoClean('eu-nombre');
}

function saveUserEdit(id){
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
