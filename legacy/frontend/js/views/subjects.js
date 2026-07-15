/* ---------- MATERIAS ---------- */
let subjectFilters = { career:'', mine:false };
function subjectCodeOf(subject){
  return String(subject?.code || '').trim() || 'SIN-CLAVE';
}

function subjectOfferings(subjectId){
  return (DB.groups || []).filter(group=>Number(group.subjectId) === Number(subjectId));
}

function renderSubjects(){
  const mySubjectIds = SESSION.role === 'student' ? enrolledSubjectIds(SESSION.user.id) : new Set();
  const filtered = (DB.subjects || []).filter(m=>{
    const matchCareer = !subjectFilters.career || (DB.groups || []).some(g=>{
      if(Number(g.subjectId) !== Number(m.id)) return false;
      const facultyName = (DB.faculties || []).find(f=>Number(f.id) === Number(g.facultyId) || f.acronym === g.faculty)?.name || g.faculty || '';
      return facultyName === subjectFilters.career;
    });
    const matchMine = SESSION.role !== 'student' || !subjectFilters.mine || mySubjectIds.has(m.id);
    return matchCareer && matchMine;
  });
  const page = clampPage(LIST_PAGE_STATE.subjects, filtered.length);
  LIST_PAGE_STATE.subjects = page;
  const visibleSubjects = pageSlice(filtered, page);

  return `
    <div class="view-header">
      <div><h1>Materias</h1><p>Explora el plan de estudios, créditos y grupos activos.</p></div>
      ${SESSION.role==='admin' ? `<div class="button-row"><button class="btn btn-outline" data-action="manage-offerings">Ofertas académicas</button><button class="btn btn-primary" data-action="manage-subjects">Gestionar materias</button></div>` : ''}
    </div>

    <div class="filter-bar centered">
      ${dselHTML('mat-filter-carrera', [{value:'',label:'Todas las carreras'}, ...CAREERS.map(c=>({value:c,label:c}))], subjectFilters.career, 'Carrera')}
      ${SESSION.role==='student' ? `<button class="btn btn-outline btn-sm ${subjectFilters.mine?'active-filter':''}" data-action="toggle-my-subjects">Mis materias</button>` : ''}
    </div>

    ${filtered.length ? `
    <div class="grid grid-3">
      ${visibleSubjects.map(m=>{
        const code = subjectCodeOf(m);
        const subjectGroups = subjectOfferings(m.id);
        const teacherNames = [...new Set(subjectGroups.map(g=>(DB.teachers || []).find(p=>Number(p.id)===Number(g.teacherId))?.name || g.teacher).filter(Boolean))];
        const enrollment = SESSION.role === 'student' ? studentEnrollment(SESSION.user.id, m.id) : null;
        return `
        <div class="entity-card">
          <div class="entity-top">
            <div class="avatar-lg" style="background:var(--azul-principal);">${code.slice(0,2)}</div>
            <div><strong>${m.name}</strong><span>${code} · ${subjectGroups.length} oferta(s)</span></div>
          </div>
          <div class="entity-tags"><span class="badge badge-green">${m.credits || 0} créditos</span>${enrollment ? '<span class="badge badge-amber">Inscrito</span>' : ''}</div>
          <span class="entity-muted-line">${icon('user')} ${teacherNames.length ? teacherNames.join(', ') : 'Sin asignar'}</span>
          <div class="entity-actions">
            <button class="btn btn-outline btn-sm" data-action="view-subject" data-id="${m.id}">Ver detalle</button>
          </div>
        </div>`;
      }).join('')}
    </div>
    ${paginationHTML('subjects', page, filtered.length)}
    ` : emptyState('📚','Sin materias','No encontramos materias con esos filtros.')}
  `;
}

