// "Peritaje" tab of a hearing: lists the expert requests of the case file and sends new ones to Peritos
// through /peritajes. The case file number comes from ?expediente= or from the hearing chosen in the agenda.
document.addEventListener("DOMContentLoaded", () => {
  const BASE = `${window.APP_CONTEXT || ""}/peritajes`;
  const rows = document.getElementById("peritajeRows");
  const count = document.getElementById("peritajeCount");
  const form = document.getElementById("peritajeForm");
  const modal = document.getElementById("peritajeModal");
  const specialty = document.getElementById("peritajeSpecialty");
  const expedienteField = document.getElementById("peritajeExpediente");
  const submit = document.getElementById("peritajeSubmit");
  const detail = document.getElementById("peritajeDetail");
  if (!rows || !form) return;

  const CASE_NUMBER = /^DE-\d{4}-\d{2}-\d{5}$/;
  let requests = [];

  function caseNumber() {
    const fromUrl = new URLSearchParams(window.location.search).get("expediente");
    if (fromUrl) return fromUrl.trim();
    try {
      const chosen = JSON.parse(sessionStorage.getItem("selectedHearing") || "null");
      return chosen && chosen.expediente ? String(chosen.expediente).trim() : "";
    } catch (e) {
      return "";
    }
  }

  function cell(text, strong) {
    const td = document.createElement("td");
    const el = document.createElement(strong ? "strong" : "span");
    el.textContent = text == null ? "" : text;
    td.append(el);
    return td;
  }

  function statusPill(request) {
    const td = document.createElement("td");
    const pill = document.createElement("span");
    const done = request.report != null;
    const failed = request.status === "NOT_SENT" || request.status === "SEND_ERROR";
    pill.textContent = `● ${done ? "Dictamen recibido" : request.statusLabel}`;
    pill.style.cssText = "display:inline-block; padding:4px 10px; border-radius:12px; font-size:12px; font-weight:600;"
      + (done ? "background:#e9f5ec; color:#2e7d32;" : failed ? "background:#fdecea; color:#b3261e;"
        : "background:#fff4e5; color:#8a5300;");
    if (failed && request.lastError) pill.title = request.lastError;
    td.append(pill);
    return td;
  }

  function render() {
    rows.replaceChildren();
    if (!requests.length) {
      const tr = document.createElement("tr");
      const td = cell("Este expediente no tiene peritajes solicitados.");
      td.colSpan = 5;
      tr.append(td);
      rows.append(tr);
    }
    requests.forEach((request, index) => {
      const tr = document.createElement("tr");
      const date = cell(request.date, true);
      const time = document.createElement("span");
      time.style.cssText = "display:block; font-size:12px; color:var(--muted);";
      time.textContent = request.time || "";
      date.append(time);
      const folio = cell(request.folio || "Sin folio todavía", true);
      const spec = document.createElement("span");
      spec.style.cssText = "display:block; font-size:12px; color:var(--muted);";
      spec.textContent = request.specialty;
      folio.append(spec);
      const actions = document.createElement("td");
      actions.style.textAlign = "right";
      const view = document.createElement("button");
      view.type = "button";
      view.className = "view-button";
      view.textContent = "Ver";
      view.addEventListener("click", () => showDetail(requests[index]));
      actions.append(view);
      tr.append(date, folio, cell(request.matter), statusPill(request), actions);
      rows.append(tr);
    });
    count.textContent = `Mostrando ${requests.length} ${requests.length === 1 ? "peritaje" : "peritajes"} de este expediente.`;
  }

  function block(title, text) {
    const wrap = document.createElement("div");
    wrap.style.marginBottom = "14px";
    const h = document.createElement("strong");
    h.style.display = "block";
    h.textContent = title;
    const p = document.createElement("p");
    p.style.cssText = "margin:4px 0 0; white-space:pre-wrap;";
    p.textContent = text || "—";
    wrap.append(h, p);
    return wrap;
  }

  function showDetail(request) {
    document.getElementById("peritajeDetailTitle").textContent = request.folio ? `Peritaje ${request.folio}` : "Peritaje";
    document.getElementById("peritajeDetailSubtitle").textContent =
      `${request.specialty} · solicitado por ${request.requestedBy} el ${request.date}`;
    const body = document.getElementById("peritajeDetailBody");
    body.replaceChildren(block("Estado", request.report ? "Dictamen recibido de Peritos" : request.statusLabel),
      block("Justificación", request.justification));
    if (request.lastError && !request.folio) {
      body.append(block("Último intento de envío", `${request.lastError}. Se reintenta solo cada 5 minutos.`));
    }
    if (request.report) {
      body.append(block("Dictamen emitido", request.report.issuedAt), block("Metodología", request.report.methodology),
        block("Respuestas", request.report.answers), block("Conclusión", request.report.conclusion));
    }
    detail.showModal();
  }

  function fillSpecialties(branches) {
    const current = specialty.value;
    specialty.replaceChildren(new Option("Seleccione una especialidad", ""));
    if (!branches.length) {
      const none = new Option("Peritos no respondió; intenta más tarde", "");
      none.disabled = true;
      specialty.append(none);
    }
    branches.forEach((branch) => {
      const group = document.createElement("optgroup");
      group.label = branch.name;
      branch.specialties.forEach((name) => group.append(new Option(name, name)));
      specialty.append(group);
    });
    specialty.value = current;
  }

  async function load() {
    const number = caseNumber();
    expedienteField.value = number;
    if (!CASE_NUMBER.test(number)) {
      requests = [];
      render();
      count.textContent = "Abre una audiencia de un expediente de Oficialía (DE-AAAA-JJ-NNNNN) para ver sus peritajes.";
      return;
    }
    try {
      const response = await fetch(`${BASE}?expediente=${encodeURIComponent(number)}`, { headers: { Accept: "application/json" } });
      if (response.status === 401) { window.location.href = `${window.APP_CONTEXT || ""}/login`; return; }
      const body = await response.json();
      if (!response.ok) throw new Error(body.message || "No se pudieron cargar los peritajes");
      requests = body.requests;
      fillSpecialties(body.specialties || []);
      render();
    } catch (e) {
      rows.replaceChildren();
      count.textContent = e.message;
    }
  }

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    form.querySelectorAll(".peritaje-error").forEach((el) => { el.textContent = ""; });
    submit.disabled = true;
    try {
      const response = await fetch(BASE, {
        method: "POST",
        headers: { Accept: "application/json", "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
        body: new URLSearchParams(new FormData(form))
      });
      const body = await response.json();
      if (response.status === 400) {
        Object.entries(body.errors || {}).forEach(([field, message]) => {
          const el = form.querySelector(`[data-error-for="${field}"]`);
          if (el) el.textContent = message;
        });
        return;
      }
      if (!response.ok) throw new Error(body.message || "No se pudo solicitar el peritaje");
      form.reset();
      modal.close();
      await load();
    } catch (e) {
      const el = form.querySelector('[data-error-for="caseNumber"]');
      if (el) el.textContent = e.message;
    } finally {
      submit.disabled = false;
    }
  });

  load();
});
