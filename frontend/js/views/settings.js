/* ---------- CONFIGURACION Y FACULTIES (admin) ---------- */
function renderSettings(){
  return `
    <div class="view-header"><div><h1>Configuración general</h1><p>Ajustes globales de la plataforma Daino.</p></div></div>
    <div class="card" style="max-width:720px;">
      <h3 class="section-title">Acceso de alumnos</h3>
      <div class="list-row"><div class="list-row-main"><strong>Registro abierto</strong><span>Permitir autoregistro de alumnos.</span></div>
        <label class="toggle"><input id="setting-registration-enabled" type="checkbox" ${DB.registrationEnabled !== false ? 'checked' : ''}><span class="toggle-slider"></span></label></div>
    </div>
    <div style="margin-top:20px;text-align:right;"><button class="btn btn-primary" data-action="save-settings">Guardar cambios</button></div>`;
}

async function saveSettings(){
  try{
    await DainoApi.updateSettings({registrationEnabled:$('#setting-registration-enabled').checked});
    toast('success','Configuración guardada','La disponibilidad del autoregistro ya está actualizada.');
  }catch(error){ toast('error','No se pudo guardar',apiErrorMessage(error)); }
}

function renderFaculties(){
  return `<div class="view-header"><div><h1>Facultades</h1><p>Administra las carreras y sus grupos presembrados.</p></div><button class="btn btn-primary" data-action="create-faculty">${icon('plus')} Agregar facultad</button></div>
    <div class="card"><div class="table-wrap"><table><thead><tr><th>Siglas</th><th>Nombre</th><th>Grupos</th><th>Estado</th><th>Acciones</th></tr></thead><tbody>
    ${DB.faculties.map(f=>`<tr><td><strong>${f.acronym}</strong></td><td>${f.name}</td><td>${DB.studentGroups.filter(g=>Number(g.facultyId)===Number(f.id)).length}</td><td>${f.active===false?'Inactiva':'Activa'}</td><td class="row-actions"><button class="icon-action" data-action="edit-faculty" data-id="${f.id}" title="Editar">${icon('pencil')}</button><button class="icon-action danger" data-action="delete-faculty" data-id="${f.id}" title="Eliminar">${icon('trash-2')}</button></td></tr>`).join('')}
    </tbody></table></div></div>`;
}

function createFacultyModal(){
  openModal(`<div class="modal-header"><h3>Agregar facultad</h3><button class="modal-close" data-close>${icon('x')}</button></div><div class="modal-body"><form novalidate>
    <div class="field"><label for="fac-siglas">Siglas</label><input id="fac-siglas" maxlength="15" placeholder="TIID"><span class="field-error" data-error-for="fac-siglas"></span></div>
    <div class="field"><label for="fac-nombre">Nombre</label><input id="fac-nombre" placeholder="Ingeniería en..."><span class="field-error" data-error-for="fac-nombre"></span></div>
  </form></div><div class="modal-footer"><button class="btn btn-ghost" data-close>Cancelar</button><button class="btn btn-primary" data-action="save-new-faculty">Guardar</button></div>`);
}
async function saveNewFaculty(){
  const name=$('#fac-nombre').value.trim(),acronym=$('#fac-siglas').value.trim().toUpperCase();
  if(!name||!acronym){setError('fac-nombre',name?'':'Escribe el nombre.');setError('fac-siglas',acronym?'':'Escribe las siglas.');return;}
  try{await DainoApi.createFaculty({name,acronym});closeModal();toast('success','Facultad agregada','También se crearon sus 45 grupos.');render();}catch(error){toast('error','No se pudo guardar',apiErrorMessage(error));}
}
function editFacultyModal(id){
  const f=DB.faculties.find(item=>item.id===id);
  openModal(`<div class="modal-header"><h3>Editar facultad</h3><button class="modal-close" data-close>${icon('x')}</button></div><div class="modal-body"><div class="field"><label for="fac-edit-siglas">Siglas</label><input id="fac-edit-siglas" value="${f.acronym}"></div><div class="field"><label for="fac-edit-nombre">Nombre</label><input id="fac-edit-nombre" value="${f.name}"></div></div><div class="modal-footer"><button class="btn btn-ghost" data-close>Cancelar</button><button class="btn btn-primary" data-action="save-faculty-edit" data-id="${id}">Guardar</button></div>`);
}
async function saveFacultyEdit(id){
  try{await DainoApi.updateFaculty(id,{name:$('#fac-edit-nombre').value.trim(),acronym:$('#fac-edit-siglas').value.trim().toUpperCase()});closeModal();toast('success','Facultad actualizada','Los cambios se guardaron.');render();}catch(error){toast('error','No se pudo guardar',apiErrorMessage(error));}
}
function deleteFaculty(id){
  const f=DB.faculties.find(item=>item.id===id);
  confirmModal({title:'¿Eliminar facultad?',body:`Se eliminará <strong>${f.name}</strong>.`,confirmText:'Eliminar',confirmClass:'btn-danger',onConfirm:async()=>{try{await DainoApi.deleteFaculty(id);toast('success','Facultad eliminada','El registro fue eliminado.');render();}catch(error){toast('error','No se pudo eliminar',apiErrorMessage(error));}}});
}
