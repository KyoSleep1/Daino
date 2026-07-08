/* ============================================================
   CUSTOM SELECT (dsel) — rounded dropdown replacing native <select>
   ============================================================ */
const DSEL_HANDLERS = {};

function dselHTML(id, options, selectedValue, placeholder){
  const sel = options.find(o=>String(o.value)===String(selectedValue));
  const label = sel ? sel.label : (placeholder || 'Selecciona');
  return `
    <div class="dsel dsel-inline" id="${id}" data-value="${selectedValue!=null?selectedValue:''}">
      <button type="button" class="dsel-btn"><span class="dsel-label">${label}</span><span class="dsel-chevron">▾</span></button>
      <div class="dsel-menu">
        ${options.map(o=>`<div class="dsel-option ${String(o.value)===String(selectedValue)?'selected':''}" data-value="${o.value}">${o.label}</div>`).join('')}
      </div>
    </div>`;
}

function registerDsel(id, onChange){ DSEL_HANDLERS[id] = onChange; }

document.addEventListener('click', (e)=>{
  const dselBtn = e.target.closest('.dsel-btn');
  if(dselBtn){
    const dsel = dselBtn.closest('.dsel');
    const wasOpen = dsel.classList.contains('open');
    $$('.dsel.open').forEach(d=>{ if(d!==dsel) d.classList.remove('open'); });
    dsel.classList.toggle('open', !wasOpen);
    return;
  }
  const opt = e.target.closest('.dsel-option');
  if(opt){
    const dsel = opt.closest('.dsel');
    const value = opt.dataset.value;
    dsel.dataset.value = value;
    const labelEl = $('.dsel-label', dsel);
    if(labelEl) labelEl.textContent = opt.textContent;
    $$('.dsel-option', dsel).forEach(o=>o.classList.remove('selected'));
    opt.classList.add('selected');
    dsel.classList.remove('open');
    const handler = DSEL_HANDLERS[dsel.id];
    if(handler) handler(value);
    return;
  }
  if(!e.target.closest('.dsel')){
    $$('.dsel.open').forEach(d=>d.classList.remove('open'));
  }
});