function viewSubject(id){
  const m = DB.subjects.find(x=>Number(x.id)===Number(id));
  const subjectGroups = subjectOfferings(id);
  const canEdit = SESSION.role==='admin' || (SESSION.role==='teacher' && subjectGroups.some(g=>g.teacherId===SESSION.user.id));
  openModal(`
    <div class="modal-header"><h3>${m.name}</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <div class="entity-tags" style="margin-bottom:14px;">
        <span class="badge badge-blue">${subjectCodeOf(m)}</span>
        <span class="badge badge-green">${m.credits || 0} créditos</span>
      </div>
      <div class="field"><label>Descripción</label><textarea rows="3" disabled>${m.description || ''}</textarea></div>
      <label style="display:block;font-size:12.5px;font-weight:600;color:var(--text-heading);margin:14px 0 8px;">Ofertas activas</label>
      ${subjectGroups.length
          ? subjectGroups.map(g=>{
              const teacher = (DB.teachers || []).find(p=>Number(p.id)===Number(g.teacherId));
              return `<div class="grupo-row"><strong>${g.faculty || ''} Grupo ${g.group}</strong><span>${teacher?.name || g.teacher || 'Sin asignar'} · ${g.period || 'Periodo vigente'}</span></div>`;
            }).join('')
          : `<p class="field-hint">No hay ofertas activas para esta materia en el periodo actual.</p>`}
    </div>
    <div class="modal-footer">
      ${canEdit ? `<button class="btn btn-outline" data-action="edit-subject" data-id="${m.id}">Editar</button>` : ''}
      <button class="btn btn-dark" data-close>Cerrar</button>
    </div>
  `);
}

function editSubject(id){
  const m = DB.subjects.find(x=>Number(x.id)===Number(id));
  openModal(`
    <div class="modal-header"><h3>Editar materia</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-edit-materia" novalidate>
        <div class="field"><label for="em-nombre">Nombre</label><input id="em-nombre" value="${m.name}"><span class="field-error" data-error-for="em-nombre"></span></div>
        <div class="field"><label for="em-clave">Clave (general, no de un grupo)</label><input id="em-clave" value="${m.code || ''}"><span class="field-error" data-error-for="em-clave"></span></div>
        <div class="field"><label for="em-creditos">Créditos</label><input id="em-creditos" type="number" min="1" value="${m.credits || 0}"></div>
        <div class="field"><label for="em-desc">Descripción</label><textarea id="em-desc" rows="3">${m.description || ''}</textarea></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-subject" data-id="${m.id}">Guardar cambios</button>
    </div>
  `);
}

