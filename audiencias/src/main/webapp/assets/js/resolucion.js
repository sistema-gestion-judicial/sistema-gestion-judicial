// "Cerrar expediente" of the Resolución tab: uploads the final consolidated PDF if selected,
// closes the case file, tells Oficialía (DFR 3.6), and refreshes the workspace.
(function () {
  const button = document.getElementById("resolucionClose");
  const message = document.getElementById("resolucionMessage");
  if (!button || !message) return;

  const base = window.APP_CONTEXT || "";

  function caseNumber() {
    const fromUrl = new URLSearchParams(window.location.search).get("expediente");
    if (fromUrl) return fromUrl.trim();
    try {
      const selected = JSON.parse(sessionStorage.getItem("selectedHearing") || "null");
      return selected && selected.expediente ? String(selected.expediente).trim() : null;
    } catch (e) {
      return null;
    }
  }

  function show(text, ok) {
    message.textContent = text;
    message.style.color = ok ? "#2e7d32" : "#b3261e";
  }

  button.addEventListener("click", async () => {
    const number = caseNumber();
    if (!number) {
      show("Abre el expediente desde su audiencia para poder cerrarlo.", false);
      return;
    }
    button.disabled = true;
    try {
      if (window.audienciasWorkspace && typeof window.audienciasWorkspace.uploadCompiledFinalIfSelected === "function") {
        await window.audienciasWorkspace.uploadCompiledFinalIfSelected();
      }
      const response = await fetch(base + "/resoluciones", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: new URLSearchParams({ expediente: number })
      });
      const body = await response.json().catch(() => ({}));
      show(body.message || "No se pudo cerrar el expediente.", response.ok);
      if (response.ok && window.audienciasWorkspace && typeof window.audienciasWorkspace.reload === "function") {
        await window.audienciasWorkspace.reload();
      } else if (!response.ok) {
        button.disabled = false;
      }
    } catch (e) {
      show(e && e.message ? e.message : "No hubo conexión con el servidor. Intenta de nuevo.", false);
      button.disabled = false;
    }
  });
})();
