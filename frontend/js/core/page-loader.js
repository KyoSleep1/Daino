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
const APP_ASSET_VERSION = '20260710-cors-pagination-1';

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
    script.src = `${src}?v=${APP_ASSET_VERSION}`;
    script.async = false;
    script.onload = resolve;
    script.onerror = ()=> reject(new Error(`Unable to load ${src}`));
    document.body.appendChild(script);
  });
}

function classifyBootError(error){
  const message = String(error?.message || 'Unknown startup error');
  const isPartialLoadError = message.startsWith('Unable to load partials/');
  const isScriptLoadError = message.startsWith('Unable to load js/');
  const isNetworkFetchError = message === 'Failed to fetch';

  if(isPartialLoadError || isScriptLoadError){
    return {
      title: 'Daino no pudo cargar los archivos del frontend',
      description: 'The app started, but one or more static files could not be loaded from this server. Check that your deployed web root contains index.html, css/, js/, partials/, and assets/.',
      detailsLabel: 'Missing or unreachable file',
      message,
    };
  }

  if(isNetworkFetchError){
    return {
      title: 'Daino no pudo conectarse a la API',
      description: 'The frontend loaded, but a network request failed during startup. This usually means the API domain is unreachable, DNS is still propagating, or the backend is not responding.',
      detailsLabel: 'Network error',
      message,
    };
  }

  return {
    title: 'Daino no pudo terminar de iniciar',
    description: 'The frontend loaded, but startup failed while initializing the app. Review the error below and confirm that the API and static files are both configured correctly.',
    detailsLabel: 'Startup error',
    message,
  };
}

function renderBootError(error){
  const bootError = classifyBootError(error);
  document.body.innerHTML = `
    <main style="font-family:Arial,sans-serif;max-width:680px;margin:64px auto;padding:24px;line-height:1.5;">
      <h1 style="color:#0A2D63;">${bootError.title}</h1>
      <p>${bootError.description}</p>
      <pre style="white-space:pre-wrap;background:#f4f6f8;padding:12px;border-radius:8px;"><strong>${bootError.detailsLabel}:</strong> ${bootError.message}</pre>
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
    await restorePersistedSession();
  }catch(error){
    renderBootError(error);
  }
})();
