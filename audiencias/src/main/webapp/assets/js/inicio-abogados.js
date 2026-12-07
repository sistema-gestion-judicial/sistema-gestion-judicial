document.addEventListener("DOMContentLoaded", () => {
  const ctx = window.APP_CONTEXT || "";
  const pageSize = 4;
  let currentPage = 1;
  let todayHearings = [];

  const rows = document.getElementById("hearingRows");
  const pagination = document.getElementById("pagination");
  const summary = document.getElementById("paginationSummary");
  const recordCountEl = document.getElementById("recordCount");
  const dialog = document.getElementById("hearingDialog");
  const closeDialogBtn = document.getElementById("closeDialog");
  const openCaseLink = document.getElementById("openCaseLink");

  function localTodayIso() {
    const now = new Date();
    const y = now.getFullYear();
    const m = String(now.getMonth() + 1).padStart(2, "0");
    const d = String(now.getDate()).padStart(2, "0");
    return `${y}-${m}-${d}`;
  }

  function renderStats(cases, openExpertsCount) {
    const todayIso = localTodayIso();
    todayHearings = cases.filter((c) => c.fechaIso === todayIso && c.abierto);
    const toReschedule = cases.filter((c) => c.estado === "Por reagendar").length;
    const toSchedule = cases.filter((c) => c.estado === "Por agendar").length;

    const set = (id, val) => {
      const el = document.getElementById(id);
      if (el) el.textContent = String(val);
    };
    set("statToday", todayHearings.length);
    set("statReschedule", toReschedule);
    set("statToSchedule", toSchedule);
    set("statOpenExperts", openExpertsCount);
  }

  function cell(text) {
    const td = document.createElement("td");
    td.textContent = text || "—";
    return td;
  }

  function renderRows() {
    if (!rows) return;
    rows.replaceChildren();

    const total = todayHearings.length;
    const totalPages = Math.max(1, Math.ceil(total / pageSize));
    if (currentPage > totalPages) currentPage = totalPages;

    const startIndex = (currentPage - 1) * pageSize;
    const pageItems = todayHearings.slice(startIndex, startIndex + pageSize);

    if (pageItems.length === 0) {
      const tr = document.createElement("tr");
      const td = document.createElement("td");
      td.colSpan = 5;
      td.style.textAlign = "center";
      td.style.padding = "20px";
      td.style.color = "var(--muted)";
      td.textContent = "No hay audiencias programadas para hoy.";
      tr.append(td);
      rows.append(tr);
    } else {
      for (const hearing of pageItems) {
        const tr = document.createElement("tr");
        const expCell = cell(hearing.expediente);
        expCell.style.fontWeight = "700";

        const actionTd = document.createElement("td");
        const btn = document.createElement("button");
        btn.className = "view-button";
        btn.type = "button";
        btn.setAttribute("aria-label", `Ver audiencia ${hearing.expediente}`);
        btn.innerHTML = `<svg viewBox="0 0 20 20" fill="none" aria-hidden="true" width="16" height="16"><path d="M1.5 10s3.1-5.3 8.5-5.3 8.5 5.3 8.5 5.3-3.1 5.3-8.5 5.3S1.5 10 1.5 10z" stroke="currentColor" stroke-width="1.8"/><circle cx="10" cy="10" r="2.5" stroke="currentColor" stroke-width="1.8"/></svg><span> Ver</span>`;
        btn.addEventListener("click", () => openHearing(hearing));
        actionTd.append(btn);

        tr.append(expCell, cell(hearing.mesa), cell(hearing.fechaCorta || hearing.fecha), cell(hearing.hora), actionTd);
        rows.append(tr);
      }
    }

    const start = total ? startIndex + 1 : 0;
    const end = Math.min(startIndex + pageSize, total);
    if (summary) summary.textContent = `Mostrando ${start}-${end} de ${total}`;
    if (recordCountEl) recordCountEl.textContent = `${total} ${total === 1 ? "registro" : "registros"}`;
    renderPagination(total);
  }

  function pageButton(label, page, options = {}) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = `page-button ${options.className ? options.className : ""}`;
    button.textContent = label;
    button.disabled = Boolean(options.disabled);
    if (options.current) button.setAttribute("aria-current", "page");
    button.setAttribute("aria-label", options.ariaLabel || `Página ${page}`);
    button.addEventListener("click", () => {
      if (page !== currentPage) {
        currentPage = page;
        renderRows();
      }
    });
    return button;
  }

  function renderPagination(total) {
    if (!pagination) return;
    pagination.replaceChildren();
    const pages = Math.ceil(total / pageSize);
    if (pages <= 0) return;

    pagination.append(pageButton("<", Math.max(1, currentPage - 1), {
      className: "arrow", disabled: currentPage === 1, ariaLabel: "Página anterior"
    }));
    const visiblePages = new Set([1, currentPage, Math.min(pages, currentPage + 1), pages]);
    let previous = 0;
    for (const page of [...visiblePages].sort((a, b) => a - b)) {
      if (page - previous > 1) {
        const ellipsis = document.createElement("span");
        ellipsis.className = "ellipsis";
        ellipsis.textContent = "...";
        pagination.append(ellipsis);
      }
      pagination.append(pageButton(String(page), page, {
        current: page === currentPage, className: page === currentPage ? "current" : ""
      }));
      previous = page;
    }
    pagination.append(pageButton(">", Math.min(pages, currentPage + 1), {
      className: "arrow", disabled: currentPage === pages, ariaLabel: "Página siguiente"
    }));
  }

  function openHearing(hearing) {
    if (!dialog) return;
    document.getElementById("detailCase").textContent = hearing.expediente;
    document.getElementById("detailDesk").textContent = hearing.mesa;
    document.getElementById("detailDate").textContent = hearing.fechaCorta || hearing.fecha || "—";
    document.getElementById("detailTime").textContent = hearing.hora || "—";
    if (openCaseLink) {
      openCaseLink.href = `${ctx}/resumenAudiencia.jsp?expediente=${encodeURIComponent(hearing.expediente)}`;
    }
    dialog.showModal();
  }

  if (closeDialogBtn && dialog) {
    closeDialogBtn.addEventListener("click", () => dialog.close());
    dialog.addEventListener("click", (event) => {
      if (event.target === dialog) dialog.close();
    });
  }

  const profileButton = document.getElementById("profileButton");
  const profileMenu = document.getElementById("profileMenu");
  if (profileButton && profileMenu) {
    profileButton.addEventListener("click", () => {
      const expanded = profileButton.getAttribute("aria-expanded") === "true";
      profileButton.setAttribute("aria-expanded", String(!expanded));
      profileMenu.classList.toggle("is-open", !expanded);
    });
    document.addEventListener("click", (event) => {
      if (event.target instanceof Node && !profileButton.contains(event.target) && !profileMenu.contains(event.target)) {
        profileButton.setAttribute("aria-expanded", "false");
        profileMenu.classList.remove("is-open");
      }
    });
  }

  async function load() {
    try {
      const response = await fetch(`${ctx}/casos`, { credentials: "same-origin" });
      if (response.status === 401) {
        window.location.assign(`${ctx}/login`);
        return;
      }
      const body = await response.json();
      if (response.ok && body.ok) {
        renderStats(body.cases || [], body.openExpertsCount || 0);
      } else {
        renderStats([], 0);
      }
    } catch (e) {
      renderStats([], 0);
    }
    renderRows();
  }

  renderRows();
  load();
});
