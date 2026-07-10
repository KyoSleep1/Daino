/* ---------- PROFESORES ---------- */
let teacherFilters = { subject:'', career:'', mine:false };
function renderTeachers(){
  const subjectNames = [...new Set((DB.groups || []).map(g=>(DB.subjects || []).find(m=>Number(m.id)===Number(g.subjectId))?.name).filter(Boolean))];
  const myTeacherIds = SESSION.role === 'student' ? enrolledTeacherIds(SESSION.user.id) : new Set();

  const filtered = (DB.teachers || []).filter(p=>{
    const myGroups = (DB.groups || []).filter(g=>Number(g.teacherId)===Number(p.id));
    const mySubjects = myGroups.map(g=>(DB.subjects || []).find(m=>Number(m.id)===Number(g.subjectId))?.name).filter(Boolean);
    const matchM = !teacherFilters.subject || mySubjects.includes(teacherFilters.subject);
    const matchC = !teacherFilters.career || (p.careers || []).includes(teacherFilters.career);
    const matchMine = SESSION.role !== 'student' || !teacherFilters.mine || myTeacherIds.has(p.id);
    return matchM && matchC && matchMine;
  });
  const page = clampPage(LIST_PAGE_STATE.teachers, filtered.length);
  LIST_PAGE_STATE.teachers = page;
  const visibleTeachers = pageSlice(filtered, page);

  return `
    <div class="view-header">
      <div><h1>Profesores</h1><p>Consulta y contacta al personal docente de tu universidad.</p></div>
      ${SESSION.role==='admin' ? `<button class="btn btn-primary" data-action="open-manage-teachers">🛠 Gestionar profesores</button>` : ''}
    </div>

    <div class="filter-bar centered">
      ${dselHTML('prof-filter-materia', [{value:'',label:'Todas las materias'}, ...subjectNames.map(m=>({value:m,label:m}))], teacherFilters.subject, 'Materia')}
      ${dselHTML('prof-filter-carrera', [{value:'',label:'Todas las carreras'}, ...CAREERS.map(c=>({value:c,label:c}))], teacherFilters.career, 'Carrera')}
      ${SESSION.role==='student' ? `<button class="btn btn-outline btn-sm ${teacherFilters.mine?'active-filter':''}" data-action="toggle-my-teachers">Mis profesores</button>` : ''}
    </div>

    ${filtered.length ? `
    <div class="grid grid-3">
      ${visibleTeachers.map(p=>{
        const myGroups = (DB.groups || []).filter(g=>Number(g.teacherId)===Number(p.id));
        const mySubjects = [...new Set(myGroups.map(g=>(DB.subjects || []).find(m=>Number(m.id)===Number(g.subjectId))?.name).filter(Boolean))];
        return `
        <div class="entity-card">
          <div class="entity-top">
            <div class="avatar-lg">${initials(p.name)}</div>
            <div><strong>${p.name}</strong><span>${p.academy || 'Sin academia'}</span></div>
          </div>
          <div class="entity-tags">${mySubjects.length ? mySubjects.map(m=>`<span class="badge badge-blue">${m}</span>`).join('') : '<span class="badge badge-amber">Sin materias asignadas</span>'}</div>
          <div class="entity-actions">
            <button class="btn btn-outline btn-sm" data-action="view-teacher" data-id="${p.id}">Ver perfil</button>
          </div>
        </div>`;
      }).join('')}
    </div>
    ${paginationHTML('teachers', page, filtered.length)}
    ` : emptyState('🔍','Sin resultados','Prueba con otra materia o carrera.')}
  `;
}

function viewTeacherProfile(id){
  const p = DB.teachers.find(x=>x.id===id);
  const myGroups = subjectsByTeacher(id);
  const canEdit = SESSION.role==='admin' || (SESSION.role==='teacher' && SESSION.user.id===p.id);
  openModal(`
    <div class="modal-header"><h3>Perfil del profesor</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <div style="text-align:center;margin-bottom:16px;">
        <div class="avatar-lg" style="margin:0 auto 10px;width:72px;height:72px;font-size:24px;">${initials(p.name)}</div>
        <strong style="font-size:16px;color:var(--text-heading);">${p.name}</strong><br>
        <span style="color:var(--gris-texto);font-size:13px;">${p.academy}</span>
      </div>
      <div class="field"><label>Correo institucional</label><input type="text" value="${p.email}" disabled></div>
      <div class="field"><label>Teléfono</label><input type="text" value="${p.phone}" disabled></div>
      <div class="field"><label>Carreras que atiende</label><input type="text" value="${p.careers.join(', ')}" disabled></div>
      <div class="field"><label>Biografía</label><textarea rows="3" disabled>${p.bio}</textarea></div>
      <label style="display:block;font-size:12.5px;font-weight:600;color:var(--text-heading);margin:14px 0 8px;">Materias que imparte</label>
      ${myGroups.length ? myGroups.map(g=>`
        <div class="grupo-row"><strong>${g.subject?g.subject.name:''}</strong><span>Grupo ${g.group} · ${g.students} alumnos</span></div>
      `).join('') : `<p class="field-hint">Sin grupos asignados este periodo.</p>`}
    </div>
    <div class="modal-footer">
      ${canEdit ? `<button class="btn btn-outline" data-action="edit-teacher-profile" data-id="${p.id}">Editar</button>` : ''}
      <button class="btn btn-dark" data-close>Cerrar</button>
    </div>
  `);
}

