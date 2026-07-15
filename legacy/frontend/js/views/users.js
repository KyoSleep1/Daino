/* ---------- USUARIOS (admin) ---------- */
function renderUsers(){
  const users = (DB.users || []).filter(u=>Number(u.id)!==Number(SESSION.user.id));
  const page = clampPage(LIST_PAGE_STATE.users, users.length);
  LIST_PAGE_STATE.users = page;
  const visibleUsers = pageSlice(users, page);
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
            ${visibleUsers.map(u=>`
              <tr>
                <td>${u.name}</td>
                <td>${u.email}</td>
                <td><span class="badge badge-blue">${roleLabelOf(u.role)}</span></td>
                <td>${u.role==='student' ? (assignedStudentGroup(u.id)?.group || 'Sin grupo') : '—'}</td>
                <td><span class="badge ${u.active?'badge-green':'badge-red'}">${u.active?'Activo':'Inactivo'}</span></td>
                <td class="row-actions">
                  <button class="icon-action" data-action="edit-user" data-id="${u.id}" title="Editar">${icon('pencil')}</button>
                  <button class="icon-action danger" data-action="delete-user" data-id="${u.id}" title="Eliminar">${icon('trash-2')}</button>
                </td>
              </tr>`).join('')}
          </tbody>
        </table>
      </div>
      ${paginationHTML('users', page, users.length)}
    </div>
  `;
}

function facultyOptions(){
  return (DB.faculties || []).filter(f=>f.active !== false).map(f=>({ value:f.id, label:`${f.acronym} - ${f.name}` }));
}

function groupOptionsForFaculty(facultyId){
  return (DB.studentGroups || []).filter(g=>!facultyId || Number(g.facultyId) === Number(facultyId))
    .map(g=>({ value:g.id, label:`${DB.faculties.find(f=>Number(f.id)===Number(g.facultyId))?.acronym || ''} Grupo ${g.group}` }));
}

function createUserModal(){
  openModal(`
    <div class="modal-header"><h3>Crear usuario</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-crear-usuario" novalidate>
        <div class="field"><label for="cu-nombre">Nombre completo</label><input id="cu-nombre" placeholder="Nombre Apellido"><span class="field-error" data-error-for="cu-nombre"></span></div>
        <div class="field"><label for="cu-correo">Correo institucional</label><input id="cu-correo" placeholder="nombre@upsin.edu.mx"><span class="field-error" data-error-for="cu-correo"></span></div>
        <div class="field"><label for="cu-password">Contraseña</label><div class="pass-wrap"><input id="cu-password" type="password" placeholder="Mínimo 8 caracteres"><button type="button" class="pass-toggle" data-toggle="cu-password" aria-label="Mostrar contraseña"></button></div><span class="field-error" data-error-for="cu-password"></span></div>
        <div class="field"><label>Rol</label>${dselHTML('cu-rol', [{value:'student',label:'Alumno'},{value:'teacher',label:'Profesor'},{value:'admin',label:'Administrador'}], 'student')}</div>
        <div class="field" id="cu-faculty-field"><label>Carrera del alumno</label>${dselHTML('cu-faculty', facultyOptions(), facultyOptions()[0]?.value || '', 'Carrera')}<span class="field-error" data-error-for="cu-faculty"></span></div>
        <div class="field" id="cu-grupo-field"><label>Grupo del alumno</label>${dselHTML('cu-grupo', groupOptionsForFaculty(facultyOptions()[0]?.value), groupOptionsForFaculty(facultyOptions()[0]?.value)[0]?.value || '', 'Grupo')}<span class="field-error" data-error-for="cu-grupo"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-user">Crear usuario</button>
    </div>
  `);
  wireNameAutoClean('cu-nombre');
  if(typeof resetPasswordToggles === 'function') resetPasswordToggles();
  registerDsel('cu-faculty', facultyId=>{
    const field = $('#cu-grupo-field');
    field.innerHTML = `<label>Grupo del alumno</label>${dselHTML('cu-grupo', groupOptionsForFaculty(facultyId), groupOptionsForFaculty(facultyId)[0]?.value || '', 'Grupo')}<span class="field-error" data-error-for="cu-grupo"></span>`;
  });
  registerDsel('cu-rol', role=>{ $('#cu-faculty-field').hidden = role !== 'student'; $('#cu-grupo-field').hidden = role !== 'student'; });
}

async function saveUser(){
  const nameCheck = validateName($('#cu-nombre').value);
  const email = $('#cu-correo').value.trim();
  const password = $('#cu-password').value;
  const emailCheck = validateEmailUpsin(email);
  const strongPassword = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/.test(password);
  let ok = true;
  if(!nameCheck.valid){ setError('cu-nombre', nameCheck.message); ok=false; } else setError('cu-nombre','');
  if(!emailCheck.valid){ setError('cu-correo', emailCheck.message); ok=false; } else setError('cu-correo','');
  if(!password){ setError('cu-password','Escribe una contraseña.'); ok=false; }
  else if(!strongPassword){ setError('cu-password','Usa mínimo 8 caracteres, mayúsculas, minúsculas y un número.'); ok=false; }
  else setError('cu-password','');
  const role = $('#cu-rol').dataset.value;
  const facultyId = Number($('#cu-faculty')?.dataset.value || 0);
  const groupId = Number($('#cu-grupo')?.dataset.value || 0);
  if(role === 'student' && !/^\d+@upsin\.edu\.mx$/i.test(email)){ setError('cu-correo','El correo de un alumno debe usar una matrícula numérica.'); ok=false; }
  if(role === 'student' && !facultyId){ setError('cu-faculty','Selecciona una carrera.'); ok=false; } else setError('cu-faculty','');
  if(role === 'student' && !(studentGroupById(groupId) || courseGroupById(groupId))){ setError('cu-grupo','Selecciona un grupo válido.'); ok=false; } else setError('cu-grupo','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  try{
    await DainoApi.createUser({ name:nameCheck.normalized, email, password, role, facultyId:role === 'student' ? facultyId : null, groupId:role === 'student' ? groupId : null, academy:role === 'teacher' ? 'General' : null });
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
  const assignedFaculty = assignedGroup?.facultyId || DB.enrollments.find(e=>Number(e.studentId)===Number(u.id))?.facultyId || facultyOptions()[0]?.value;
  const roleOptions = [{value:'student',label:'Alumno'},{value:'teacher',label:'Profesor'},{value:'admin',label:'Administrador'}];
  openModal(`
    <div class="modal-header"><h3>Editar usuario</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-editar-usuario" novalidate>
        <div class="field"><label for="eu-nombre">Nombre</label><input id="eu-nombre" value="${u.name}"><span class="field-error" data-error-for="eu-nombre"></span></div>
        <div class="field"><label for="eu-correo">Correo</label><input id="eu-correo" value="${u.email}"><span class="field-error" data-error-for="eu-correo"></span></div>
        <div class="field"><label for="eu-password">Nueva contraseña</label><div class="pass-wrap"><input id="eu-password" type="password" placeholder="Dejar vacío para conservarla"><button type="button" class="pass-toggle" data-toggle="eu-password" aria-label="Mostrar contraseña"></button></div><span class="field-error" data-error-for="eu-password"></span></div>
        <div class="field"><label>Rol</label>${u.id === SESSION.user.id
          ? `<input value="${roleLabelOf(u.role)}" disabled><span class="field-hint">No puedes cambiar tu propio rol.</span>`
          : dselHTML('eu-rol', roleOptions, u.role)}</div>
        <div class="field" id="eu-faculty-field" ${u.role === 'student' ? '' : 'hidden'}><label>Carrera del alumno</label>${dselHTML('eu-faculty', facultyOptions(), assignedFaculty, 'Carrera')}<span class="field-error" data-error-for="eu-faculty"></span></div>
        <div class="field" id="eu-grupo-field" ${u.role === 'student' ? '' : 'hidden'}><label>Grupo del alumno</label>${dselHTML('eu-grupo', groupOptionsForFaculty(assignedFaculty), assignedGroup?.id || groupOptionsForFaculty(assignedFaculty)[0]?.value || '', 'Grupo')}<span class="field-error" data-error-for="eu-grupo"></span></div>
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
  if(typeof resetPasswordToggles === 'function') resetPasswordToggles();
  registerDsel('eu-faculty', facultyId=>{ const field=$('#eu-grupo-field'); field.innerHTML=`<label>Grupo del alumno</label>${dselHTML('eu-grupo', groupOptionsForFaculty(facultyId), groupOptionsForFaculty(facultyId)[0]?.value || '', 'Grupo')}<span class="field-error" data-error-for="eu-grupo"></span>`; });
  if(u.id !== SESSION.user.id) registerDsel('eu-rol', role=>{ $('#eu-faculty-field').hidden = role !== 'student'; $('#eu-grupo-field').hidden = role !== 'student'; });
}

