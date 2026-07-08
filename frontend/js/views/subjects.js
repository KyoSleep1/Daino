/* ---------- MATERIAS ---------- */
let matFilters = { carrera:'', mine:false };
function renderSubjects(){
  const mySubjectIds = SESSION.role === 'alumno' ? enrolledSubjectIds(SESSION.user.id) : new Set();
  const filtered = DB.materias.filter(m=>{
    const matchCareer = !matFilters.carrera || m.carrera === matFilters.carrera;
    const matchMine = SESSION.role !== 'alumno' || !matFilters.mine || mySubjectIds.has(m.id);
    return matchCareer && matchMine;
  });

  return `
    <div class="view-header">
      <div><h1>Materias</h1><p>Explora el plan de estudios, créditos y grupos activos.</p></div>
      ${SESSION.role==='admin' ? `<button class="btn btn-primary" data-action="manage-subjects">🛠 Gestionar materias</button>` : ''}
    </div>

    <div class="filter-bar centered">
      ${dselHTML('mat-filter-carrera', [{value:'',label:'Todas las carreras'}, ...CARRERAS.map(c=>({value:c,label:c}))], matFilters.carrera, 'Carrera')}
      ${SESSION.role==='alumno' ? `<button class="btn btn-outline btn-sm ${matFilters.mine?'active-filter':''}" data-action="toggle-my-subjects">Mis materias</button>` : ''}
    </div>

    ${filtered.length ? `<div class="grid grid-3">
      ${filtered.map(m=>{
        const gruposDeMateria = DB.grupos.filter(g=>g.materiaId===m.id);
        const profNames = [...new Set(gruposDeMateria.map(g=>DB.profesores.find(p=>p.id===g.profesorId)?.nombre).filter(Boolean))];
        const enrollment = SESSION.role === 'alumno' ? studentEnrollment(SESSION.user.id, m.id) : null;
        return `
        <div class="entity-card">
          <div class="entity-top">
            <div class="avatar-lg" style="background:var(--azul-principal);">${m.clave.slice(0,2)}</div>
            <div><strong>${m.nombre}</strong><span>${m.clave} · Cuat. ${m.cuatrimestre}</span></div>
          </div>
          <div class="entity-tags"><span class="badge badge-blue">${m.carrera}</span><span class="badge badge-green">${m.creditos} cr?ditos</span>${enrollment ? '<span class="badge badge-amber">Inscrito</span>' : ''}</div>
          <span style="font-size:12px;color:var(--gris-texto);">👤 ${profNames.length ? profNames.join(', ') : 'Sin asignar'}</span>
          <div class="entity-actions">
            <button class="btn btn-outline btn-sm" data-action="view-subject" data-id="${m.id}">Ver detalle</button>
          </div>
        </div>`;
      }).join('')}
    </div>` : emptyState('📚','Sin materias','No encontramos materias con esos filtros.')}
  `;
}

