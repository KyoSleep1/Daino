/* ---------- CONFIGURACIÓN (admin) ---------- */
function renderSettings(){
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
              <button class="icon-action" data-action="edit-faculty" data-id="${f.id}" title="Editar">✏️</button>
              <button class="icon-action danger" data-action="delete-faculty" data-id="${f.id}" title="Eliminar">🗑️</button>
            </div>
          </div>`).join('')}
        <button class="btn btn-outline btn-sm" style="margin-top:10px;" data-action="create-faculty">+ Agregar facultad</button>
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
      <button class="btn btn-primary" data-action="save-settings">Guardar cambios</button>
    </div>
  `;
}

function createFacultyModal(){
  openModal(`
    <div class="modal-header"><h3>Agregar facultad</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-crear-facultad" novalidate>
        <div class="field"><label for="fac-nombre">Nombre de la facultad</label><input id="fac-nombre" placeholder="Facultad de…"><span class="field-error" data-error-for="fac-nombre"></span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-new-faculty">Guardar</button>
    </div>
  `);
}

function saveNewFaculty(){
  const nombre = $('#fac-nombre').value.trim();
  if(!nombre){ setError('fac-nombre','Escribe el nombre de la facultad.'); toast('error','Falta información','Escribe un nombre.'); return; }
  DB.facultades.push({ id:Date.now(), nombre });
  closeModal();
  toast('success','Facultad agregada', `${nombre} fue registrada.`);
  render();
}

function editFacultyModal(id){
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
      <button class="btn btn-primary" data-action="save-faculty-edit" data-id="${f.id}">Guardar</button>
    </div>
  `);
}

function saveFacultyEdit(id){
  const nombre = $('#fac-edit-nombre').value.trim();
  if(!nombre){ setError('fac-edit-nombre','El nombre es obligatorio.'); toast('error','Falta información','Escribe un nombre.'); return; }
  const f = DB.facultades.find(x=>x.id===id);
  f.nombre = nombre;
  closeModal();
  toast('success','Facultad actualizada','Los cambios se guardaron correctamente.');
  render();
}

function deleteFaculty(id){
  const f = DB.facultades.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar facultad?',
    body:`Se eliminará <strong>${f.nombre}</strong> permanentemente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm:()=>{ DB.facultades = DB.facultades.filter(x=>x.id!==id); toast('success','Facultad eliminada','El registro se eliminó correctamente.'); render(); }
  });
}
