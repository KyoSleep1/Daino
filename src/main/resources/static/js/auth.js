(() => {
  const loginForm = document.querySelector("[data-login-form]");
  const passwordInput = document.getElementById("password");
  if (!loginForm || !passwordInput) {
    return;
  }

  const storageKey = "daino.login.pending-password";
  const failedLogin = new URLSearchParams(window.location.search).has("error");

  try {
    if (failedLogin) {
      const pendingPassword = sessionStorage.getItem(storageKey);
      if (pendingPassword !== null) {
        passwordInput.value = pendingPassword;
        passwordInput.focus();
        passwordInput.setSelectionRange(pendingPassword.length, pendingPassword.length);
      }
    }
    sessionStorage.removeItem(storageKey);
  } catch (_ignored) {
    // Login remains fully functional when browser storage is unavailable.
  }

  loginForm.addEventListener("submit", () => {
    try {
      sessionStorage.setItem(storageKey, passwordInput.value);
    } catch (_ignored) {
      // The server-side login flow does not depend on browser storage.
    }
  });
})();
