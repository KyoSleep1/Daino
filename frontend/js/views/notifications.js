/* ---------- NOTIFICACIONES (antes "Correo") ---------- */
let mailFolder = 'all';
function renderNotifications(){
  const list = mailFolder==='new' ? DB.notifications.filter(c=>!c.read) : DB.notifications;
  const iconMap = { system:'⚙️', event:'🎉', note:'📝', person:'👤' };

  return `
    <div class="view-header">
      <div><h1>Notificaciones</h1><p>Consulta los avisos, recordatorios y novedades de la plataforma.</p></div>
    </div>

    <div class="mail-layout">
      <div class="card mail-folders">
        <button class="mail-folder-btn ${mailFolder==='all'?'active':''}" data-action="mail-folder" data-folder="all">📥 Todas <span>${DB.notifications.length}</span></button>
        <button class="mail-folder-btn ${mailFolder==='new'?'active':''}" data-action="mail-folder" data-folder="new">🔵 Nuevas <span>${DB.notifications.filter(c=>!c.read).length}</span></button>
        <button class="mail-folder-btn" data-action="mark-all-read">✔️ Marcar todo leído</button>
      </div>

      <div class="card" style="padding:0;">
        ${list.length ? list.map(c=>`
          <div class="mail-item ${!c.read?'unread':''}" data-action="open-notification" data-id="${c.id}">
            <span class="mail-type-ico">${iconMap[c.type]}</span>
            <div class="mail-item-body">
              <span class="mail-from">${c.sender}</span>
              <div class="mail-subject">${c.subject}</div>
              <div class="mail-preview">${c.preview}</div>
            </div>
            <span class="mail-time">${c.time}</span>
          </div>`).join('') : `<div style="padding:20px;">${emptyState('📭','Sin notificaciones','No tienes notificaciones en esta carpeta.')}</div>`}
      </div>
    </div>
  `;
}

async function openNotification(id){
  const c = DB.notifications.find(x=>x.id===id);
  if(!c) return;
  try{
    await DainoApi.openNotification(id);
  }catch(error){
    toast('error','No se pudo actualizar', apiErrorMessage(error));
  }
  c.read = true;
  updateMailBadge();
  openModal(`
    <div class="modal-header"><h3>${c.subject}</h3><button class="modal-close" data-close>✕</button></div>
    <div class="modal-body">
      <p style="font-size:12.5px;color:var(--gris-texto);margin-bottom:14px;"><strong style="color:var(--text-heading);">${c.sender}</strong> · ${c.time}</p>
      <p style="font-size:13.5px;line-height:1.6;color:var(--text-body);">${c.preview} Este es contenido de ejemplo del prototipo para mostrar cómo se vería la notificación completa dentro de Daino.</p>
    </div>
    <div class="modal-footer">
      <button class="btn btn-dark" data-close>Cerrar</button>
    </div>
  `);
  if(currentView==='notifications') render();
}

async function markAllNotificationsRead(){
  try{
    await DainoApi.markAllNotificationsRead();
    updateMailBadge();
    render();
    toast('success','Listo','Todas las notificaciones se marcaron como leídas.');
  }catch(error){
    toast('error','No se pudo actualizar', apiErrorMessage(error));
  }
}

function updateMailBadge(){
  const n = DB.notifications.filter(c=>!c.read).length;
  const badge = $('#mail-badge');
  if(!badge) return;
  if(n>0){ badge.style.display='inline-block'; badge.textContent = n; } else { badge.style.display='none'; }
}
