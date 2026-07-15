/* ============================================================
   DARK MODE
   ============================================================ */
function applyTheme(theme){
  document.documentElement.setAttribute('data-theme', theme === 'dark' ? 'dark' : 'light');
  try{ localStorage.setItem('daino-theme', theme); }catch(e){}
}
function getStoredTheme(){
  try{ return localStorage.getItem('daino-theme') || 'light'; }catch(e){ return 'light'; }
}
