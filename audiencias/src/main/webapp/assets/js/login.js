"use strict";

function togglePassword() {
  const input = document.getElementById("password");
  const iconOpen = document.getElementById("iconEyeOpen");
  const iconClosed = document.getElementById("iconEyeClosed");
  const toggleBtn = document.getElementById("btnTogglePassword");

  if (!input || !iconOpen || !iconClosed) return;

  const show = input.type === "password";
  input.type = show ? "text" : "password";
  iconOpen.classList.toggle("d-none", show);
  iconClosed.classList.toggle("d-none", !show);
  if (toggleBtn) {
    toggleBtn.setAttribute("aria-pressed", String(show));
  }
}

document.addEventListener("DOMContentLoaded", () => {
  const form = document.querySelector("form");

  // Evita enviar el formulario dos veces mientras se verifica el hash de la contraseña
  if (form) {
    form.addEventListener("submit", () => {
      const submit = form.querySelector('[type="submit"]');
      if (submit) submit.disabled = true;
    });
  }
});

window.addEventListener("pageshow", (event) => {
  if (event.persisted) {
    window.location.reload();
  }
});
