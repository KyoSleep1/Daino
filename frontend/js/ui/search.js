/* ============================================================
   GLOBAL SEARCH
   ============================================================ */
const searchInput = $('#global-search');
const searchResultsBox = $('#search-results');

function runGlobalSearch(q){
  q = q.trim().toLowerCase();
  if(!q){ searchResultsBox.hidden = true; searchResultsBox.innerHTML=''; return; }

  const profMatches = DB.profesores.filter(p =>
    p.nombre.toLowerCase().includes(q) || p.academia.toLowerCase().includes(q) ||
    subjectsByTeacher(p.id).some(g=>g.materia && g.materia.nombre.toLowerCase().includes(q)) ||
    p.carreras.some(c=>c.toLowerCase().includes(q))
  ).slice(0,4);

  const matMatches = DB.materias.filter(m =>
    m.nombre.toLowerCase().includes(q) || m.clave.toLowerCase().includes(q) || m.carrera.toLowerCase().includes(q)
  ).slice(0,4);

  const mailMatches = DB.correos.filter(c =>
    c.asunto.toLowerCase().includes(q) || c.de.toLowerCase().includes(q) || c.preview.toLowerCase().includes(q)
  ).slice(0,4);

  const total = profMatches.length + matMatches.length + mailMatches.length;
  if(!total){
    searchResultsBox.innerHTML = `<div class="search-empty">Sin resultados para “${escapeHtml(q)}”.</div>`;
    searchResultsBox.hidden = false;
    return;
  }

  let html = '';
  if(profMatches.length){
    html += `<div class="search-result-group"><div class="search-result-group-label">Profesores</div>
      ${profMatches.map(p=>`<div class="search-result-item" data-search-action="teacher" data-id="${p.id}">👨‍🏫 ${p.nombre} <span class="res-sub">· ${p.academia}</span></div>`).join('')}
    </div>`;
  }
  if(matMatches.length){
    html += `<div class="search-result-group"><div class="search-result-group-label">Materias</div>
      ${matMatches.map(m=>`<div class="search-result-item" data-search-action="subject" data-id="${m.id}">📘 ${m.nombre} <span class="res-sub">· ${m.clave}</span></div>`).join('')}
    </div>`;
  }
  if(mailMatches.length){
    html += `<div class="search-result-group"><div class="search-result-group-label">Notificaciones</div>
      ${mailMatches.map(c=>`<div class="search-result-item" data-search-action="notification" data-id="${c.id}">🔔 ${c.asunto} <span class="res-sub">· ${c.de}</span></div>`).join('')}
    </div>`;
  }
  searchResultsBox.innerHTML = html;
  searchResultsBox.hidden = false;
}

function escapeHtml(s){ const d=document.createElement('div'); d.textContent=s; return d.innerHTML; }

if(searchInput){
  searchInput.addEventListener('input', debounce(()=> runGlobalSearch(searchInput.value), 200));
  searchInput.addEventListener('focus', ()=>{ if(searchInput.value.trim()) runGlobalSearch(searchInput.value); });
}
document.addEventListener('click', (e)=>{
  if(!e.target.closest('#search-wrap')){ searchResultsBox.hidden = true; }
});
searchResultsBox?.addEventListener('click', (e)=>{
  const item = e.target.closest('[data-search-action]');
  if(!item) return;
  const id = Number(item.dataset.id);
  const kind = item.dataset.searchAction;
  searchResultsBox.hidden = true;
  searchInput.value = '';
  if(kind==='teacher'){ navigate('teachers'); viewTeacherProfile(id); }
  else if(kind==='subject'){ navigate('subjects'); viewSubject(id); }
  else if(kind==='notification'){ navigate('notifications'); openNotification(id); }
});