async function saveUserEdit(id){
  const nameCheck = validateName($('#eu-nombre').value);
  const email = $('#eu-correo').value.trim();
  const password = $('#eu-password').value;
  const emailCheck = validateEmailUpsin(email);
  let ok = true;
  if(!nameCheck.valid){ setError('eu-nombre', nameCheck.message); ok=false; } else setError('eu-nombre','');
  if(!emailCheck.valid){ setError('eu-correo', emailCheck.message); ok=false; } else setError('eu-correo','');
  if(password && !/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/.test(password)){ setError('eu-password','Usa mínimo 8 caracteres, mayúsculas, minúsculas y un número.'); ok=false; }
  else setError('eu-password','');
  const u = DB.users.find(x=>x.id===id);
  const role = $('#eu-rol')?.dataset.value || u.role;
  const facultyId = Number($('#eu-faculty')?.dataset.value || 0);
  const groupId = Number($('#eu-grupo')?.dataset.value || 0);
  if(role === 'student' && !/^\d+@upsin\.edu\.mx$/i.test(email)){ setError('eu-correo','El correo de un alumno debe usar una matrícula numérica.'); ok=false; }
  if(role === 'student' && !facultyId){ setError('eu-faculty','Selecciona una carrera.'); ok=false; } else setError('eu-faculty','');
  if(role === 'student' && !(studentGroupById(groupId) || courseGroupById(groupId))){ setError('eu-grupo','Selecciona un grupo válido.'); ok=false; } else setError('eu-grupo','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  try{
    const payload = {
      name: nameCheck.normalized,
      email,
      role,
      active: $('#eu-activo').checked,
      facultyId: role === 'student' ? facultyId : null,
      groupId: role === 'student' ? groupId : null,
    };
    if(password) payload.password = password;
    await DainoApi.updateUser(id, payload);
    closeModal();
    toast('success','Usuario actualizado','Los cambios se guardaron correctamente.');
    render();
  }catch(error){
    toast('error','No se pudo guardar', apiErrorMessage(error));
  }
}
