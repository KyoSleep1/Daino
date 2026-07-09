// Loads HTML partials first, then app scripts that depend on those DOM nodes.
const APP_SCRIPTS = [
  'js/data/config.js',
  'js/core/helpers.js',
  'js/data/mock-data.js',
  'js/data/api-client.js',
  'js/auth/auth.js',
  'js/core/shell.js',
  'js/core/render.js',
  'js/views/home.js',
  'js/views/teachers.js',
  'js/views/subjects.js',
  'js/views/calendar.js',
  'js/views/notifications.js',
  'js/views/users.js',
  'js/views/settings.js',
  'js/views/profile.js',
  'js/views/status.js',
  'js/ui/modal.js',
  'js/ui/select.js',
  'js/ui/date-time-picker.js',
  'js/core/actions.js',
  'js/ui/search.js',
  'js/ui/theme.js',
  'js/app.js',
];

async function loadHtmlPartials(){
  const hosts = Array.from(document.querySelectorAll('[data-include]'));
  await Promise.all(hosts.map(async (host)=>{
    const partialPath = host.dataset.include;
    const res = await fetch(partialPath);
    if(!res.ok) throw new Error(`Unable to load ${partialPath}`);
    host.outerHTML = await res.text();
  }));
}

function loadScript(src){
  return new Promise((resolve, reject)=>{
    const script = document.createElement('script');
    script.src = src;
    script.async = false;
    script.onload = resolve;
    script.onerror = ()=> reject(new Error(`Unable to load ${src}`));
    document.body.appendChild(script);
  });
}

function renderBootError(error){
  document.body.innerHTML = `
    <main style="font-family:Arial,sans-serif;max-width:680px;margin:64px auto;padding:24px;line-height:1.5;">
      <h1 style="color:#0A2D63;">DAINO could not start</h1>
      <p>The frontend is split into HTML partials, so it must be opened through a local web server.</p>
      <pre style="white-space:pre-wrap;background:#f4f6f8;padding:12px;border-radius:8px;">${error.message}</pre>
    </main>
  `;
}

(async function bootPage(){
  try{
    await loadHtmlPartials();
    for(const src of APP_SCRIPTS){
      await loadScript(src);
      if(src === 'js/data/api-client.js') await initializeDainoData();
    }
  }catch(error){
    renderBootError(error);
  }
})();
