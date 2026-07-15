(() => {
  const sidebar = document.getElementById("sidebar");
  const overlay = document.getElementById("sidebar-overlay");
  const openButton = document.getElementById("menu-btn");
  const closeButton = document.getElementById("sidebar-close");

  const close = () => {
    sidebar?.classList.remove("open");
    overlay?.classList.remove("show");
  };

  openButton?.addEventListener("click", () => {
    sidebar?.classList.add("open");
    overlay?.classList.add("show");
  });
  closeButton?.addEventListener("click", close);
  overlay?.addEventListener("click", close);
})();
