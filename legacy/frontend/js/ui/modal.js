/* ============================================================
   MODAL SYSTEM
   ============================================================ */
const modalRoot = $('#modal-root');
const modalBackdrop = $('#modal-backdrop');

function openModal(innerHTML, opts={}){
  modalRoot.innerHTML = `<div class="modal ${opts.small?'small':''} ${opts.className||''}" id="active-modal">${innerHTML}</div>`;
  modalBackdrop.hidden = false;
  refreshIcons(modalRoot);
  requestAnimationFrame(()=>{
    modalBackdrop.classList.add('show');
    $('#active-modal').classList.add('show');
  });
}
function closeModal(){
  const m = $('#active-modal');
  if(!m) return;
  m.classList.remove('show');
  modalBackdrop.classList.remove('show');
  setTimeout(()=>{ modalRoot.innerHTML=''; modalBackdrop.hidden = true; }, 200);
}
modalBackdrop.addEventListener('click', closeModal);
document.addEventListener('keydown', (e)=>{ if(e.key === 'Escape') closeModal(); });

function confirmModal({title, body, confirmText='Confirmar', confirmClass='btn-primary', onConfirm}){
  openModal(`
    <div class="modal-body" style="text-align:center;padding-top:26px;">
      <div class="modal-icon warn">${icon('triangle-alert')}</div>
      <h3 style="margin:0 0 8px;color:var(--text-heading);">${title}</h3>
      <p style="color:var(--gris-texto);font-size:13.5px;">${body}</p>
    </div>
    <div class="modal-footer" style="justify-content:center;">
      <button class="btn btn-ghost" data-close>Cancelar</button>
      <button class="btn ${confirmClass}" id="confirm-action-btn">${confirmText}</button>
    </div>
  `, {small:true});
  $('#confirm-action-btn').addEventListener('click', ()=>{ closeModal(); onConfirm(); });
}
