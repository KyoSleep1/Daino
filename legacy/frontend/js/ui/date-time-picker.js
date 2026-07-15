/* ============================================================
   CUSTOM DATE / DATETIME PICKER
   ============================================================ */
const DT_STATE = {};
const DT_MIN_YEAR = new Date().getFullYear();
const DT_MAX_YEAR = DT_MIN_YEAR + 2;

function dtFieldHTML(fieldId, opts={}){
  const now = new Date();
  let year = now.getFullYear(), month = now.getMonth(), day = null, hour=9, minute=0, ampm='AM';
  if(opts.initialISO){
    const d = new Date(opts.initialISO+'T00:00:00');
    year = d.getFullYear(); month = d.getMonth(); day = d.getDate();
  }
  if(opts.initialHora){
    const [h,m] = opts.initialHora.split(':').map(Number);
    ampm = h>=12 ? 'PM':'AM';
    hour = h % 12; if(hour===0) hour = 12;
    minute = m||0;
  }
  DT_STATE[fieldId] = { year, month, day, hour, minute, ampm, withTime: !!opts.withTime };
  return `
    <div class="dt-popover-wrap">
      <div class="dt-field ${day?'':'placeholder'}" data-dt-open="${fieldId}" id="${fieldId}-display">
        <span class="dt-ico">📅</span><span class="dt-text">${day ? formatDtDisplay(fieldId) : 'Selecciona fecha'+(opts.withTime?' y hora':'')}</span>
      </div>
      <div class="dt-popover" id="${fieldId}-popover"></div>
    </div>`;
}

function formatDtDisplay(fieldId){
  const s = DT_STATE[fieldId];
  if(!s || !s.day) return '';
  const d = new Date(s.year, s.month, s.day);
  let txt = d.toLocaleDateString('es-MX', {day:'numeric', month:'long', year:'numeric'});
  if(s.withTime){
    const h = String(s.hour).padStart(2,'0');
    const m = String(s.minute).padStart(2,'0');
    txt += ` · ${h}:${m} ${s.ampm==='AM'?'a. m.':'p. m.'}`;
  }
  return txt;
}

function dtISO(fieldId){
  const s = DT_STATE[fieldId];
  if(!s || !s.day) return '';
  return `${s.year}-${String(s.month+1).padStart(2,'0')}-${String(s.day).padStart(2,'0')}`;
}
function dt24Hour(fieldId){
  const s = DT_STATE[fieldId];
  if(!s || !s.withTime) return '';
  let h = s.hour % 12;
  if(s.ampm === 'PM') h += 12;
  return `${String(h).padStart(2,'0')}:${String(s.minute).padStart(2,'0')}`;
}

function timeFieldHTML(fieldId, opts={}){
  return `<input type="time" id="${fieldId}" value="${opts.initialHora || '09:00'}" step="60">`;
}

function timeValue(fieldId){
  const input = document.getElementById(fieldId);
  return input ? input.value : '';
}

function setDtError(fieldId, msg){
  const display = document.getElementById(`${fieldId}-display`);
  const errEl = document.querySelector(`[data-error-for="${fieldId}"]`);
  if(display) display.style.borderColor = msg ? 'var(--rojo)' : '';
  if(errEl) errEl.textContent = msg || '';
}

function renderDtPopoverBody(fieldId){
  const s = DT_STATE[fieldId];
  const firstDay = new Date(s.year, s.month, 1).getDay();
  const daysInMonth = new Date(s.year, s.month+1, 0).getDate();
  const monthOptions = MONTHS.map((m,i)=>({value:i,label:m}));
  const yearOptions = [];
  for(let y=DT_MIN_YEAR; y<=DT_MAX_YEAR; y++) yearOptions.push({value:y,label:String(y)});

  const atMin = s.year===DT_MIN_YEAR && s.month===0;
  const atMax = s.year===DT_MAX_YEAR && s.month===11;

  let daysHTML = '';
  for(let i=0;i<firstDay;i++) daysHTML += `<div class="dt-day empty"></div>`;
  const today = new Date();
  for(let d=1; d<=daysInMonth; d++){
    const isToday = today.getFullYear()===s.year && today.getMonth()===s.month && today.getDate()===d;
    const isSelected = s.day === d;
    daysHTML += `<button type="button" class="dt-day ${isSelected?'selected':''} ${isToday?'today':''}" data-dt-day="${d}">${d}</button>`;
  }

  let timeHTML = '';
  if(s.withTime){
    const hourOpts = Array.from({length:12},(_,i)=>({value:i+1,label:String(i+1)}));
    const minOpts = Array.from({length:60},(_,m)=>({value:m,label:String(m).padStart(2,'0')}));
    const ampmOpts = [{value:'AM',label:'a. m.'},{value:'PM',label:'p. m.'}];
    timeHTML = `
      <div class="dt-time-row">
        ${dselHTML(`${fieldId}-hour`, hourOpts, s.hour)}
        ${dselHTML(`${fieldId}-min`, minOpts, s.minute)}
        ${dselHTML(`${fieldId}-ampm`, ampmOpts, s.ampm)}
      </div>`;
  }

  return `
    <div class="dt-popover-head">
      <button type="button" class="dt-nav-btn" data-dt-nav="-1" data-field="${fieldId}" ${atMin?'disabled':''}>‹</button>
      ${dselHTML(`${fieldId}-month`, monthOptions, s.month)}
      ${dselHTML(`${fieldId}-year`, yearOptions, s.year)}
      <button type="button" class="dt-nav-btn" data-dt-nav="1" data-field="${fieldId}" ${atMax?'disabled':''}>›</button>
    </div>
    <div class="dt-days-grid">
      ${WEEKDAYS.map(d=>`<div class="dt-dow">${d[0]}</div>`).join('')}
      ${daysHTML}
    </div>
    ${timeHTML}
    <div class="dt-popover-footer">
      <button type="button" class="btn btn-ghost btn-sm" data-dt-cancel="${fieldId}">Cancelar</button>
      <button type="button" class="btn btn-primary btn-sm" data-dt-accept="${fieldId}">Aceptar</button>
    </div>
  `;
}

