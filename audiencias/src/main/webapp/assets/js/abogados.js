document.addEventListener("DOMContentLoaded", () => {
  const pageSize = 4;
  let currentPage = 1;
  let searchQuery = "";
  let activeMateria = "";

  const rows = document.getElementById("abogadosRows");
  const pagination = document.getElementById("pagination");
  const summary = document.getElementById("paginationSummary");

  const modalRegistrar = document.getElementById("modalRegistrarAbogado");
  const modalEditar = document.getElementById("modalEditarAbogado");

  // The lawyers and desks of the court of the administrator, from /abogados
  let abogadosData = [];
  let desksData = [];
  const ctx = window.APP_CONTEXT || "";
  const csrfToken = document.querySelector('meta[name="csrf-token"]')?.content || "";

  function notice(text, isError) {
    let box = document.getElementById("lawyerNotice");
    if (!box) {
      box = document.createElement("div");
      box.id = "lawyerNotice";
      box.setAttribute("role", "status");
      box.style.cssText = "margin:12px 0;padding:12px 14px;border-radius:8px;";
      const table = rows.closest("table");
      (table && table.parentElement ? table.parentElement : rows.parentElement).prepend(box);
    }
    box.style.background = isError ? "#fdecea" : "#e8f4ea";
    box.style.color = isError ? "#8a1c1c" : "#1d5b2c";
    box.replaceChildren();
    if (text instanceof Node) box.append(text); else box.textContent = text;
  }

  async function post(params) {
    const response = await fetch(`${ctx}/abogados`, {
      method: "POST", credentials: "same-origin",
      headers: { "Content-Type": "application/x-www-form-urlencoded", "X-CSRF-Token": csrfToken },
      body: new URLSearchParams(params)
    });
    const body = await response.json().catch(() => ({}));
    if (!response.ok || !body.ok) throw new Error(body.message || "No se pudo guardar.");
    return body;
  }

  function populateDeskSelect(selectEl, currentLawyerId) {
    if (!selectEl) return;
    const previous = selectEl.value;
    selectEl.replaceChildren();
    const unassigned = document.createElement("option");
    unassigned.value = "";
    unassigned.textContent = "Sin asignar";
    selectEl.append(unassigned);
    for (const desk of desksData) {
      const takenByOther = desk.userId != null && desk.userId !== currentLawyerId;
      if (takenByOther) continue;
      const opt = document.createElement("option");
      opt.value = String(desk.id);
      opt.textContent = `${desk.nombre} (${desk.materia})${desk.activa ? "" : " · Inactiva"}`;
      selectEl.append(opt);
    }
    if (previous) selectEl.value = previous;
  }

  async function load() {
    try {
      const response = await fetch(`${ctx}/abogados`, { credentials: "same-origin" });
      const body = await response.json();
      abogadosData = response.ok && body.ok ? body.lawyers : [];
      desksData = response.ok && body.ok && Array.isArray(body.desks) ? body.desks : [];
      populateDeskSelect(document.getElementById("regMesa"), null);
      if (!response.ok) notice(body.message || "No se pudo leer la lista de abogados.", true);
    } catch (e) {
      abogadosData = [];
      desksData = [];
      notice("No se pudo leer la lista de abogados.", true);
    }
    renderRows();
  }

  function getFilteredData() {
    const query = searchQuery.trim().toLowerCase();
    return abogadosData.filter(abogado => {
      const matchesSearch = !query ||
        abogado.nombre.toLowerCase().includes(query) ||
        abogado.acreditacion.toLowerCase().includes(query) ||
        abogado.correo.toLowerCase().includes(query);
      const matchesMateria = !activeMateria || abogado.materia === activeMateria;
      return matchesSearch && matchesMateria;
    });
  }

  function renderRows() {
    if (!rows) return;
    rows.replaceChildren();

    const filtered = getFilteredData();
    const totalRecords = filtered.length;
    const startIndex = (currentPage - 1) * pageSize;
    const count = Math.min(pageSize, Math.max(0, totalRecords - startIndex));

    for (let i = 0; i < count; i += 1) {
      const item = filtered[startIndex + i];
      const row = document.createElement("tr");

      // Columna Nombre + Correo Institucional
      const tdNombre = document.createElement("td");
      const nameWrap = document.createElement("div");
      const nameSpan = document.createElement("span");
      nameSpan.textContent = item.nombre;
      nameSpan.style.fontWeight = "650";
      nameSpan.style.display = "block";

      const mailSpan = document.createElement("small");
      mailSpan.textContent = item.correo;
      mailSpan.style.color = "#6b7280";
      mailSpan.style.fontSize = "0.8rem";

      nameWrap.append(nameSpan, mailSpan);
      tdNombre.append(nameWrap);

      // Columna Acreditación
      const tdAcreditacion = document.createElement("td");
      tdAcreditacion.textContent = item.acreditacion;

      // Columna Materia
      const tdMateria = document.createElement("td");
      tdMateria.textContent = item.materia;

      // Columna Estado
      const tdEstado = document.createElement("td");
      const badge = document.createElement("span");
      badge.className = item.activo ? "badge-status active" : "badge-status inactive";
      badge.textContent = item.activo ? "Activo" : "Inactivo";
      tdEstado.append(badge);

      // Columna Acciones (Switch + Lápiz)
      const tdAcciones = document.createElement("td");
      tdAcciones.style.textAlign = "right";

      const actionsWrap = document.createElement("div");
      actionsWrap.className = "table-actions-cell";

      // Switch Toggle
      const switchLabel = document.createElement("label");
      switchLabel.className = "switch-toggle";

      const switchInput = document.createElement("input");
      switchInput.type = "checkbox";
      switchInput.checked = item.activo;

      switchInput.addEventListener("change", async () => {
        const wanted = switchInput.checked;
        try {
          const body = await post({ action: "toggle", id: item.id, activo: wanted });
          item.activo = wanted;
          badge.className = item.activo ? "badge-status active" : "badge-status inactive";
          badge.textContent = item.activo ? "Activo" : "Inactivo";
          notice(body.message);
        } catch (e) {
          switchInput.checked = !wanted;
          notice(e.message, true);
        }
      });

      const switchSlider = document.createElement("span");
      switchSlider.className = "slider";
      switchLabel.append(switchInput, switchSlider);

      // Botón Editar
      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "btn-icon-action";
      editBtn.setAttribute("aria-label", `Editar ${item.nombre}`);
      editBtn.innerHTML = `<svg viewBox="0 0 20 20" fill="none" width="16" height="16"><path d="M13.5 3.5l3 3L6.5 16.5H3.5v-3L13.5 3.5z" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>`;

      editBtn.addEventListener("click", () => {
        openEditModal(item);
      });

      actionsWrap.append(switchLabel); // the desk is chosen in Mesas
      tdAcciones.append(actionsWrap);

      row.append(tdNombre, tdAcreditacion, tdMateria, tdEstado, tdAcciones);
      rows.append(row);
    }

    if (count === 0) {
      const emptyRow = document.createElement("tr");
      const emptyTd = document.createElement("td");
      emptyTd.colSpan = 5;
      emptyTd.style.textAlign = "center";
      emptyTd.style.padding = "20px";
      emptyTd.textContent = "No se encontraron abogados de audiencia";
      emptyRow.append(emptyTd);
      rows.append(emptyRow);
    }

    const start = totalRecords ? startIndex + 1 : 0;
    const end = Math.min(startIndex + pageSize, totalRecords);
    if (summary) summary.textContent = `Mostrando ${start}–${end} de ${totalRecords}`;

    renderPagination(totalRecords);
  }

  function renderPagination(totalRecords) {
    if (!pagination) return;
    pagination.replaceChildren();

    const pages = Math.ceil(totalRecords / pageSize);
    if (!pages) return;

    const prevBtn = document.createElement("button");
    prevBtn.type = "button";
    prevBtn.className = "page-button arrow";
    prevBtn.textContent = "<";
    prevBtn.disabled = currentPage === 1;
    prevBtn.addEventListener("click", () => {
      if (currentPage > 1) {
        currentPage -= 1;
        renderRows();
      }
    });
    pagination.append(prevBtn);

    const visiblePages = new Set([1, currentPage, Math.min(pages, currentPage + 1), pages]);
    let prevPage = 0;

    for (const page of [...visiblePages].sort((a, b) => a - b)) {
      if (page - prevPage > 1) {
        const ellipsis = document.createElement("span");
        ellipsis.className = "ellipsis";
        ellipsis.textContent = "..";
        pagination.append(ellipsis);
      }

      const pBtn = document.createElement("button");
      pBtn.type = "button";
      pBtn.className = `page-button${page === currentPage ? " current" : ""}`;
      pBtn.textContent = String(page);

      pBtn.addEventListener("click", () => {
        if (page !== currentPage) {
          currentPage = page;
          renderRows();
        }
      });

      pagination.append(pBtn);
      prevPage = page;
    }

    const nextBtn = document.createElement("button");
    nextBtn.type = "button";
    nextBtn.className = "page-button arrow";
    nextBtn.textContent = ">";
    nextBtn.disabled = currentPage === pages;
    nextBtn.addEventListener("click", () => {
      if (currentPage < pages) {
        currentPage += 1;
        renderRows();
      }
    });
    pagination.append(nextBtn);
  }

  // --- CONTROL DE MODALES ---

  // Abrir Modal Registrar
  const btnRegisterAbogado = document.getElementById("btnRegisterAbogado");
  if (btnRegisterAbogado && modalRegistrar) {
    btnRegisterAbogado.addEventListener("click", () => {
      const form = document.getElementById("formRegistrarAbogado");
      if (form) form.reset();
      populateDeskSelect(document.getElementById("regMesa"), null);
      modalRegistrar.showModal();
    });
  }

  const btnCancelReg = document.getElementById("btnCancelReg");
  if (btnCancelReg && modalRegistrar) {
    btnCancelReg.addEventListener("click", () => modalRegistrar.close());
  }

  // Abrir Modal Editar con información de la fila
  function openEditModal(item) {
    if (!modalEditar) return;
    document.getElementById("editAbogadoId").value = item.id;
    document.getElementById("editNombre").value = item.nombre;
    document.getElementById("editCorreo").value = item.correo;
    document.getElementById("editAcreditacion").value = item.acreditacion;
    document.getElementById("editMateria").value = item.materia;
    populateDeskSelect(document.getElementById("editMesa"), item.id);
    document.getElementById("editMesa").value = item.mesaId != null ? String(item.mesaId) : "";
    document.getElementById("editEstado").checked = item.activo;

    modalEditar.showModal();
  }

  const btnCancelEdit = document.getElementById("btnCancelEdit");
  if (btnCancelEdit && modalEditar) {
    btnCancelEdit.addEventListener("click", () => modalEditar.close());
  }

  // Cierre haciendo clic fuera del modal (Backdrop)
  [modalRegistrar, modalEditar].forEach(modal => {
    if (modal) {
      modal.addEventListener("click", (e) => {
        if (e.target === modal) modal.close();
      });
    }
  });

  // Guardar Nuevo Abogado
  const formRegistrar = document.getElementById("formRegistrarAbogado");
  if (formRegistrar) {
    formRegistrar.addEventListener("submit", async (e) => {
      e.preventDefault();
      try {
        const assignedMesaId = document.getElementById("regMesa")?.value || "";
        const body = await post({
          action: "create",
          nombre: document.getElementById("regNombre").value.trim(),
          correo: document.getElementById("regCorreo").value.trim(),
          acreditacion: document.getElementById("regAcreditacion").value.trim(),
          materia: document.getElementById("regMateria").value,
          mesaId: assignedMesaId
        });
        modalRegistrar.close();
        formRegistrar.reset();
        const message = document.createElement("span");
        message.append("Abogado registrado. Entréguele su contraseña temporal (no se volverá a mostrar): ");
        const code = document.createElement("code");
        code.id = "lawyerTemporaryPassword";
        code.style.fontSize = "1rem";
        code.textContent = body.temporaryPassword;
        message.append(code, assignedMesaId ? "." : ". Puede asignarle su mesa aquí o en Mesas.");
        notice(message);
        currentPage = 1;
        await load();
      } catch (err) {
        notice(err.message, true);
      }
    });
  }

  // Guardar Cambios de Edición
  const formEditar = document.getElementById("formEditarAbogado");
  if (formEditar) {
    formEditar.addEventListener("submit", async (e) => {
      e.preventDefault();
      try {
        const body = await post({
          action: "update",
          id: document.getElementById("editAbogadoId").value,
          nombre: document.getElementById("editNombre").value.trim(),
          correo: document.getElementById("editCorreo").value.trim(),
          acreditacion: document.getElementById("editAcreditacion").value.trim(),
          materia: document.getElementById("editMateria").value,
          mesaId: document.getElementById("editMesa")?.value || "",
          activo: String(document.getElementById("editEstado").checked)
        });
        modalEditar.close();
        notice(body.message || "Abogado actualizado.");
        await load();
      } catch (err) {
        notice(err.message, true);
      }
    });
  }

  // Filtros
  const filterForm = document.getElementById("abogadosFilters");
  if (filterForm) {
    filterForm.addEventListener("submit", (e) => {
      e.preventDefault();
      searchQuery = document.getElementById("nombreSearch").value;
      activeMateria = document.getElementById("materiaFilter").value;
      currentPage = 1;
      renderRows();
    });
  }

  const btnReset = document.getElementById("btnResetFilters");
  if (btnReset) {
    btnReset.addEventListener("click", () => {
      document.getElementById("nombreSearch").value = "";
      document.getElementById("materiaFilter").value = "";
      searchQuery = "";
      activeMateria = "";
      currentPage = 1;
      renderRows();
    });
  }

  // Menú Desplegable Perfil
  const profileButton = document.getElementById("profileButton");
  const profileMenu = document.getElementById("profileMenu");
  if (profileButton && profileMenu) {
    profileButton.addEventListener("click", () => {
      const expanded = profileButton.getAttribute("aria-expanded") === "true";
      profileButton.setAttribute("aria-expanded", String(!expanded));
      profileMenu.classList.toggle("is-open", !expanded);
    });

    document.addEventListener("click", (e) => {
      if (!profileButton.contains(e.target)) {
        profileButton.setAttribute("aria-expanded", "false");
        profileMenu.classList.remove("is-open");
      }
    });
  }

  renderRows();
  load();
});
