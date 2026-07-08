/* ---------- NOTIFICACIONES (antes "Correo") ---------- */
let mailFolder = 'all';
function renderNotifications(){
  const list = mailFolder==='new' ? DB.correos.filter(c=>!c.leido) : DB.correos;
  const iconMap = { sistema:'⚙️', evento:'🎉', nota:'📝', persona:'👤' };

  return `
    <div class="view-header">
      <div><h1>Notificaciones</h1><p>Consulta los avisos, recordatorios y novedades de la plataforma.</p></div>
    </div>

    <div class="mail-layout">
      <div class="card mail-folders">
        <button class="mail-folder-btn ${mailFolder==='all'?'active':''}" data-action="mail-folder" data-folder="all">📥 Todas <span>${DB.correos.length}</span></button>
        <button class="mail-folder-btn ${mailFolder==='new'?'active':''}" data-action="mail-folder" data-folder="new">🔵 Nuevas <span>${DB.correos.filter(c=>!c.leido).length}</span></button>
        <button class="mail-folder-btn" data-action="mark-all-read">✔️ Marcar todo leído</button>
      </div>

      <div class="card" style="padding:0;">
        ${list.length ? list.map(c=>`
          <div class="mail-item ${!c.leido?'unread':''}" data-action="open-notification" data-id="${c.id}">
            <span class="mail-type-ico">${iconMap[c.tipo]}</span>
            <div class="mail-item-body">
              <span class="mail-from">${c.de}</span>
              <div class="mail-subject">${c.asunto}</div>
              <div class="mail-preview">${c.preview}</div>
            </div>
            <span class="mail-time">${c.hora}</span>
          </div>`).join('') : `<div style="padding:20px;">${emptyState('📭','Sin notificaciones','No tienes notificaciones en esta carpeta.')}</div>`}
      </div>
    </div>
  `;
}

function openNotification(id){
  const c = DB.correos.find(x=>x.id===id);
  c.leido = true;
  updateMailBadge();
  openModal(`
    <div class="modal-header"><h3>${c.asunto}</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <p style="font-size:12.5px;color:var(--gris-texto);margin-bottom:14px;"><strong style="color:var(--text-heading);">${c.de}</strong> · ${c.hora}</p>
      <p style="font-size:13.5px;line-height:1.6;color:var(--text-body);">${c.preview} Este es contenido de ejemplo del prototipo para mostrar cómo se vería la notificación completa dentro de DAINO.</p>
    </div>
    <div class="modal-footer">
      <button class="btn btn-dark" data-close>Cerrar</button>
    </div>
  `);
  if(currentView==='notifications') render();
}

function updateMailBadge(){
  const n = DB.correos.filter(c=>!c.leido).length;
  const badge = $('#mail-badge');
  if(!badge) return;
  if(n>0){ badge.style.display='inline-block'; badge.textContent = n; } else { badge.style.display='none'; }
}