async function saveSubject(id){
  const name = $('#em-nombre').value.trim();
  const code = $('#em-clave').value.trim();
  let ok = true;
  if(!name){ setError('em-nombre','El nombre es obligatorio.'); ok=false; } else setError('em-nombre','');
  if(!code){ setError('em-clave','La clave es obligatoria.'); ok=false; } else setError('em-clave','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  const m = DB.subjects.find(x=>x.id===id);
  try{
    await DainoApi.updateSubject(id, {
      name,
      code,
      credits: Number($('#em-creditos').value)||m.credits,
      description: $('#em-desc').value.trim(),
    });
    closeModal();
    toast('success','Materia actualizada','Los cambios se guardaron correctamente.');
    render();
  }catch(error){
    toast('error','No se pudo guardar', apiErrorMessage(error));
  }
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
                  <button class="icon-action" data-action="edit-subject" data-id="${m.id}" title="Editar">${icon('pencil')}</button>
                  <button class="icon-action danger" data-action="delete-subject" data-id="${m.id}" title="Eliminar">${icon('trash-2')}</button>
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
        <div class="field"><label for="nm-creditos">Créditos</label><input id="nm-creditos" type="number" min="0" value="6"></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-new-subject">Guardar</button>
    </div>
  `);
}

async function saveNewSubject(){
  const name = $('#nm-nombre').value.trim();
  const code = $('#nm-clave').value.trim();
  let ok = true;
  if(!name){ setError('nm-nombre','Escribe el nombre.'); ok=false; } else setError('nm-nombre','');
  if(!code){ setError('nm-clave','La clave es obligatoria.'); ok=false; } else setError('nm-clave','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  try{
    await DainoApi.createSubject({ name, code, credits:Number($('#nm-creditos').value)||0, description:'' });
    closeModal();
    toast('success','Materia creada', `${name} fue agregada al plan de estudios.`);
    render();
  }catch(error){
    toast('error','No se pudo guardar', apiErrorMessage(error));
  }
}

function manageOfferings(){
  openModal(`
    <div class="modal-header"><h3>Ofertas académicas</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body"><div class="table-wrap"><table><thead><tr><th>Materia</th><th>Grupo</th><th>Periodo</th><th>Profesor</th><th></th></tr></thead><tbody>
      ${(DB.groups || []).map(g=>`<tr><td>${g.subject || DB.subjects.find(s=>Number(s.id)===Number(g.subjectId))?.name || ''}</td><td>${g.faculty || ''} ${g.group}</td><td>${g.period || ''}</td><td>${g.teacher || DB.teachers.find(t=>Number(t.id)===Number(g.teacherId))?.name || ''}</td><td><button class="icon-action danger" data-action="delete-offering" data-id="${g.id}" title="Eliminar">${icon('trash-2')}</button></td></tr>`).join('')}
    </tbody></table></div></div>
    <div class="modal-footer"><button class="btn btn-primary" data-action="create-offering">Agregar oferta</button></div>`);
}

function createOfferingModal(){
  const faculties=(DB.faculties||[]).filter(f=>f.active!==false);
  const facultyId=faculties[0]?.id;
  const groups=(DB.studentGroups||[]).filter(g=>g.facultyId===facultyId);
  openModal(`
    <div class="modal-header"><h3>Nueva oferta académica</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body"><form class="compact-form">
      <div class="field"><label>Facultad</label>${dselHTML('offer-faculty',faculties.map(f=>({value:f.id,label:`${f.acronym} - ${f.name}`})),facultyId,'Facultad')}</div>
      <div class="field" id="offer-group-field"><label>Grupo</label>${dselHTML('offer-group',groups.map(g=>({value:g.id,label:g.group})),groups[0]?.id,'Grupo')}</div>
      <div class="field"><label>Periodo</label>${dselHTML('offer-period',(DB.academicPeriods||[]).map(p=>({value:p.id,label:p.name})),DB.activeAcademicPeriod?.id,'Periodo')}</div>
      <div class="field"><label>Materia</label>${dselHTML('offer-subject',DB.subjects.map(s=>({value:s.id,label:s.name})),DB.subjects[0]?.id,'Materia')}</div>
      <div class="field"><label>Profesor</label>${dselHTML('offer-teacher',DB.teachers.filter(t=>t.active!==false).map(t=>({value:t.id,label:t.name})),DB.teachers[0]?.id,'Profesor')}</div>
    </form></div><div class="modal-footer"><button class="btn btn-ghost" data-close>Cancelar</button><button class="btn btn-primary" data-action="save-offering">Guardar</button></div>`);
  registerDsel('offer-faculty',id=>{const list=(DB.studentGroups||[]).filter(g=>Number(g.facultyId)===Number(id));$('#offer-group-field').innerHTML=`<label>Grupo</label>${dselHTML('offer-group',list.map(g=>({value:g.id,label:g.group})),list[0]?.id,'Grupo')}`;});
}

async function saveOffering(){
  try{
    await DainoApi.createCourseOffering({facultyId:Number($('#offer-faculty').dataset.value),groupId:Number($('#offer-group').dataset.value),periodId:Number($('#offer-period').dataset.value),subjectId:Number($('#offer-subject').dataset.value),teacherId:Number($('#offer-teacher').dataset.value)});
    closeModal(); toast('success','Oferta creada','La materia quedó asignada al grupo y periodo.'); render();
  }catch(error){ toast('error','No se pudo crear la oferta',apiErrorMessage(error)); }
}

async function deleteOffering(id){
  try{ await DainoApi.deleteCourseOffering(id); toast('success','Oferta eliminada','La oferta académica fue eliminada.'); manageOfferings(); }catch(error){ toast('error','No se pudo eliminar',apiErrorMessage(error)); }
}

function deleteSubject(id){
  const m = DB.subjects.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar materia?',
    body:`Se eliminará <strong>${m.name}</strong> permanentemente del sistema.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm: async ()=>{
      try{
        await DainoApi.deleteSubject(id);
        toast('success','Materia eliminada','El registro se eliminó correctamente.');
        manageSubjects();
      }catch(error){
        toast('error','No se pudo eliminar', apiErrorMessage(error));
      }
    }
  });
}