function subjectEnrollmentPanel(m, groups){
  if(SESSION.role !== 'alumno') return '';
  const enrollment = studentEnrollment(SESSION.user.id, m.id);
  const career = enrollment?.carrera || SESSION.user.carrera || m.carrera;
  const groupOptions = groups.map(g=>{
    const prof = DB.profesores.find(p=>p.id===g.profesorId);
    return { value:g.id, label:`Grupo ${g.grupo} · ${prof?prof.nombre:'Sin asignar'}` };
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
      <div class="field"><label>Carrera</label>${dselHTML(`enroll-career-${m.id}`, CARRERAS.map(c=>({value:c,label:c})), career, 'Carrera').replace('class="dsel dsel-inline"', 'class="dsel dsel-inline enrollment-career"')}</div>
      <div class="field"><label>Grupo</label>${dselHTML(`enroll-group-${m.id}`, groupOptions, enrollment?.grupoId || groups[0].id, 'Grupo').replace('class="dsel dsel-inline"', 'class="dsel dsel-inline enrollment-group"')}</div>
      <div class="entity-actions">
        <button class="btn btn-primary btn-sm" data-action="save-enrollment" data-id="${m.id}">${enrollment ? 'Guardar inscripción' : 'Inscribirme'}</button>
        ${enrollment ? `<button class="btn btn-danger btn-sm" data-action="remove-enrollment" data-id="${m.id}">Desinscribirme</button>` : ''}
      </div>
    </div>`;
}

function viewSubject(id){
  const m = DB.materias.find(x=>x.id===id);
  const gruposDeMateria = DB.grupos.filter(g=>g.materiaId===id);
  const esEstadias = m.cuatrimestre === 6;
  const puedeEditar = SESSION.role==='admin' || (SESSION.role==='profesor' && gruposDeMateria.some(g=>g.profesorId===SESSION.user.id));
  openModal(`
    <div class="modal-header"><h3>${m.nombre}</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <div class="entity-tags" style="margin-bottom:14px;">
        <span class="badge badge-blue">${m.clave}</span>
        <span class="badge badge-green">${m.creditos} créditos</span>
        <span class="badge badge-amber">${m.cuatrimestre}° cuatrimestre</span>
      </div>
      <div class="field"><label>Carrera</label><input value="${m.carrera}" disabled></div>
      <div class="field"><label>Descripción</label><textarea rows="3" disabled>${m.descripcion}</textarea></div>
      <label style="display:block;font-size:12.5px;font-weight:600;color:var(--text-heading);margin:14px 0 8px;">Grupos</label>
      ${esEstadias
        ? `<p class="field-hint">Los alumnos de 6° cuatrimestre están en estadías, por lo que esta materia no tiene grupos activos este periodo.</p>`
        : gruposDeMateria.length
          ? gruposDeMateria.map(g=>{
              const prof = DB.profesores.find(p=>p.id===g.profesorId);
              return `<div class="grupo-row"><strong>Grupo ${g.grupo}</strong><span>${prof?prof.nombre:'Sin asignar'} · ${g.alumnos} alumnos</span></div>`;
            }).join('')
          : `<p class="field-hint">No hay grupos activos para esta materia en el periodo actual.</p>`}
      ${subjectEnrollmentPanel(m, gruposDeMateria)}
    </div>
    <div class="modal-footer">
      ${puedeEditar ? `<button class="btn btn-outline" data-action="edit-subject" data-id="${m.id}">Editar</button>` : ''}
      <button class="btn btn-dark" data-close>Cerrar</button>
    </div>
  `);
}

function saveSubjectEnrollment(id){
  const m = DB.materias.find(x=>x.id===id);
  const career = document.getElementById(`enroll-career-${id}`)?.dataset.value;
  const groupId = Number(document.getElementById(`enroll-group-${id}`)?.dataset.value);
  const group = DB.grupos.find(g=>g.id===groupId && g.materiaId===id);

  if(!career || !group){
    toast('error','Inscripción incompleta','Selecciona una carrera y un grupo activo.');
    return;
  }

  const current = studentEnrollment(SESSION.user.id, id);
  if(current){
    if(current.grupoId && current.grupoId !== groupId){
      const oldGroup = DB.grupos.find(g=>g.id===current.grupoId);
      if(oldGroup && oldGroup.alumnos > 0) oldGroup.alumnos--;
      group.alumnos++;
    }
    current.grupoId = groupId;
    current.carrera = career;
  } else {
    DB.inscripciones.push({ alumnoId:SESSION.user.id, materiaId:id, grupoId, carrera:career });
    group.alumnos++;
  }

  SESSION.user.carrera = career;
  SESSION.user.cuatrimestre = m.cuatrimestre;
  closeModal();
  toast('success','Inscripción guardada',`Quedaste inscrito en ${m.nombre}.`);
  render();
}

function removeSubjectEnrollment(id){
  const current = studentEnrollment(SESSION.user.id, id);
  if(!current) return;
  const group = DB.grupos.find(g=>g.id===current.grupoId);
  if(group && group.alumnos > 0) group.alumnos--;
  DB.inscripciones = DB.inscripciones.filter(i=>!(i.alumnoId===SESSION.user.id && i.materiaId===id));
  closeModal();
  toast('success','Inscripción eliminada','La materia fue retirada de tus materias en curso.');
  render();
}

function editSubject(id){
  const m = DB.materias.find(x=>x.id===id);
  openModal(`
    <div class="modal-header"><h3>Editar materia</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <form id="form-edit-materia" novalidate>
        <div class="field"><label for="em-nombre">Nombre</label><input id="em-nombre" value="${m.nombre}"><span class="field-error" data-error-for="em-nombre"></span></div>
        <div class="field"><label for="em-clave">Clave (general, no de un grupo)</label><input id="em-clave" value="${m.clave}"><span class="field-error" data-error-for="em-clave"></span></div>
        <div class="field"><label for="em-creditos">Créditos</label><input id="em-creditos" type="number" min="1" value="${m.creditos}"></div>
        <div class="field"><label for="em-desc">Descripción</label><textarea id="em-desc" rows="3">${m.descripcion}</textarea></div>
      </form>
    </div>
    <div class="modal-footer">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn btn-primary" data-action="save-subject" data-id="${m.id}">Guardar cambios</button>
    </div>
  `);
}

function saveSubject(id){
  const nombre = $('#em-nombre').value.trim();
  const clave = $('#em-clave').value.trim();
  let ok = true;
  if(!nombre){ setError('em-nombre','El nombre es obligatorio.'); ok=false; } else setError('em-nombre','');
  if(!clave){ setError('em-clave','La clave es obligatoria.'); ok=false; } else setError('em-clave','');
  if(!ok){ toast('error','No se pudo guardar','Revisa los campos marcados.'); return; }

  const m = DB.materias.find(x=>x.id===id);
  m.nombre=nombre; m.clave=clave; m.creditos=Number($('#em-creditos').value)||m.creditos; m.descripcion=$('#em-desc').value.trim();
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
            ${DB.materias.map(m=>`
              <tr>
                <td>${m.nombre}</td>
                <td>${m.clave}</td>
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
          <select id="nm-carrera"><option value="">Selecciona una carrera</option>${CARRERAS.map(c=>`<option>${c}</option>`).join('')}</select>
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
  const nombre = $('#nm-nombre').value.trim();
  const clave = $('#nm-clave').value.trim();
  const carrera = $('#nm-carrera').value.trim();
  let ok = true;
  if(!nombre){ setError('nm-nombre','Escribe el nombre.'); ok=false; } else setError('nm-nombre','');
  if(!clave){ setError('nm-clave','La clave es obligatoria.'); ok=false; } else setError('nm-clave','');
  if(!carrera){ setError('nm-carrera','Indica la carrera.'); ok=false; } else setError('nm-carrera','');
  if(!ok){ toast('error','Faltan datos','Completa el formulario correctamente.'); return; }

  DB.materias.push({ id:Date.now(), nombre, clave, carrera, cuatrimestre:Number($('#nm-cuatrimestre').value)||1, creditos:6, descripcion:'' });
  closeModal();
  toast('success','Materia creada', `${nombre} fue agregada al plan de estudios.`);
  render();
}

function deleteSubject(id){
  const m = DB.materias.find(x=>x.id===id);
  confirmModal({
    title:'¿Eliminar materia?',
    body:`Se eliminará <strong>${m.nombre}</strong> permanentemente del sistema.`,
    confirmText:'Eliminar', confirmClass:'btn-danger',
    onConfirm: ()=>{
      DB.materias = DB.materias.filter(x=>x.id!==id);
      DB.grupos = DB.grupos.filter(g=>g.materiaId!==id);
      toast('success','Materia eliminada','El registro se eliminó correctamente.');
      manageSubjects();
    }
  });
}
