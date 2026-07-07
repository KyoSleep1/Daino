const apiBase = window.location.protocol === "file:" ? "http://localhost:8080" : "";

const checks = [
  {
    cardId: "backend-card",
    path: "/api/system/health",
    success: "Backend Spring Boot disponible.",
    failure: "No se pudo contactar el backend."
  },
  {
    cardId: "database-card",
    path: "/api/system/database",
    success: "Consulta SELECT 1 ejecutada correctamente.",
    failure: "MySQL no respondio la consulta de prueba."
  }
];

document.querySelector("#api-base-label").textContent = apiBase || "mismo origen";
document.querySelector("#refresh-status").addEventListener("click", refreshStatus);

refreshStatus();

async function refreshStatus() {
  await Promise.all(checks.map(runCheck));
}

async function runCheck(check) {
  const card = document.querySelector(`#${check.cardId}`);
  const dot = card.querySelector(".status-dot");
  const text = card.querySelector("[data-status-text]");

  setState(dot, text, "pending", "Verificando...");

  try {
    const response = await fetch(`${apiBase}${check.path}`, {
      headers: { Accept: "application/json" }
    });

    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }

    setState(dot, text, "ok", check.success);
  } catch (error) {
    setState(dot, text, "error", `${check.failure} ${error.message}`);
  }
}

function setState(dot, text, state, message) {
  dot.classList.remove("ok", "error", "pending");
  dot.classList.add(state);
  text.textContent = message;
}
