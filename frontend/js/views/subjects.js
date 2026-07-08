/* ---------- MATERIAS ---------- */
let subjectFilters = { career:'', mine:false };
function renderSubjects(){
  const mySubjectIds = SESSION.role === 'student' ? enrolledSubjectIds(SESSION.user.id) : new Set();
  const filtered = DB.subjects.filter(m=>{
    const matchCareer = !subjectFilters.career || m.career === subjectFilters.career;
    const matchMine = SESSION.role !== 'student' || !subjectFilters.mine || mySubjectIds.has(m.id);
    return matchCareer && matchMine;
  });

  return `
    <div class="view-header">
      <div><h1>Materias</h1><p>Explora el plan de estudios, créditos y grupos activos.</p></div>
      ${SESSION.role==='admin' ? `<button class="btn btn-primary" data-action="manage-subjects">🛠 Gestionar materias</button>` : ''}
    </div>

    <div class="filter-bar centered">
      ${dselHTML('mat-filter-carrera', [{value:'',label:'Todas las carreras'}, ...CAREERS.map(c=>({value:c,label:c}))], subjectFilters.career, 'Carrera')}
      ${SESSION.role==='student' ? `<button class="btn btn-outline btn-sm ${subjectFilters.mine?'active-filter':''}" data-action="toggle-my-subjects">Mis materias</button>` : ''}
    </div>

    ${filtered.length ? `<div class="grid grid-3">
      ${filtered.map(m=>{
        const subjectGroups = DB.groups.filter(g=>g.subjectId===m.id);
        const teacherNames = [...new Set(subjectGroups.map(g=>DB.teachers.find(p=>p.id===g.teacherId)?.name).filter(Boolean))];
        const enrollment = SESSION.role === 'student' ? studentEnrollment(SESSION.user.id, m.id) : null;
        return `
        <div class="entity-card">
          <div class="entity-top">
            <div class="avatar-lg" style="background:var(--azul-principal);">${m.code.slice(0,2)}</div>
            <div><strong>${m.name}</strong><span>${m.code} · Cuat. ${m.term}</span></div>
          </div>
          <div class="entity-tags"><span class="badge badge-blue">${m.career}</span><span class="badge badge-green">${m.credits} cr?ditos</span>${enrollment ? '<span class="badge badge-amber">Inscrito</span>' : ''}</div>
          <span style="font-size:12px;color:var(--gris-texto);">👤 ${teacherNames.length ? teacherNames.join(', ') : 'Sin asignar'}</span>
          <div class="entity-actions">
            <button class="btn btn-outline btn-sm" data-action="view-subject" data-id="${m.id}">Ver detalle</button>
          </div>
        </div>`;
      }).join('')}
    </div>` : emptyState('📚','Sin materias','No encontramos materias con esos filtros.')}
  `;
}

function subjectEnrollmentPanel(m, groups){
  if(SESSION.role !== 'student') return '';
  const enrollment = studentEnrollment(SESSION.user.id, m.id);
  const career = enrollment?.career || SESSION.user.career || m.career;
  const groupOptions = groups.map(g=>{
    const teacher = DB.teachers.find(p=>p.id===g.teacherId);
    return { value:g.id, label:`Grupo ${g.group} · ${teacher?teacher.name:'Sin asignar'}` };
  });

  if(!groups.length){
    return `
      <div class="enrollment-panel">
        <h4>Inscripción</h4>
        <p class="field-hint">Esta materia no tiene grupos activos disponibles para inscripción.</p>
      </div>`;
  }

  return `
    <div class="enrollment-panel">
      <h4>${enrollment ? 'Actualizar inscripción' : 'Inscribirme'}</h4>
      <div class="field"><label>Carrera</label>${dselHTML(`enroll-career-${m.id}`, CAREERS.map(c=>({value:c,label:c})), career, 'Carrera').replace('class="dsel dsel-inline"', 'class="dsel dsel-inline enrollment-career"')}</div>
      <div class="field"><label>Grupo</label>${dselHTML(`enroll-group-${m.id}`, groupOptions, enrollment?.groupId || groups[0].id, 'Grupo').replace('class="dsel dsel-inline"', 'class="dsel dsel-inline enrollment-group"')}</div>
      <div class="entity-actions">
        <button class="btn btn-primary btn-sm" data-action="save-enrollment" data-id="${m.id}">${enrollment ? 'Guardar inscripción' : 'Inscribirme'}</button>
        ${enrollment ? `<button class="btn btn-danger btn-sm" data-action="remove-enrollment" data-id="${m.id}">Desinscribirme</button>` : ''}
      </div>
    </div>`;
}