function editTeacherProfile(id){
  const p = DB.teachers.find(x=>x.id===id);
  const assignedIds=new Set(DB.groups.filter(group=>Number(group.teacherId)===Number(id)).map(group=>Number(group.id)));
  openModal(`
    <div class="modal-header"><h3>Editar perfil</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-edit-profesor" novalidate>
        <div class="field"><label for="ep-nombre">Nombre</label><input id="ep-nombre" value="${p.name}"><span class="field-error" data-error-for="ep-nombre"></span></div>
        <div class="field"><label>Correo institucional</label><input value="${p.email}" disabled></div>
        <div class="field"><label for="ep-academia">Academia</label><input id="ep-academia" value="${p.academy}"></div>
        <div class="field"><label for="ep-tel">Teléfono</label><input id="ep-tel" value="${p.phone}"></div>
        <div class="field"><label for="ep-bio">Biografía / Perfil</label><textarea id="ep-bio" rows="3">${p.bio}</textarea></div>
        <div class="field"><label>Facultades y materias impartidas</label><div class="assignment-list">
          ${DB.groups.map(group=>`<label class="check-row"><input type="checkbox" name="teacher-offering" value="${group.id}" ${assignedIds.has(Number(group.id))?'checked':''}><span><strong>${group.faculty} - ${group.subject}</strong><small>Grupo ${group.group} · ${group.period}</small></span></label>`).join('') || '<span class="field-hint">Primero crea ofertas académicas para poder asignarlas.</span>'}
        </div><span class="field-hint">Seleccionar una oferta la reasigna a este profesor.</span></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-teacher" data-id="${p.id}">Guardar cambios</button>
    </div>
  `);
  wireNameAutoClean('ep-nombre');
}

async function saveTeacher(id){
  const nameCheck = validateName($('#ep-nombre').value);
  let ok = true;
  if(!nameCheck.valid){ setError('ep-nombre', nameCheck.message); ok=false; } else setError('ep-nombre','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  const p = DB.teachers.find(x=>x.id===id);
  try{
    await DainoApi.updateTeacher(id, {
      name: nameCheck.normalized,
      academy: $('#ep-academia').value.trim(),
      phone: $('#ep-tel').value.trim(),
      bio: $('#ep-bio').value.trim(),
      offeringIds: $$('input[name="teacher-offering"]:checked').map(input=>Number(input.value)),
    });
    closeModal();
    toast('success','Perfil actualizado','Los cambios se guardaron correctamente.');
    render();
  }catch(error){
    toast('error','No se pudo guardar', apiErrorMessage(error));
  }
}

function manageTeachers(){
  openModal(`
    <div class="modal-header"><h3>Gestionar profesores</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <div class="table-wrap">
        <table>
          <thead><tr><th>Nombre</th><th>Academia</th><th>Acciones</th></tr></thead>
          <tbody>
            ${DB.teachers.map(p=>`
              <tr>
                <td>${p.name}</td>
                <td>${p.academy}</td>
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
  wireNameAutoClean('cp-nombre');
}

async function saveNewTeacher(){
  const nameCheck = validateName($('#cp-nombre').value);
  const email = $('#cp-correo').value.trim();
  const emailCheck = validateEmailUpsin(email);
  const academy = $('#cp-academia').value.trim();
  let ok = true;
  if(!nameCheck.valid){ setError('cp-nombre', nameCheck.message); ok=false; } else setError('cp-nombre','');
  if(!emailCheck.valid){ setError('cp-correo', emailCheck.message); ok=false; } else setError('cp-correo','');
  if(!academy){ setError('cp-academia','Indica la academia.'); ok=false; } else setError('cp-academia','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  try{
    await DainoApi.createTeacher({ name:nameCheck.normalized, email, academy });
    closeModal();
    toast('success','Profesor agregado', `${nameCheck.normalized} fue registrado en el sistema.`);
    render();
  }catch(error){
    toast('error','No se pudo guardar', apiErrorMessage(error));
  }
}

function deleteTeacher(id){
  const p = DB.teachers.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar profesor?',
    body:`Esta acción eliminará a <strong>${p.name}</strong> del sistema de forma permanente.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm: async ()=>{
      try{
        await DainoApi.deleteTeacher(id);
        toast('success','Profesor eliminado','El registro se eliminó correctamente.');
        manageTeachers();
      }catch(error){
        toast('error','No se pudo eliminar', apiErrorMessage(error));
      }
    }
  });
}