function wireDtPopoverHandlers(fieldId){
  registerDsel(`${fieldId}-month`, (val)=>{
    DT_STATE[fieldId].month = Number(val);
    clampDtDay(fieldId);
    refreshDtPopover(fieldId);
  });
  registerDsel(`${fieldId}-year`, (val)=>{
    DT_STATE[fieldId].year = Number(val);
    clampDtDay(fieldId);
    refreshDtPopover(fieldId);
  });
  if(DT_STATE[fieldId].withTime){
    registerDsel(`${fieldId}-hour`, (val)=>{ DT_STATE[fieldId].hour = Number(val); });
    registerDsel(`${fieldId}-min`, (val)=>{ DT_STATE[fieldId].minute = Number(val); });
    registerDsel(`${fieldId}-ampm`, (val)=>{ DT_STATE[fieldId].ampm = val; });
  }
}

function clampDtDay(fieldId){
  const s = DT_STATE[fieldId];
  const daysInMonth = new Date(s.year, s.month+1, 0).getDate();
  if(s.day && s.day > daysInMonth) s.day = null;
}

function refreshDtPopover(fieldId){
  const pop = document.getElementById(`${fieldId}-popover`);
  if(!pop) return;
  pop.innerHTML = renderDtPopoverBody(fieldId);
  refreshIcons(pop);
  wireDtPopoverHandlers(fieldId);
}

function toggleDtPopover(fieldId){
  const pop = document.getElementById(`${fieldId}-popover`);
  if(!pop) return;
  const isOpen = pop.classList.contains('show');
  $$('.dt-popover.show').forEach(p=>p.classList.remove('show'));
  $$('.dsel.open').forEach(d=>d.classList.remove('open'));
  if(!isOpen){
    pop.innerHTML = renderDtPopoverBody(fieldId);
    refreshIcons(pop);
    wireDtPopoverHandlers(fieldId);
    pop.classList.add('show');
  }
}
function closeDtPopover(fieldId){
  const pop = document.getElementById(`${fieldId}-popover`);
  if(pop) pop.classList.remove('show');
}

document.addEventListener('click', (e)=>{
  if(e.target.closest('.dsel')) return;

  const openTrigger = e.target.closest('[data-dt-open]');
  if(openTrigger){ toggleDtPopover(openTrigger.dataset.dtOpen); return; }

  const dayBtn = e.target.closest('[data-dt-day]');
  if(dayBtn && dayBtn.closest('.dt-popover')){
    const pop = dayBtn.closest('.dt-popover');
    const fieldId = pop.id.replace('-popover','');
    DT_STATE[fieldId].day = Number(dayBtn.dataset.dtDay);
    refreshDtPopover(fieldId);
    return;
  }

  const navBtn = e.target.closest('[data-dt-nav]');
  if(navBtn){
    const fieldId = navBtn.dataset.field;
    const delta = Number(navBtn.dataset.dtNav);
    const s = DT_STATE[fieldId];
    let newMonth = s.month + delta, newYear = s.year;
    if(newMonth<0){ newMonth=11; newYear--; }
    if(newMonth>11){ newMonth=0; newYear++; }
    if(newYear < DT_MIN_YEAR || newYear > DT_MAX_YEAR) return;
    s.month = newMonth; s.year = newYear;
    clampDtDay(fieldId);
    refreshDtPopover(fieldId);
    return;
  }

  const cancelBtn = e.target.closest('[data-dt-cancel]');
  if(cancelBtn){ closeDtPopover(cancelBtn.dataset.dtCancel); return; }

  const acceptBtn = e.target.closest('[data-dt-accept]');
  if(acceptBtn){
    const fieldId = acceptBtn.dataset.dtAccept;
    if(!DT_STATE[fieldId].day){
      toast('error','Falta la fecha','Selecciona un día en el calendario.');
      return;
    }
    const display = document.getElementById(`${fieldId}-display`);
    display.classList.remove('placeholder');
    display.querySelector('.dt-text').textContent = formatDtDisplay(fieldId);
    setDtError(fieldId, '');
    closeDtPopover(fieldId);
    return;
  }

  if(!e.target.closest('.dt-popover-wrap')){
    $$('.dt-popover.show').forEach(p=>p.classList.remove('show'));
  }
});