function viewSubject(id){
  const m = DB.subjects.find(x=>x.id===id);
  const subjectGroups = DB.groups.filter(g=>g.subjectId===id);
  const isInternshipTerm = m.term === 6;
  const canEdit = SESSION.role==='admin' || (SESSION.role==='teacher' && subjectGroups.some(g=>g.teacherId===SESSION.user.id));
  openModal(`
    <div class="modal-header"><h3>${m.name}</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <div class="entity-tags" style="margin-bottom:14px;">
        <span class="badge badge-blue">${m.code}</span>
        <span class="badge badge-green">${m.credits} créditos</span>
        <span class="badge badge-amber">${m.term}° cuatrimestre</span>
      </div>
      <div class="field"><label>Carrera</label><input value="${m.career}" disabled></div>
      <div class="field"><label>Descripción</label><textarea rows="3" disabled>${m.description}</textarea></div>
      <label style="display:block;font-size:12.5px;font-weight:600;color:var(--text-heading);margin:14px 0 8px;">Grupos</label>
      ${isInternshipTerm
        ? `<p class="field-hint">Los alumnos de 6° cuatrimestre están en estadías, por lo que esta materia no tiene grupos activos este periodo.</p>`
        : subjectGroups.length
          ? subjectGroups.map(g=>{
              const teacher = DB.teachers.find(p=>p.id===g.teacherId);
              return `<div class="grupo-row"><strong>Grupo ${g.group}</strong><span>${teacher?teacher.name:'Sin asignar'} · ${g.students} alumnos</span></div>`;
            }).join('')
          : `<p class="field-hint">No hay groups activos para esta subject en el periodo current.</p>`}
      ${subjectEnrollmentPanel(m, subjectGroups)}
    </div>
    <div class="modal-footer">
      ${canEdit ? `<button class="btn btn-outline" data-action="edit-subject" data-id="${m.id}">Editar</button>` : ''}
      <button class="btn btn-dark" data-close>Cerrar</button>
    </div>
  `);
}

function saveSubjectEnrollment(id){
  const m = DB.subjects.find(x=>x.id===id);
  const career = document.getElementById(`enroll-career-${id}`)?.dataset.value;
  const groupId = Number(document.getElementById(`enroll-group-${id}`)?.dataset.value);
  const group = DB.groups.find(g=>g.id===groupId && g.subjectId===id);

  if(!career || !group){
    toast('error','Inscripción incompleta','Selecciona una carrera y un grupo activo.');
    return;
  }

  const current = studentEnrollment(SESSION.user.id, id);
  if(current){
    if(current.groupId && current.groupId !== groupId){
      const oldGroup = DB.groups.find(g=>g.id===current.groupId);
      if(oldGroup && oldGroup.students > 0) oldGroup.students--;
      group.students++;
    }
    current.groupId = groupId;
    current.career = career;
  } else {
    DB.enrollments.push({ studentId:SESSION.user.id, subjectId:id, groupId, career:career });
    group.students++;
  }

  SESSION.user.career = career;
  SESSION.user.term = m.term;
  closeModal();
  toast('success','Inscripción guardada',`Quedaste inscrito en ${m.name}.`);
  render();
}

function removeSubjectEnrollment(id){
  const current = studentEnrollment(SESSION.user.id, id);
  if(!current) return;
  const group = DB.groups.find(g=>g.id===current.groupId);
  if(group && group.students > 0) group.students--;
  DB.enrollments = DB.enrollments.filter(i=>!(i.studentId===SESSION.user.id && i.subjectId===id));
  closeModal();
  toast('success','Inscripción eliminada','La materia fue retirada de tus materias en curso.');
  render();
}

