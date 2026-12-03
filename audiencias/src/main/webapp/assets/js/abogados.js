"use strict";

(() => {
  if (window.__abogadosInitialized) return;
  window.__abogadosInitialized = true;

  document.addEventListener("DOMContentLoaded", init);

  const PAGE_SIZE = 4;

  class ApiError extends Error {
    constructor(message, status) {
      super(message);
      this.status = status;
    }
  }

  function init() {
    const ctx = document.body.dataset.ctx || "";
    const BASE_URL = `${ctx}/abogados`;
    const LOGIN_URL = `${ctx}/login`;
    const csrfToken = document.querySelector('meta[name="csrf-token"]')?.content || "";

    const $ = (id) => document.getElementById(id);

    const rows = $("abogadosRows");
    const pagination = $("pagination");
    const summary = $("paginationSummary");
    const modalRegistrar = $("modalRegistrarAbogado");
    const modalEditar = $("modalEditarAbogado");

    let currentPage = 1;
    let searchQuery = "";
    let activeMateria = "";
    let loadSequence = 0;
    let busy = false;

    let abogadosData = [];
    let desksList = [];

    async function fetchJson(url, options = {}) {
      const res = await fetch(url, {
        credentials: "same-origin",
        ...options,
        headers: { Accept: "application/json", ...(options.headers || {}) }
      });

      if (res.status === 401) {
        window.location.assign(LOGIN_URL);
        throw new ApiError("Sesión no iniciada.", 401);
      }

      const isJson = (res.headers.get("Content-Type") || "").includes("application/json");
      const body = isJson ? await res.json() : null;

      if (!res.ok) {
        throw new ApiError(body?.message || `Error del servidor (${res.status}).`, res.status);
      }
      return body;
    }

    function post(params) {
      return fetchJson(BASE_URL, {
        method: "POST",
        headers: { "X-CSRF-Token": csrfToken },
        body: new URLSearchParams(params)
      });
    }

    function showError(err, fallback = "No se pudo completar la operación.") {
      if (err instanceof ApiError && err.status === 401) return;
      console.error(err);
      alert(err instanceof Error && err.message ? err.message : fallback);
    }

    async function loadDesks() {
      try {
        const json = await fetchJson(`${BASE_URL}?action=desks`);
        desksList = Array.isArray(json) ? json : [];
      } catch (err) {
        console.error("Error cargando mesas:", err);
        desksList = [];
      }
    }

    function populateDeskSelect(select, currentLawyerId) {
      select.replaceChildren(new Option("Sin asignar", ""));
      desksList.forEach((desk) => {
        const takenByOther = desk.userId != null && desk.userId !== currentLawyerId;
        const label = takenByOther
          ? `${desk.deskName} (${desk.matter} - ocupada)`
          : `${desk.deskName} (${desk.matter})`;
        const opt = new Option(label, String(desk.id));
        opt.disabled = takenByOther;
        select.append(opt);
      });
    }

    async function loadAbogados() {
      const sequence = ++loadSequence;
      const params = new URLSearchParams({
        action: "list",
        search: searchQuery.trim(),
        matter: activeMateria
      });

      try {
        const data = await fetchJson(`${BASE_URL}?${params}`);
        if (sequence !== loadSequence) return;
        abogadosData = Array.isArray(data) ? data : [];
        currentPage = 1;
        renderRows();
      } catch (err) {
        if (sequence !== loadSequence) return;
        console.error(err);
        rows.replaceChildren(messageRow("Error al cargar los abogados de audiencia"));
        summary.textContent = "";
        pagination.replaceChildren();
      }
    }

    function messageRow(text) {
      const tr = document.createElement("tr");
      const td = document.createElement("td");
      td.colSpan = 5;
      td.style.textAlign = "center";
      td.style.padding = "20px";
      td.textContent = text;
      tr.append(td);
      return tr;
    }

    function setBadge(badge, active) {
      badge.className = active ? "badge-status active" : "badge-status inactive";
      badge.textContent = active ? "Activo" : "Inactivo";
    }

    function renderRows() {
      rows.replaceChildren();

      const total = abogadosData.length;
      const startIndex = (currentPage - 1) * PAGE_SIZE;
      const pageItems = abogadosData.slice(startIndex, startIndex + PAGE_SIZE);

      pageItems.forEach((item) => rows.append(buildRow(item)));
      if (pageItems.length === 0) {
        rows.append(messageRow("No hay abogados de audiencia registrados"));
      }

      const start = total ? startIndex + 1 : 0;
      const end = Math.min(startIndex + PAGE_SIZE, total);
      summary.textContent = `Mostrando ${start}–${end} de ${total}`;
      renderPagination(total);
    }

    function buildRow(item) {
      const row = document.createElement("tr");

      const tdNombre = document.createElement("td");
      const nameWrap = document.createElement("div");
      const nameSpan = document.createElement("span");
      nameSpan.textContent = item.fullName;
      nameSpan.style.fontWeight = "650";
      nameSpan.style.display = "block";

      const mailSpan = document.createElement("small");
      mailSpan.textContent = item.email;
      mailSpan.style.color = "#6b7280";
      mailSpan.style.fontSize = "0.8rem";

      nameWrap.append(nameSpan, mailSpan);
      tdNombre.append(nameWrap);

      const tdAcreditacion = document.createElement("td");
      tdAcreditacion.textContent = item.professionalLicense || "—";

      const tdMateria = document.createElement("td");
      tdMateria.textContent = item.matter || "—";

      const tdEstado = document.createElement("td");
      const badge = document.createElement("span");
      setBadge(badge, item.active);
      tdEstado.append(badge);

      const switchInput = document.createElement("input");
      switchInput.type = "checkbox";
      switchInput.checked = Boolean(item.active);
      switchInput.setAttribute("aria-label", `Activar o desactivar ${item.fullName}`);
      switchInput.addEventListener("change", async () => {
        const nextActive = switchInput.checked;
        switchInput.disabled = true;
        try {
          await post({ action: "toggle", id: String(item.id), active: String(nextActive) });
          item.active = nextActive;
          setBadge(badge, nextActive);
        } catch (err) {
          switchInput.checked = !nextActive;
          showError(err);
        } finally {
          switchInput.disabled = false;
        }
      });

      const switchLabel = document.createElement("label");
      switchLabel.className = "switch-toggle";
      const switchSlider = document.createElement("span");
      switchSlider.className = "slider";
      switchLabel.append(switchInput, switchSlider);

      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "btn-icon-action";
      editBtn.setAttribute("aria-label", `Editar ${item.fullName}`);
      editBtn.innerHTML = '<svg viewBox="0 0 20 20" fill="none" width="16" height="16" aria-hidden="true"><path d="M13.5 3.5l3 3L6.5 16.5H3.5v-3L13.5 3.5z" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>';
      editBtn.addEventListener("click", () => openEditModal(item));

      const actionsWrap = document.createElement("div");
      actionsWrap.className = "table-actions-cell";
      actionsWrap.append(switchLabel, editBtn);

      const tdAcciones = document.createElement("td");
      tdAcciones.style.textAlign = "right";
      tdAcciones.append(actionsWrap);

      row.append(tdNombre, tdAcreditacion, tdMateria, tdEstado, tdAcciones);
      return row;
    }

    function pageButton(text, className, disabled, onClick) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = className;
      btn.textContent = text;
      btn.disabled = disabled;
      btn.addEventListener("click", onClick);
      return btn;
    }

    function renderPagination(total) {
      pagination.replaceChildren();
      const pages = Math.ceil(total / PAGE_SIZE);
      if (!pages) return;

      const goTo = (page) => {
        if (page >= 1 && page <= pages && page !== currentPage) {
          currentPage = page;
          renderRows();
        }
      };

      pagination.append(pageButton("<", "page-button arrow", currentPage === 1, () => goTo(currentPage - 1)));

      const visiblePages = new Set([1, currentPage, Math.min(pages, currentPage + 1), pages]);
      let previous = 0;
      for (const page of [...visiblePages].sort((a, b) => a - b)) {
        if (page - previous > 1) {
          const ellipsis = document.createElement("span");
          ellipsis.className = "ellipsis";
          ellipsis.textContent = "..";
          pagination.append(ellipsis);
        }
        const btn = pageButton(String(page), `page-button${page === currentPage ? " current" : ""}`, false,
          () => goTo(page));
        if (page === currentPage) btn.setAttribute("aria-current", "page");
        pagination.append(btn);
        previous = page;
      }

      pagination.append(pageButton(">", "page-button arrow", currentPage === pages, () => goTo(currentPage + 1)));
    }

    $("btnRegisterAbogado").addEventListener("click", () => {
      $("formRegistrarAbogado").reset();
      populateDeskSelect($("regMesa"), null);
      modalRegistrar.showModal();
    });

    $("btnCancelReg").addEventListener("click", () => modalRegistrar.close());
    $("btnCancelEdit").addEventListener("click", () => modalEditar.close());

    [modalRegistrar, modalEditar].forEach((modal) => {
      modal.addEventListener("click", (e) => {
        if (e.target === modal) modal.close();
      });
    });

    function openEditModal(item) {
      $("editAbogadoId").value = item.id;
      $("editNombre").value = item.fullName || "";
      $("editCorreo").value = item.email || "";
      $("editAcreditacion").value = item.professionalLicense || "";
      $("editMateria").value = item.matter || "Familiar";

      const mesaSelect = $("editMesa");
      populateDeskSelect(mesaSelect, item.id);
      mesaSelect.value = item.deskId != null ? String(item.deskId) : "";

      $("editEstado").checked = Boolean(item.active);
      modalEditar.showModal();
    }

    async function submitAbogado(form, modal, buildParams) {
      if (busy) return;
      const submitBtn = form.querySelector('[type="submit"]');
      busy = true;
      submitBtn.disabled = true;
      try {
        await post(buildParams());
        modal.close();
        await Promise.all([loadAbogados(), loadDesks()]);
      } catch (err) {
        showError(err);
      } finally {
        busy = false;
        submitBtn.disabled = false;
      }
    }

    $("formRegistrarAbogado").addEventListener("submit", (e) => {
      e.preventDefault();
      submitAbogado($("formRegistrarAbogado"), modalRegistrar, () => ({
        action: "create",
        fullName: $("regNombre").value.trim(),
        email: $("regCorreo").value.trim(),
        professionalLicense: $("regAcreditacion").value.trim(),
        matter: $("regMateria").value,
        deskId: $("regMesa").value,
        active: String($("regEstado").checked)
      }));
    });

    $("formEditarAbogado").addEventListener("submit", (e) => {
      e.preventDefault();
      submitAbogado($("formEditarAbogado"), modalEditar, () => ({
        action: "update",
        id: $("editAbogadoId").value,
        fullName: $("editNombre").value.trim(),
        email: $("editCorreo").value.trim(),
        professionalLicense: $("editAcreditacion").value.trim(),
        matter: $("editMateria").value,
        deskId: $("editMesa").value,
        active: String($("editEstado").checked)
      }));
    });

    $("abogadosFilters").addEventListener("submit", (e) => {
      e.preventDefault();
      searchQuery = $("nombreSearch").value;
      activeMateria = $("materiaFilter").value;
      loadAbogados();
    });

    $("btnResetFilters").addEventListener("click", () => {
      $("nombreSearch").value = "";
      $("materiaFilter").value = "";
      searchQuery = "";
      activeMateria = "";
      loadAbogados();
    });

    loadDesks().then(loadAbogados);
  }
})();
