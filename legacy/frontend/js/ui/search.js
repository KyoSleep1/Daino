/* ============================================================
   GLOBAL SEARCH
   ============================================================ */
const searchInput = $('#global-search');
const searchResultsBox = $('#search-results');

function runGlobalSearch(q){
  q = q.trim().toLowerCase();
  if(!q){ searchResultsBox.hidden = true; searchResultsBox.innerHTML=''; return; }

  const profMatches = DB.teachers.filter(p =>
    String(p.name || '').toLowerCase().includes(q) || String(p.academy || '').toLowerCase().includes(q) ||
    subjectsByTeacher(p.id).some(g=>g.subject && g.subject.name.toLowerCase().includes(q)) ||
    (p.careers || []).some(c=>String(c || '').toLowerCase().includes(q))
  ).slice(0,4);

  const matMatches = DB.subjects.filter(m =>
    String(m.name || '').toLowerCase().includes(q) || String(m.code||'').toLowerCase().includes(q) || String(m.career||'').toLowerCase().includes(q)
  ).slice(0,4);

  const mailMatches = DB.notifications.filter(c =>
    String(c.subject || '').toLowerCase().includes(q) || String(c.sender || '').toLowerCase().includes(q) || String(c.preview || '').toLowerCase().includes(q)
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
      ${profMatches.map(p=>`<div class="search-result-item" data-search-action="teacher" data-id="${p.id}">${icon('presentation')} ${p.name} <span class="res-sub">${p.academy ? `· ${p.academy}` : ''}</span></div>`).join('')}
    </div>`;
  }
  if(matMatches.length){
    html += `<div class="search-result-group"><div class="search-result-group-label">Materias</div>
      ${matMatches.map(m=>`<div class="search-result-item" data-search-action="subject" data-id="${m.id}">${icon('book-open')} ${m.name} <span class="res-sub">${m.code ? `· ${m.code}` : ''}</span></div>`).join('')}
    </div>`;
  }
  if(mailMatches.length){
    html += `<div class="search-result-group"><div class="search-result-group-label">Notificaciones</div>
      ${mailMatches.map(c=>`<div class="search-result-item" data-search-action="notification" data-id="${c.id}">${icon('bell')} ${c.subject} <span class="res-sub">${c.sender ? `· ${c.sender}` : ''}</span></div>`).join('')}
    </div>`;
  }
  searchResultsBox.innerHTML = html;
  refreshIcons(searchResultsBox);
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
