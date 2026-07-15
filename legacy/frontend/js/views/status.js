/* ---------- Access denied / 404 ---------- */
function renderAccessDenied(){
  viewArea.innerHTML = `
    <div class="status-view">
      <div class="status-emoji">🔒</div>
      <h2>Acceso denegado</h2>
      <p>No tienes permisos para entrar a esta página.</p>
      <button class="btn btn-primary" data-action="goto-home">Volver al inicio</button>
    </div>`;
  wireViewEvents();
}

function emptyState(icon, title, desc){
  return `<div class="empty-state"><div class="empty-ico">${icon}</div><strong>${title}</strong><p>${desc}</p></div>`;
}
