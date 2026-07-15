/* ---------- NOTIFICACIONES (antes "Correo") ---------- */
let mailFolder = 'all';
function renderNotifications(){
  const list = mailFolder==='new' ? DB.notifications.filter(c=>!c.read) : DB.notifications;
  const iconMap = { system:'⚙️', event:'🎉', note:'📝', person:'👤' };

  return `
    <div class="view-header">
      <div><h1>Notificaciones</h1><p>Consulta los avisos, recordatorios y novedades de la plataforma.</p></div>
      ${SESSION.role==='admin' ? '<button class="btn btn-primary" data-action="create-notification">Crear aviso</button>' : ''}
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

function notificationTargetOptions(type){
  if(type==='role') return [{value:'student',label:'Alumnos'},{value:'teacher',label:'Profesores'},{value:'admin',label:'Administradores'}];
  if(type==='faculty') return (DB.faculties||[]).map(f=>({value:f.id,label:`${f.acronym} - ${f.name}`}));
  if(type==='group') return (DB.studentGroups||[]).map(g=>({value:g.id,label:`${DB.faculties.find(f=>Number(f.id)===Number(g.facultyId))?.acronym || ''} Grupo ${g.group}`}));
  if(type==='user') return (DB.users||[]).map(u=>({value:u.id,label:`${u.name} (${u.email})`}));
  return [];
}

function createNotificationModal(){
  openModal(`<div class="modal-header"><h3>Nuevo aviso</h3><button class="modal-close" data-close>✕</button></div><div class="modal-body"><form class="compact-form">
    <div class="field"><label for="notice-title">Título</label><input id="notice-title"><span class="field-error" data-error-for="notice-title"></span></div>
    <div class="field"><label for="notice-message">Mensaje</label><textarea id="notice-message" rows="4"></textarea><span class="field-error" data-error-for="notice-message"></span></div>
    <div class="field"><label>Tipo</label>${dselHTML('notice-type',[{value:'system',label:'Sistema'},{value:'academic',label:'Académico'}],'system','Tipo')}</div>
    <div class="field"><label>Destinatarios</label>${dselHTML('notice-target-type',[{value:'all',label:'Toda la comunidad'},{value:'role',label:'Por rol'},{value:'faculty',label:'Por carrera'},{value:'group',label:'Por grupo'},{value:'user',label:'Usuario específico'}],'all','Destinatarios')}</div>
    <div class="field" id="notice-target-value" hidden></div>
  </form></div><div class="modal-footer"><button class="btn btn-ghost" data-close>Cancelar</button><button class="btn btn-primary" data-action="save-notification">Enviar aviso</button></div>`);
  registerDsel('notice-target-type',type=>{const options=notificationTargetOptions(type);const field=$('#notice-target-value');field.hidden=type==='all';field.innerHTML=`<label>Selecciona</label>${dselHTML('notice-target',options,options[0]?.value,'Selecciona')}`;});
}

async function saveNotification(){
  const title=$('#notice-title').value.trim(); const message=$('#notice-message').value.trim(); let ok=true;
  if(!title){setError('notice-title','Escribe un título.');ok=false;}else setError('notice-title','');
  if(!message){setError('notice-message','Escribe un mensaje.');ok=false;}else setError('notice-message','');
  if(!ok)return;
  const targetType=$('#notice-target-type').dataset.value;
  const targetValue=targetType==='all'?null:$('#notice-target')?.dataset.value;
  try{await DainoApi.createNotification({title,message,type:$('#notice-type').dataset.value,targets:[{type:targetType,value:targetValue}]});closeModal();toast('success','Aviso enviado','Los destinatarios seleccionados ya lo pueden consultar.');render();}catch(error){toast('error','No se pudo enviar',apiErrorMessage(error));}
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
  if(badge){ badge.hidden=n===0; badge.style.display=n>0?'inline-block':'none'; badge.textContent=n; }
  const dot=$('#btn-bell .dot');
  if(dot){ dot.hidden=n===0; dot.style.display=n>0?'block':'none'; }
}
