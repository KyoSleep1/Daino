/* ---------- PROFESORES ---------- */
let profFilters = { materia:'', carrera:'', mine:false };
function renderTeachers(){
  const materiaNames = [...new Set(DB.grupos.map(g=>DB.materias.find(m=>m.id===g.materiaId)?.nombre).filter(Boolean))];
  const myTeacherIds = SESSION.role === 'alumno' ? enrolledTeacherIds(SESSION.user.id) : new Set();

  const filtered = DB.profesores.filter(p=>{
    const misGrupos = DB.grupos.filter(g=>g.profesorId===p.id);
    const misMaterias = misGrupos.map(g=>DB.materias.find(m=>m.id===g.materiaId)?.nombre).filter(Boolean);
    const matchM = !profFilters.materia || misMaterias.includes(profFilters.materia);
    const matchC = !profFilters.carrera || p.carreras.includes(profFilters.carrera);
    const matchMine = SESSION.role !== 'alumno' || !profFilters.mine || myTeacherIds.has(p.id);
    return matchM && matchC && matchMine;
  });

  return `
    <div class="view-header">
      <div><h1>Profesores</h1><p>Consulta y contacta al personal docente de tu universidad.</p></div>
      ${SESSION.role==='admin' ? `<button class="btn btn-primary" data-action="open-manage-teachers">🛠 Gestionar profesores</button>` : ''}
    </div>

    <div class="filter-bar centered">
      ${dselHTML('prof-filter-materia', [{value:'',label:'Todas las materias'}, ...materiaNames.map(m=>({value:m,label:m}))], profFilters.materia, 'Materia')}
      ${dselHTML('prof-filter-carrera', [{value:'',label:'Todas las carreras'}, ...CARRERAS.map(c=>({value:c,label:c}))], profFilters.carrera, 'Carrera')}
      ${SESSION.role==='alumno' ? `<button class="btn btn-outline btn-sm ${profFilters.mine?'active-filter':''}" data-action="toggle-my-teachers">Mis profesores</button>` : ''}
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
            <button class="btn btn-outline btn-sm" data-action="view-teacher" data-id="${p.id}">Ver perfil</button>
          </div>
        </div>`;
      }).join('')}
    </div>` : emptyState('🔍','Sin resultados','Prueba con otra materia o carrera.')}
  `;
}

function viewTeacherProfile(id){
  const p = DB.profesores.find(x=>x.id===id);
  const misGrupos = subjectsByTeacher(id);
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
      ${puedeEditar ? `<button class="btn btn-outline" data-action="edit-teacher-profile" data-id="${p.id}">Editar</button>` : ''}
      <button class="btn btn-dark" data-close>Cerrar</button>
    </div>
  `);
}

function editTeacherProfile(id){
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
      <button class="btn btn-primary" data-action="save-teacher" data-id="${p.id}">Guardar cambios</button>
    </div>
  `);
  wireNombreAutoClean('ep-nombre');
}

function saveTeacher(id){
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

function manageTeachers(){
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
                  <button class="icon-action" data-action="edit-teacher-profile" data-id="${p.id}" title="Editar">✏️</button>
                  <button class="icon-action danger" data-action="delete-teacher" data-id="${p.id}" title="Eliminar">🗑️</button>
                </td>
              </tr>`).join('')}
          </tbody>
        </table>
      </div>
    </div>
    <div class="modal-footer">
      <button class="btn btn-primary" data-action="create-teacher">+ Agregar profesor</button>
    </div>
  `);
}

function showCreateTeacherForm(){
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
      <button class="btn btn-primary" data-action="save-new-teacher">Guardar</button>
    </div>
  `);
  wireNombreAutoClean('cp-nombre');
}

function saveNewTeacher(){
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

function deleteTeacher(id){
  const p = DB.profesores.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar profesor?',
    body:`Esta acción eliminará a <strong>${p.nombre}</strong> del sistema de forma permanente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm: ()=>{
      DB.profesores = DB.profesores.filter(x=>x.id!==id);
      toast('success','Profesor eliminado','El registro se eliminó correctamente.');
      manageTeachers();
    }
  });
}
