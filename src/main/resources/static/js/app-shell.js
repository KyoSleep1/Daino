(() => {
  sessionStorage.removeItem("daino.login.pending-password");

  const sidebar = document.getElementById("sidebar");
  const overlay = document.getElementById("sidebar-overlay");
  const openButton = document.getElementById("menu-btn");
  const closeButton = document.getElementById("sidebar-close");
  const themeButton = document.getElementById("theme-toggle");

  const preferredTheme = () => {
    const saved = localStorage.getItem("daino-theme");
    if (saved === "light" || saved === "dark") {
      return saved;
    }
    return window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark"
        : "light";
  };
  const applyTheme = (theme) => {
    document.documentElement.dataset.theme = theme;
    themeButton?.setAttribute("aria-pressed", String(theme === "dark"));
    themeButton?.setAttribute("aria-label",
        theme === "dark" ? "Cambiar a tema claro" : "Cambiar a tema oscuro");
  };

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
  applyTheme(preferredTheme());
  themeButton?.addEventListener("click", () => {
    const theme = document.documentElement.dataset.theme === "dark" ? "light"
        : "dark";
    localStorage.setItem("daino-theme", theme);
    applyTheme(theme);
  });

  document.addEventListener("submit", (event) => {
    const message = event.target.dataset.confirm;
    if (message && !window.confirm(message)) {
      event.preventDefault();
    }
  });

  const dismissToast = (toast) => {
    if (toast.dataset.closing === "true") {
      return;
    }
    toast.dataset.closing = "true";
    toast.classList.add("hide");
    window.setTimeout(() => toast.remove(), 260);
  };

  document.querySelectorAll(".flash-stack .toast").forEach((toast, index) => {
    let timer = window.setTimeout(() => dismissToast(toast), 4800 + index * 300);
    toast.querySelector(".toast-close")?.addEventListener("click", () => dismissToast(toast));
    toast.addEventListener("mouseenter", () => window.clearTimeout(timer));
    toast.addEventListener("mouseleave", () => {
      timer = window.setTimeout(() => dismissToast(toast), 1800);
    });
    toast.addEventListener("focusin", () => window.clearTimeout(timer));
    toast.addEventListener("focusout", () => {
      timer = window.setTimeout(() => dismissToast(toast), 1800);
    });
  });
})();
