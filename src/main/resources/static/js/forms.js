(() => {
  const storagePrefix = "daino.form.";

  const formHasErrors = (form) => Boolean(
      form.querySelector(".field-error:not(:empty), .form-errors, .auth-message.error"));

  const valuesFrom = (form) => {
    const values = {};
    form.querySelectorAll("input[name], select[name], textarea[name]").forEach((field) => {
      if (field.name === "_csrf" || field.type === "file") {
        return;
      }
      if (field.type === "radio") {
        if (field.checked) {
          values[field.name] = field.value;
        } else if (!(field.name in values)) {
          values[field.name] = null;
        }
        return;
      }
      values[field.name] = field.type === "checkbox" ? field.checked : field.value;
    });
    return values;
  };

  const restoreValues = (form, values) => {
    Object.entries(values).forEach(([name, value]) => {
      form.querySelectorAll(`[name="${CSS.escape(name)}"]`).forEach((field) => {
        if (field.type === "radio") {
          field.checked = value !== null && field.value === String(value);
        } else if (field.type === "checkbox") {
          field.checked = Boolean(value);
        } else {
          field.value = String(value ?? "");
        }
      });
    });
  };

  const persistentForms = [...document.querySelectorAll("[data-persist-form]")];
  const activeKeys = new Set();
  persistentForms.forEach((form) => {
    const key = storagePrefix + form.dataset.persistForm;
    activeKeys.add(key);
    try {
      if (formHasErrors(form)) {
        const stored = sessionStorage.getItem(key);
        if (stored) {
          restoreValues(form, JSON.parse(stored));
        }
      } else {
        sessionStorage.removeItem(key);
      }
    } catch (_ignored) {
      // El formulario sigue funcionando cuando el almacenamiento no está disponible.
    }
    form.addEventListener("submit", () => {
      try {
        sessionStorage.setItem(key, JSON.stringify(valuesFrom(form)));
      } catch (_ignored) {
        // El envío normal al servidor no depende del almacenamiento temporal.
      }
    });
  });

  try {
    for (let index = sessionStorage.length - 1; index >= 0; index -= 1) {
      const key = sessionStorage.key(index);
      if (key?.startsWith(storagePrefix) && !activeKeys.has(key)) {
        sessionStorage.removeItem(key);
      }
    }
  } catch (_ignored) {
    // No hay nada que limpiar si el navegador bloquea el almacenamiento.
  }

  document.querySelectorAll('input[type="password"]').forEach((input, index) => {
    if (input.closest(".pass-wrap")) {
      return;
    }
    if (!input.id) {
      input.id = `password-${index + 1}`;
    }
    const wrapper = document.createElement("div");
    wrapper.className = "pass-wrap";
    input.parentNode.insertBefore(wrapper, input);
    wrapper.appendChild(input);
    const toggle = document.createElement("button");
    toggle.className = "pass-toggle";
    toggle.type = "button";
    toggle.setAttribute("aria-controls", input.id);
    toggle.setAttribute("aria-label", "Mostrar contraseña");
    toggle.innerHTML = '<svg aria-hidden="true" class="app-icon"><use href="#icon-eye"></use></svg>';
    toggle.addEventListener("click", () => {
      const showing = input.type === "text";
      input.type = showing ? "password" : "text";
      toggle.setAttribute("aria-label", showing ? "Mostrar contraseña" : "Ocultar contraseña");
      toggle.querySelector("use").setAttribute("href", showing ? "#icon-eye" : "#icon-eye-off");
      input.focus();
    });
    wrapper.appendChild(toggle);
  });

  const closePickers = (except) => {
    document.querySelectorAll(".dt-popover:not([hidden])").forEach((popover) => {
      if (popover !== except) {
        popover.hidden = true;
        popover.previousElementSibling?.setAttribute("aria-expanded", "false");
      }
    });
  };

  const icon = (id) =>
    `<svg aria-hidden="true" class="app-icon"><use href="#icon-${id}"></use></svg>`;

  const dateParts = (value) => {
    const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value || "");
    return match ? new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3])) : null;
  };

  const dateValue = (date) => [date.getFullYear(), String(date.getMonth() + 1).padStart(2, "0"),
    String(date.getDate()).padStart(2, "0")].join("-");

  const dateLabel = (value) => {
    const date = dateParts(value);
    return date ? new Intl.DateTimeFormat("es-MX", {
      weekday: "long", day: "numeric", month: "long", year: "numeric"
    }).format(date) : "Selecciona una fecha";
  };

  document.querySelectorAll('input[data-date-picker], input[type="date"]').forEach((input, index) => {
    const initialType = input.type;
    input.type = "hidden";
    input.dataset.originalType = initialType;
    const wrapper = document.createElement("div");
    wrapper.className = "dt-popover-wrap";
    const trigger = document.createElement("button");
    trigger.type = "button";
    trigger.className = "dt-field";
    trigger.id = `date-trigger-${index + 1}`;
    trigger.setAttribute("aria-haspopup", "dialog");
    trigger.setAttribute("aria-expanded", "false");
    trigger.innerHTML = `<span></span>${icon("calendar")}`;
    const popover = document.createElement("div");
    popover.className = "dt-popover";
    popover.hidden = true;
    popover.setAttribute("role", "dialog");
    popover.setAttribute("aria-label", "Elegir fecha");
    wrapper.append(trigger, popover);
    input.insertAdjacentElement("afterend", wrapper);

    let shownMonth = dateParts(input.value) || new Date();
    shownMonth = new Date(shownMonth.getFullYear(), shownMonth.getMonth(), 1);

    const updateTrigger = () => {
      trigger.querySelector("span").textContent = dateLabel(input.value);
      trigger.classList.toggle("placeholder", !input.value);
    };

    const render = () => {
      const monthTitle = new Intl.DateTimeFormat("es-MX", {
        month: "long", year: "numeric"
      }).format(shownMonth);
      const firstOffset = (shownMonth.getDay() + 6) % 7;
      const days = new Date(shownMonth.getFullYear(), shownMonth.getMonth() + 1, 0).getDate();
      const selected = dateParts(input.value);
      const today = new Date();
      popover.innerHTML = `
        <div class="dt-popover-head">
          <button class="dt-nav-btn" type="button" data-date-nav="-1" aria-label="Mes anterior">←</button>
          <strong>${monthTitle.charAt(0).toUpperCase() + monthTitle.slice(1)}</strong>
          <button class="dt-nav-btn" type="button" data-date-nav="1" aria-label="Mes siguiente">→</button>
        </div>
        <div class="dt-days-grid" aria-hidden="true">
          ${["Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"].map((day) => `<span class="dt-dow">${day}</span>`).join("")}
        </div>
        <div class="dt-days-grid" role="grid"></div>
        <div class="dt-popover-footer"><button class="btn btn-ghost btn-sm" type="button" data-date-today>Hoy</button></div>`;
      const grid = popover.querySelector('[role="grid"]');
      for (let empty = 0; empty < firstOffset; empty += 1) {
        grid.insertAdjacentHTML("beforeend", '<span class="dt-day empty"></span>');
      }
      for (let day = 1; day <= days; day += 1) {
        const date = new Date(shownMonth.getFullYear(), shownMonth.getMonth(), day);
        const button = document.createElement("button");
        button.type = "button";
        button.className = "dt-day";
        button.textContent = String(day);
        button.dataset.dateValue = dateValue(date);
        button.setAttribute("aria-label", dateLabel(button.dataset.dateValue));
        button.classList.toggle("selected", selected && dateValue(selected) === button.dataset.dateValue);
        button.classList.toggle("today", dateValue(today) === button.dataset.dateValue);
        grid.appendChild(button);
      }
      popover.querySelectorAll("[data-date-nav]").forEach((button) => button.addEventListener("click", () => {
        shownMonth = new Date(shownMonth.getFullYear(), shownMonth.getMonth()
            + Number(button.dataset.dateNav), 1);
        render();
      }));
      popover.querySelector("[data-date-today]").addEventListener("click", () => {
        input.value = dateValue(new Date());
        input.dispatchEvent(new Event("change", {bubbles: true}));
        updateTrigger();
        popover.hidden = true;
        trigger.setAttribute("aria-expanded", "false");
      });
      grid.querySelectorAll("button").forEach((button) => button.addEventListener("click", () => {
        input.value = button.dataset.dateValue;
        input.dispatchEvent(new Event("change", {bubbles: true}));
        updateTrigger();
        popover.hidden = true;
        trigger.setAttribute("aria-expanded", "false");
      }));
    };

    trigger.addEventListener("click", () => {
      const opening = popover.hidden;
      closePickers(opening ? popover : null);
      popover.hidden = !opening;
      trigger.setAttribute("aria-expanded", String(opening));
      if (opening) {
        render();
      }
    });
    updateTrigger();
  });

  document.querySelectorAll('input[data-time-picker], input[type="time"]').forEach((input, index) => {
    input.type = "hidden";
    const wrapper = document.createElement("div");
    wrapper.className = "dt-popover-wrap";
    const trigger = document.createElement("button");
    trigger.type = "button";
    trigger.className = "dt-field";
    trigger.id = `time-trigger-${index + 1}`;
    trigger.setAttribute("aria-haspopup", "dialog");
    trigger.setAttribute("aria-expanded", "false");
    trigger.innerHTML = `<span></span>${icon("clock")}`;
    const popover = document.createElement("div");
    popover.className = "dt-popover dt-time-popover";
    popover.hidden = true;
    popover.setAttribute("role", "dialog");
    popover.setAttribute("aria-label", "Elegir hora");
    wrapper.append(trigger, popover);
    input.insertAdjacentElement("afterend", wrapper);

    const updateTrigger = () => {
      trigger.querySelector("span").textContent = input.value || "Selecciona una hora";
      trigger.classList.toggle("placeholder", !input.value);
    };
    const render = () => {
      const [currentHour = "08", currentMinute = "00"] = (input.value || "08:00").split(":");
      popover.innerHTML = `
        <strong class="dt-time-title">Selecciona la hora</strong>
        <div class="dt-time-row">
          <label>Hora<select data-hour>${Array.from({length: 24}, (_, hour) => {
            const value = String(hour).padStart(2, "0");
            return `<option value="${value}"${value === currentHour ? " selected" : ""}>${value}</option>`;
          }).join("")}</select></label>
          <span aria-hidden="true">:</span>
          <label>Minutos<select data-minute>${Array.from({length: 60}, (_, minute) => {
            const value = String(minute).padStart(2, "0");
            return `<option value="${value}"${value === currentMinute ? " selected" : ""}>${value}</option>`;
          }).join("")}</select></label>
        </div>
        <div class="dt-popover-footer">
          <button class="btn btn-ghost btn-sm" type="button" data-time-cancel>Cancelar</button>
          <button class="btn btn-primary btn-sm" type="button" data-time-apply>Aplicar</button>
        </div>`;
      popover.querySelector("[data-time-cancel]").addEventListener("click", () => {
        popover.hidden = true;
        trigger.setAttribute("aria-expanded", "false");
      });
      popover.querySelector("[data-time-apply]").addEventListener("click", () => {
        input.value = `${popover.querySelector("[data-hour]").value}:${popover.querySelector("[data-minute]").value}`;
        input.dispatchEvent(new Event("change", {bubbles: true}));
        updateTrigger();
        popover.hidden = true;
        trigger.setAttribute("aria-expanded", "false");
      });
    };
    trigger.addEventListener("click", () => {
      const opening = popover.hidden;
      closePickers(opening ? popover : null);
      popover.hidden = !opening;
      trigger.setAttribute("aria-expanded", String(opening));
      if (opening) {
        render();
      }
    });
    updateTrigger();
  });

  document.addEventListener("click", (event) => {
    if (!event.target.closest(".dt-popover-wrap")) {
      closePickers();
    }
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
      closePickers();
    }
  });

  document.querySelectorAll("[data-recipient-form]").forEach((form) => {
    const target = form.querySelector('[name="targetType"]');
    const update = () => {
      form.querySelectorAll("[data-target-field]").forEach((field) => {
        const visible = field.dataset.targetField === target.value;
        field.hidden = !visible;
        field.querySelectorAll("input, select, textarea").forEach((control) => {
          control.disabled = !visible;
        });
      });
    };
    target?.addEventListener("change", update);
    update();
  });
})();