function editSubject(id){
  const m = DB.subjects.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar materia</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-edit-materia" novalidate>
        <div class="field"><label for="em-nombre">Nombre</label><input id="em-nombre" value="${m.name}"><span class="field-error" data-error-for="em-nombre"></span></div>
        <div class="field"><label for="em-clave">Clave (general, no de un grupo)</label><input id="em-clave" value="${m.code}"><span class="field-error" data-error-for="em-clave"></span></div>
        <div class="field"><label for="em-creditos">Créditos</label><input id="em-creditos" type="number" min="1" value="${m.credits}"></div>
        <div class="field"><label for="em-desc">Descripción</label><textarea id="em-desc" rows="3">${m.description}</textarea></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-subject" data-id="${m.id}">Guardar cambios</button>
    </div>
  `);
}

function saveSubject(id){
  const name = $('#em-nombre').value.trim();
  const code = $('#em-clave').value.trim();
  let ok = true;
  if(!name){ setError('em-nombre','El nombre es obligatorio.'); ok=false; } else setError('em-nombre','');
  if(!code){ setError('em-clave','La clave es obligatoria.'); ok=false; } else setError('em-clave','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  const m = DB.subjects.find(x=>x.id===id);
  m.name=name; m.code=code; m.credits=Number($('#em-creditos').value)||m.credits; m.description=$('#em-desc').value.trim();
  closeModal();
  toast('success','Materia actualizada','Los cambios se guardaron correctamente.');
  render();
}

function manageSubjects(){
  openModal(`
    <div class="modal-header"><h3>Gestionar materias</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <div class="table-wrap">
        <table>
          <thead><tr><th>Materia</th><th>Clave</th><th>Acciones</th></tr></thead>
          <tbody>
            ${DB.subjects.map(m=>`
              <tr>
                <td>${m.name}</td>
                <td>${m.code}</td>
                <td class="row-actions">
                  <button class="icon-action" data-action="edit-subject" data-id="${m.id}" title="Editar">✏️</button>
                  <button class="icon-action danger" data-action="delete-subject" data-id="${m.id}" title="Eliminar">🗑️</button>
                </td>
              </tr>`).join('')}
          </tbody>
        </table>
      </div>
    </div>
    <div class="modal-footer">
      <button class="btn btn-primary" data-action="create-subject">+ Agregar materia</button>
    </div>
  `);
}

function showCreateSubjectForm(){
  openModal(`
    <div class="modal-header"><h3>Nueva materia</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-nueva-materia" novalidate>
        <div class="field"><label for="nm-nombre">Nombre de la materia</label><input id="nm-nombre" placeholder="Algoritmos Avanzados"><span class="field-error" data-error-for="nm-nombre"></span></div>
        <div class="field"><label for="nm-clave">Clave general</label><input id="nm-clave" placeholder="Ej. ALG-AVZ"><span class="field-hint">Un código para la materia en general — no de un grupo en particular.</span><span class="field-error" data-error-for="nm-clave"></span></div>
        <div class="field"><label for="nm-carrera">Carrera</label>
          <select id="nm-carrera"><option value="">Selecciona una carrera</option>${CAREERS.map(c=>`<option>${c}</option>`).join('')}</select>
          <span class="field-error" data-error-for="nm-carrera"></span>
        </div>
        <div class="field"><label for="nm-cuatrimestre">Cuatrimestre</label><input id="nm-cuatrimestre" type="number" min="1" max="9" placeholder="5"></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-new-subject">Guardar</button>
    </div>
  `);
}

function saveNewSubject(){
  const name = $('#nm-nombre').value.trim();
  const code = $('#nm-clave').value.trim();
  const career = $('#nm-carrera').value.trim();
  let ok = true;
  if(!name){ setError('nm-nombre','Escribe el nombre.'); ok=false; } else setError('nm-nombre','');
  if(!code){ setError('nm-clave','La clave es obligatoria.'); ok=false; } else setError('nm-clave','');
  if(!career){ setError('nm-carrera','Indica la carrera.'); ok=false; } else setError('nm-carrera','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.subjects.push({ id:Date.now(), name, code, career, term:Number($('#nm-cuatrimestre').value)||1, credits:6, description:'' });
  closeModal();
  toast('success','Materia creada', `${name} fue agregada al plan de estudios.`);
  render();
}

function deleteSubject(id){
  const m = DB.subjects.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar materia?',
    body:`Se eliminará <strong>${m.name}</strong> permanentemente del sistema.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm: ()=>{
      DB.subjects = DB.subjects.filter(x=>x.id!==id);
      DB.groups = DB.groups.filter(g=>g.subjectId!==id);
      toast('success','Materia eliminada','El registro se eliminó correctamente.');
      manageSubjects();
    }
  });
}
