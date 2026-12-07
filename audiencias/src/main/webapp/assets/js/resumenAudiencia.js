document.addEventListener("DOMContentLoaded", () => {
  const ctx = window.APP_CONTEXT || "";
  const csrfToken = document.querySelector('meta[name="csrf-token"]')?.content || "";
  const AUDIENCIAS_URL = `${ctx}/inicioAudienciasAbogados.jsp`;
  const AGENDAMIENTO_URL = `${ctx}/agendamientoAbogados.jsp`;

  const profileButton = document.getElementById("profileButton");
  const profileMenu = document.getElementById("profileMenu");
  const tabs = [...document.querySelectorAll(".case-tab")];

  let currentExp = "";
  let workspaceData = null;
  let selectedDocId = null;

  function resolveExpediente() {
    const fromUrl = new URLSearchParams(window.location.search).get("expediente");
    if (fromUrl && fromUrl.trim()) return fromUrl.trim();
    try {
      const saved = JSON.parse(sessionStorage.getItem("selectedHearing") || "null");
      return saved && saved.expediente ? String(saved.expediente).trim() : "";
    } catch {
      return "";
    }
  }

  function formatBytes(bytes) {
    if (!bytes && bytes !== 0) return "";
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }

  function setStatus(id, text, isError) {
    const el = document.getElementById(id);
    if (!el) return;
    el.textContent = text || "";
    el.style.color = isError ? "#b3261e" : "#2e7d32";
  }

  function sanitizeHtml(html) {
    const template = document.createElement("template");
    template.innerHTML = html || "";
    template.content.querySelectorAll("script, iframe, object, embed, style").forEach((n) => n.remove());
    template.content.querySelectorAll("*").forEach((el) => {
      [...el.attributes].forEach((attr) => {
        if (attr.name.toLowerCase().startsWith("on")) el.removeAttribute(attr.name);
      });
    });
    return template.innerHTML;
  }

  // Perfil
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

  // Pestañas
  function activateTab(tab) {
    for (const item of tabs) {
      const selected = item === tab;
      item.setAttribute("aria-selected", String(selected));
      item.tabIndex = selected ? 0 : -1;
      const control = document.getElementById(item.getAttribute("aria-controls"));
      if (control) control.hidden = !selected;
    }
  }

  for (const tab of tabs) {
    tab.addEventListener("click", () => activateTab(tab));
    tab.addEventListener("keydown", (event) => {
      if (event.key !== "ArrowRight" && event.key !== "ArrowLeft") return;
      event.preventDefault();
      const direction = event.key === "ArrowRight" ? 1 : -1;
      const next = tabs[(tabs.indexOf(tab) + direction + tabs.length) % tabs.length];
      activateTab(next);
      next.focus();
    });
  }

  const viewAllFiles = document.getElementById("viewAllFiles");
  if (viewAllFiles) {
    viewAllFiles.addEventListener("click", () => {
      const tab = document.getElementById("tab-expediente");
      if (tab) {
        activateTab(tab);
        tab.focus();
      }
    });
  }

  const btnBack = document.getElementById("backToHearings");
  if (btnBack) {
    btnBack.addEventListener("click", () => {
      window.location.href = AUDIENCIAS_URL;
    });
  }

  document.querySelectorAll("button, a").forEach((el) => {
    if (el.textContent.trim() === "Ver agenda") {
      el.addEventListener("click", (event) => {
        event.preventDefault();
        window.location.href = `${AGENDAMIENTO_URL}?expediente=${encodeURIComponent(currentExp)}`;
      });
    }
  });

  // Renderizado de todo el workspace desde /audiencia-detalle
  function renderWorkspace(data) {
    workspaceData = data;
    const c = data.case;
    const months = ["ENE", "FEB", "MAR", "ABR", "MAY", "JUN", "JUL", "AGO", "SEP", "OCT", "NOV", "DIC"];
    const [day, month] = (c.fecha || "").split("/");

    const setText = (id, val) => {
      const el = document.getElementById(id);
      if (el) el.textContent = val || "—";
    };

    setText("case-title", c.expediente);
    const breadcrumb = document.querySelector(".breadcrumb-current");
    if (breadcrumb) breadcrumb.textContent = c.expediente;

    setText("detailExpediente", c.expediente);
    setText("detailMateria", c.materia);
    setText("detailRecepcion", c.recepcion);
    setText("detailJuzgado", c.juzgado);
    setText("detailMesa", c.mesa);
    setText("detailFecha", c.fecha !== "Por programar" && c.hora !== "—" ? `${c.fecha} · ${c.hora}` : c.fecha);
    setText("detailSala", c.sala);
    setText("detailActor", c.actor);
    setText("detailDemandado", c.demandado);

    setText("peritajeHearingCase", c.expediente);
    setText("peritajeHearingDay", day && !Number.isNaN(parseInt(day, 10)) ? String(parseInt(day, 10)) : "—");
    setText("peritajeHearingMonth", month && !Number.isNaN(parseInt(month, 10)) ? (months[parseInt(month, 10) - 1] || "") : "");
    setText("peritajeHearingDate", c.fecha !== "Por programar" ? `${c.fecha} · ${c.estatus}` : "Sin audiencia programada");
    setText("peritajeHearingTime", c.hora);
    setText("peritajeHearingMatter", c.materia);
    setText("peritajeHearingDesk", c.mesa);

    renderTimeline(data.timeline || []);
    renderSummaryDocuments(data.documents || []);
    renderVerbatim(c, data.verbatim);
    renderActa(c, data.documents || [], data.outcome, data.reschedule);
    renderDocumentViewer(data.documents || []);
    renderAudit(data.audit || []);
    renderResolution(c, data.documents || [], data.outcome);
    applyClosedLock(!c.abierto);
  }

  function renderTimeline(steps) {
    const ol = document.getElementById("caseTimeline");
    if (!ol) return;
    ol.replaceChildren();
    for (const step of steps) {
      const li = document.createElement("li");
      li.className = "timeline-item"
        + (step.state === "complete" ? " is-complete" : step.state === "current" ? " is-current" : "");
      const marker = document.createElement("span");
      marker.className = "timeline-marker";
      marker.setAttribute("aria-hidden", "true");
      const title = document.createElement("div");
      title.className = "timeline-title";
      title.textContent = step.title;
      const date = document.createElement("div");
      date.className = "timeline-date";
      date.textContent = step.date || "—";
      li.append(marker, title, date);
      if (step.tag) {
        const tag = document.createElement("span");
        tag.className = "timeline-tag";
        tag.textContent = step.tag;
        li.append(tag);
      }
      ol.append(li);
    }
  }

  function renderSummaryDocuments(docs) {
    const list = document.getElementById("documentList");
    const note = document.getElementById("documentsNote");
    if (!list) return;
    list.replaceChildren();

    if (!docs.length) {
      const p = document.createElement("p");
      p.style.cssText = "padding:18px 24px; margin:0; font-size:13px; color:var(--muted);";
      p.textContent = "Aún no hay documentos adjuntos en este expediente.";
      list.append(p);
      if (note) note.textContent = "Los documentos cargados en Acta, Resolución o Expediente completo aparecen aquí.";
      return;
    }

    docs.slice(0, 3).forEach((doc) => {
      const row = document.createElement("article");
      row.className = "document-row";
      row.innerHTML = `<svg class="document-icon" viewBox="0 0 16 18" fill="none" aria-hidden="true"><path d="M3 1.5h6l4 4v11H3v-15z" stroke="currentColor" stroke-width="1.2"/><path d="M9 1.5v4h4M5 9h6M5 12h6" stroke="currentColor" stroke-width="1.1" stroke-linecap="round"/></svg>`;

      const info = document.createElement("div");
      info.className = "document-info";
      const name = document.createElement("div");
      name.className = "document-name";
      name.textContent = doc.description || doc.fileName || "Documento";
      const meta = document.createElement("div");
      meta.className = "document-meta";
      meta.textContent = `PDF${doc.fileSize ? " · " + formatBytes(doc.fileSize) : ""} · ${doc.uploadedAt || ""}`;
      info.append(name, meta);

      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "open-document";
      btn.textContent = "Abrir";
      btn.addEventListener("click", () => {
        selectedDocId = doc.id;
        renderDocumentViewer(workspaceData?.documents || []);
        const tab = document.getElementById("tab-expediente");
        if (tab) {
          activateTab(tab);
          tab.focus();
        }
      });

      row.append(info, btn);
      list.append(row);
    });

    if (note) {
      note.textContent = `Mostrando ${Math.min(3, docs.length)} de ${docs.length} ${docs.length === 1 ? "documento" : "documentos"} del expediente.`;
    }
  }

  function renderVerbatim(c, verbatim) {
    const meta = document.getElementById("verbatimCaseMeta");
    const versionEl = document.getElementById("verbatimVersion");
    const updatedEl = document.getElementById("verbatimUpdatedAt");
    const badgeEl = document.getElementById("verbatimVersionBadge");
    const editorEl = document.getElementById("verbatimEditorName");
    const editor = document.getElementById("verbatimEditor");

    if (meta) {
      meta.textContent = `${c.expediente} · ${c.actor} vs ${c.demandado} · ${c.juzgado}`;
    }
    if (verbatim) {
      if (versionEl) versionEl.textContent = `Borrador · versión ${verbatim.version}`;
      if (updatedEl) updatedEl.textContent = `Guardado el ${verbatim.updatedAt}`;
      if (badgeEl) badgeEl.textContent = `v${verbatim.version}`;
      if (editorEl) editorEl.textContent = verbatim.updatedBy || "—";
      if (editor && !editor.dataset.dirty) {
        editor.innerHTML = sanitizeHtml(verbatim.content);
      }
    } else {
      if (versionEl) versionEl.textContent = "Sin borrador guardado";
      if (updatedEl) updatedEl.textContent = "Sin cambios guardados todavía.";
      if (badgeEl) badgeEl.textContent = "v0";
      if (editorEl) editorEl.textContent = "—";
      if (editor && !editor.dataset.dirty && !editor.textContent.trim()) {
        editor.innerHTML = `<p><strong>RESULTANDO</strong></p><p>Comparecen las partes dentro del expediente ${c.expediente}...</p><p><strong>CONSIDERANDO</strong></p><p></p>`;
      }
    }
  }

  function renderActa(c, docs, outcome, reschedule) {
    const actaDoc = docs.find((d) => d.docKind === "ACTA") || docs.find((d) => d.docKind === "ACTA_BORRADOR");
    const actaInfo = document.getElementById("actaCurrentInfo");
    if (actaInfo) {
      actaInfo.replaceChildren();
      if (actaDoc) {
        const strong = document.createElement("strong");
        strong.textContent = actaDoc.docKind === "ACTA" ? "Acta vinculada: " : "Borrador guardado: ";
        const link = document.createElement("a");
        link.href = `${ctx}/audiencia-documentos?id=${actaDoc.id}`;
        link.target = "_blank";
        link.rel = "noopener";
        link.textContent = `${actaDoc.fileName || "acta.pdf"} (${actaDoc.uploadedAtFull || actaDoc.uploadedAt})`;
        actaInfo.append(strong, link);
      } else {
        actaInfo.textContent = "Aún no hay un acta digitalizada para este expediente.";
      }
    }

    if (outcome) {
      const radio = document.querySelector(`input[name="resultadoAudiencia"][value="${outcome.outcomeType}"]`);
      if (radio) radio.checked = true;
      const desc = document.getElementById("outcomeDescription");
      if (desc && !desc.dataset.dirty) desc.value = outcome.description || "";
    }

    const expInput = document.getElementById("rescheduleExpediente");
    if (expInput) expInput.value = c.expediente;

    const banner = document.getElementById("reschedulePendingBanner");
    if (banner) {
      if (reschedule) {
        banner.style.display = "block";
        banner.textContent = `Solicitud pendiente: ${reschedule.hearingType} para ${reschedule.requestedDateDisplay} (solicitada por ${reschedule.requestedBy}).`;
      } else {
        banner.style.display = "none";
        banner.textContent = "";
      }
    }
  }

  function renderDocumentViewer(docs) {
    const countEl = document.getElementById("expedienteDocCount");
    const listEl = document.getElementById("expedienteDocList");
    const titleEl = document.getElementById("viewerDocTitle");
    const metaEl = document.getElementById("viewerDocMeta");
    const dlLink = document.getElementById("viewerDownloadLink");
    const frame = document.getElementById("pdfViewerFrame");
    const empty = document.getElementById("viewerEmptyState");

    if (countEl) {
      countEl.textContent = docs.length
        ? `Mostrando ${docs.length} ${docs.length === 1 ? "documento" : "documentos"}`
        : "Sin documentos cargados";
    }
    if (!listEl) return;
    listEl.replaceChildren();

    const fileDocs = docs.filter((d) => d.hasFile);
    if (!selectedDocId || !fileDocs.some((d) => d.id === selectedDocId)) {
      selectedDocId = fileDocs.length ? fileDocs[0].id : null;
    }

    if (!docs.length) {
      const p = document.createElement("p");
      p.style.cssText = "padding:16px 20px; margin:0; font-size:13px; color:var(--muted);";
      p.textContent = "No hay actuaciones ni documentos PDF en este expediente.";
      listEl.append(p);
    }

    docs.forEach((doc) => {
      const item = document.createElement("div");
      const active = doc.id === selectedDocId;
      item.style.cssText = "padding:12px 20px; display:flex; gap:12px; cursor:pointer;"
        + (active ? "background:#e9ece6; border-left:3px solid #2f402e;" : "");
      item.innerHTML = `<svg class="document-icon" viewBox="0 0 16 18" fill="none" style="width:16px; flex-shrink:0;"><path d="M3 1.5h6l4 4v11H3v-15z" stroke="currentColor" stroke-width="1.2"/></svg>`;

      const textWrap = document.createElement("div");
      const title = document.createElement("div");
      title.style.cssText = "font-weight:700; font-size:13px; color:var(--ink);";
      title.textContent = doc.description || doc.fileName || "Documento";
      const sub = document.createElement("div");
      sub.style.cssText = "font-size:11px; color:var(--muted); margin-top:2px;";
      sub.textContent = `${doc.fileName || "Documento"}${doc.fileSize ? " · " + formatBytes(doc.fileSize) : ""} · ${doc.uploadedAt || ""}`;
      textWrap.append(title, sub);
      item.append(textWrap);

      item.addEventListener("click", () => {
        selectedDocId = doc.id;
        renderDocumentViewer(docs);
      });
      listEl.append(item);
    });

    const activeDoc = docs.find((d) => d.id === selectedDocId);
    if (activeDoc && activeDoc.hasFile && frame && empty) {
      if (titleEl) titleEl.textContent = activeDoc.description || activeDoc.fileName || "Documento";
      if (metaEl) metaEl.textContent = `${activeDoc.fileName || "PDF"}${activeDoc.fileSize ? " · " + formatBytes(activeDoc.fileSize) : ""} · ${activeDoc.uploadedAtFull || activeDoc.uploadedAt}${activeDoc.uploadedBy ? " · " + activeDoc.uploadedBy : ""}`;
      frame.src = `${ctx}/audiencia-documentos?id=${activeDoc.id}`;
      frame.style.display = "block";
      empty.style.display = "none";
      if (dlLink) {
        dlLink.href = `${ctx}/audiencia-documentos?id=${activeDoc.id}&download=true`;
        dlLink.style.display = "inline-flex";
      }
    } else if (frame && empty) {
      if (titleEl) titleEl.textContent = "Visor de documento";
      if (metaEl) metaEl.textContent = "Sube un PDF en Acta, Resolución o usando el botón Subir PDF para visualizarlo aquí.";
      frame.style.display = "none";
      frame.removeAttribute("src");
      empty.style.display = "block";
      if (dlLink) dlLink.style.display = "none";
    }
  }

  function renderAudit(entries) {
    const tbody = document.getElementById("auditLogRows");
    const count = document.getElementById("auditLogCount");
    if (!tbody) return;
    tbody.replaceChildren();

    if (!entries.length) {
      const tr = document.createElement("tr");
      const td = document.createElement("td");
      td.colSpan = 4;
      td.style.cssText = "padding:20px 24px; color:var(--muted);";
      td.textContent = "No hay movimientos registrados para este expediente.";
      tr.append(td);
      tbody.append(tr);
      if (count) count.textContent = "0 movimientos registrados.";
      return;
    }

    for (const entry of entries) {
      const tr = document.createElement("tr");
      const tdWhen = document.createElement("td");
      tdWhen.style.paddingLeft = "24px";
      const d = document.createElement("strong");
      d.style.display = "block";
      d.textContent = entry.date || "";
      const t = document.createElement("span");
      t.style.cssText = "font-size:12px; color:var(--muted);";
      t.textContent = entry.time || "";
      tdWhen.append(d, t);

      const tdActor = document.createElement("td");
      tdActor.textContent = entry.actor || "Sistema";
      const tdAction = document.createElement("td");
      const act = document.createElement("strong");
      act.textContent = entry.action || "";
      tdAction.append(act);
      const tdDetail = document.createElement("td");
      tdDetail.textContent = entry.detail || "";

      tr.append(tdWhen, tdActor, tdAction, tdDetail);
      tbody.append(tr);
    }
    if (count) {
      count.textContent = `Mostrando ${entries.length} ${entries.length === 1 ? "movimiento" : "movimientos"} de este expediente, del más reciente al más antiguo.`;
    }
  }

  function renderResolution(c, docs, outcome) {
    const labelEl = document.getElementById("resOutcomeLabel");
    const badgeEl = document.getElementById("resOutcomeBadge");
    const descEl = document.getElementById("resOutcomeDesc");
    const recEl = document.getElementById("resOutcomeRecordedAt");
    const compiledInfo = document.getElementById("compiledCurrentInfo");

    if (outcome) {
      if (labelEl) labelEl.textContent = outcome.outcomeLabel;
      if (descEl) {
        descEl.textContent = outcome.description;
        descEl.style.color = "var(--ink)";
      }
      if (recEl) recEl.textContent = outcome.recordedAt || "—";
    } else {
      if (labelEl) labelEl.textContent = "Sin resultado registrado";
      if (descEl) {
        descEl.textContent = "Aún no se ha registrado un resultado en la pestaña Acta.";
        descEl.style.color = "var(--muted)";
      }
      if (recEl) recEl.textContent = "—";
    }

    if (badgeEl) {
      if (!c.abierto) {
        badgeEl.textContent = "● Cerrado";
        badgeEl.style.background = "#e9f5ec";
        badgeEl.style.color = "#2e7d32";
      } else if (outcome) {
        badgeEl.textContent = "● Listo para cierre";
        badgeEl.style.background = "#e9f5ec";
        badgeEl.style.color = "#2e7d32";
      } else {
        badgeEl.textContent = "● En trámite";
        badgeEl.style.background = "#fff4e5";
        badgeEl.style.color = "#8a5300";
      }
    }

    const compiledDoc = docs.find((d) => d.docKind === "EXPEDIENTE_FINAL")
      || docs.find((d) => d.docKind === "EXPEDIENTE_FINAL_BORRADOR");
    if (compiledInfo) {
      compiledInfo.replaceChildren();
      if (compiledDoc) {
        const strong = document.createElement("strong");
        strong.textContent = compiledDoc.docKind === "EXPEDIENTE_FINAL" ? "Archivo final cargado: " : "Borrador cargado: ";
        const link = document.createElement("a");
        link.href = `${ctx}/audiencia-documentos?id=${compiledDoc.id}`;
        link.target = "_blank";
        link.rel = "noopener";
        link.textContent = compiledDoc.fileName || "expediente-final.pdf";
        compiledInfo.append(strong, link);
      } else {
        compiledInfo.textContent = "Aún no se ha subido el PDF consolidado.";
      }
    }
  }

  function applyClosedLock(closed) {
    const closeBtn = document.getElementById("resolucionClose");
    if (closeBtn) {
      closeBtn.disabled = closed;
      if (closed) closeBtn.textContent = "Expediente cerrado";
    }
    ["verbatimSaveBtn", "actaSaveDraftBtn", "actaLinkBtn", "outcomeSaveBtn", "rescheduleSubmitBtn", "compiledSaveDraftBtn"]
      .forEach((id) => {
        const el = document.getElementById(id);
        if (el) el.disabled = closed;
      });
  }

  async function postForm(url, params) {
    const response = await fetch(url, {
      method: "POST",
      credentials: "same-origin",
      headers: { "Content-Type": "application/x-www-form-urlencoded", "X-CSRF-Token": csrfToken },
      body: new URLSearchParams(params)
    });
    if (response.status === 401) {
      window.location.assign(`${ctx}/login`);
      return null;
    }
    const body = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(body.message || "No se pudo completar la operación.");
    }
    return body;
  }

  async function uploadPdf(kind, file, description) {
    const form = new FormData();
    form.append("expediente", currentExp);
    form.append("kind", kind);
    if (description) form.append("description", description);
    form.append("file", file);
    const response = await fetch(`${ctx}/audiencia-documentos`, {
      method: "POST",
      credentials: "same-origin",
      headers: { "X-CSRF-Token": csrfToken },
      body: form
    });
    if (response.status === 401) {
      window.location.assign(`${ctx}/login`);
      return null;
    }
    const body = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(body.message || "No se pudo subir el PDF.");
    }
    return body;
  }

  // Eventos de Verbatim
  const verbatimEditor = document.getElementById("verbatimEditor");
  const toggleToolButtons = [...document.querySelectorAll("#verbatimToolbar .verbatim-tool-btn[data-cmd]")];

  function syncVerbatimToolbarState() {
    if (!verbatimEditor) return;
    toggleToolButtons.forEach((btn) => {
      let active = false;
      try {
        active = document.queryCommandState(btn.dataset.cmd);
      } catch {
        active = false;
      }
      btn.classList.toggle("is-active", Boolean(active));
      btn.setAttribute("aria-pressed", String(Boolean(active)));
    });
  }

  if (verbatimEditor) {
    verbatimEditor.addEventListener("input", () => {
      verbatimEditor.dataset.dirty = "1";
      syncVerbatimToolbarState();
    });
    ["keyup", "mouseup", "focus"].forEach((ev) => {
      verbatimEditor.addEventListener(ev, syncVerbatimToolbarState);
    });
    document.addEventListener("selectionchange", () => {
      if (document.activeElement === verbatimEditor) {
        syncVerbatimToolbarState();
      }
    });
  }

  document.querySelectorAll("#verbatimToolbar [data-cmd]").forEach((btn) => {
    btn.addEventListener("mousedown", (e) => {
      // Mantiene la selección dentro del editor al pulsar un botón de formato
      e.preventDefault();
    });
    btn.addEventListener("click", () => {
      if (!verbatimEditor) return;
      verbatimEditor.focus();
      document.execCommand(btn.dataset.cmd, false, null);
      verbatimEditor.dataset.dirty = "1";
      syncVerbatimToolbarState();
    });
  });

  const verbatimSaveBtn = document.getElementById("verbatimSaveBtn");
  if (verbatimSaveBtn) {
    verbatimSaveBtn.addEventListener("click", async () => {
      if (!verbatimEditor) return;
      verbatimSaveBtn.disabled = true;
      setStatus("verbatimMessage", "", false);
      try {
        const body = await postForm(`${ctx}/audiencia-detalle`, {
          action: "saveVerbatim",
          expediente: currentExp,
          content: verbatimEditor.innerHTML
        });
        if (body) {
          delete verbatimEditor.dataset.dirty;
          setStatus("verbatimMessage", body.message, false);
          await loadWorkspace();
        }
      } catch (err) {
        setStatus("verbatimMessage", err.message, true);
      } finally {
        verbatimSaveBtn.disabled = false;
      }
    });
  }

  const verbatimDownloadBtn = document.getElementById("verbatimDownloadBtn");
  if (verbatimDownloadBtn) {
    verbatimDownloadBtn.addEventListener("click", async () => {
      if (!currentExp) return;
      verbatimDownloadBtn.disabled = true;
      setStatus("verbatimMessage", "", false);
      try {
        const response = await fetch(`${ctx}/audiencia-detalle`, {
          method: "POST",
          credentials: "same-origin",
          headers: { "Content-Type": "application/x-www-form-urlencoded", "X-CSRF-Token": csrfToken },
          body: new URLSearchParams({
            action: "downloadVerbatimPdf",
            expediente: currentExp,
            content: verbatimEditor ? verbatimEditor.innerHTML : ""
          })
        });
        if (response.status === 401) {
          window.location.assign(`${ctx}/login`);
          return;
        }
        if (!response.ok) {
          const errBody = await response.json().catch(() => ({}));
          throw new Error(errBody.message || "No se pudo generar el PDF del verbatim.");
        }
        const blob = await response.blob();
        const url = URL.createObjectURL(blob);
        const link = document.createElement("a");
        const safeName = currentExp.replace(/[^A-Za-z0-9_-]+/g, "_");
        link.href = url;
        link.download = `Verbatim_${safeName}.pdf`;
        document.body.append(link);
        link.click();
        link.remove();
        URL.revokeObjectURL(url);
      } catch (err) {
        setStatus("verbatimMessage", err.message, true);
      } finally {
        verbatimDownloadBtn.disabled = false;
      }
    });
  }

  // Eventos de Acta
  const actaFileInput = document.getElementById("actaFileInput");
  if (actaFileInput) {
    actaFileInput.addEventListener("change", () => {
      const label = document.getElementById("actaFileName");
      if (label) label.textContent = actaFileInput.files[0]?.name || "Arrastra tu PDF aquí";
    });
  }

  async function handleActaUpload(kind, buttonEl) {
    const file = actaFileInput?.files?.[0];
    if (!file) {
      setStatus("actaUploadMessage", "Selecciona primero un archivo PDF.", true);
      return;
    }
    buttonEl.disabled = true;
    setStatus("actaUploadMessage", "Subiendo PDF…", false);
    try {
      const body = await uploadPdf(kind, file);
      if (body) {
        setStatus("actaUploadMessage", body.message, false);
        actaFileInput.value = "";
        const label = document.getElementById("actaFileName");
        if (label) label.textContent = "Arrastra tu PDF aquí";
        await loadWorkspace();
      }
    } catch (err) {
      setStatus("actaUploadMessage", err.message, true);
    } finally {
      buttonEl.disabled = false;
    }
  }

  const actaSaveDraftBtn = document.getElementById("actaSaveDraftBtn");
  if (actaSaveDraftBtn) actaSaveDraftBtn.addEventListener("click", () => handleActaUpload("ACTA_BORRADOR", actaSaveDraftBtn));
  const actaLinkBtn = document.getElementById("actaLinkBtn");
  if (actaLinkBtn) actaLinkBtn.addEventListener("click", () => handleActaUpload("ACTA", actaLinkBtn));

  // Resultado y término
  const outcomeDesc = document.getElementById("outcomeDescription");
  if (outcomeDesc) outcomeDesc.addEventListener("input", () => { outcomeDesc.dataset.dirty = "1"; });

  const outcomeSaveBtn = document.getElementById("outcomeSaveBtn");
  if (outcomeSaveBtn) {
    outcomeSaveBtn.addEventListener("click", async () => {
      const selected = document.querySelector('input[name="resultadoAudiencia"]:checked');
      if (!selected) {
        setStatus("outcomeMessage", "Selecciona el resultado de la audiencia.", true);
        return;
      }
      outcomeSaveBtn.disabled = true;
      setStatus("outcomeMessage", "", false);
      try {
        const body = await postForm(`${ctx}/audiencia-detalle`, {
          action: "saveOutcome",
          expediente: currentExp,
          outcomeType: selected.value,
          description: outcomeDesc?.value || ""
        });
        if (body) {
          if (outcomeDesc) delete outcomeDesc.dataset.dirty;
          setStatus("outcomeMessage", body.message, false);
          await loadWorkspace();
        }
      } catch (err) {
        setStatus("outcomeMessage", err.message, true);
      } finally {
        outcomeSaveBtn.disabled = false;
      }
    });
  }

  // Solicitud de nueva audiencia (Reagendar)
  const rescheduleSubmitBtn = document.getElementById("rescheduleSubmitBtn");
  if (rescheduleSubmitBtn) {
    rescheduleSubmitBtn.addEventListener("click", async () => {
      rescheduleSubmitBtn.disabled = true;
      setStatus("rescheduleMessage", "", false);
      try {
        const body = await postForm(`${ctx}/audiencia-detalle`, {
          action: "requestReschedule",
          expediente: currentExp,
          hearingType: document.getElementById("rescheduleType")?.value || "",
          fecha: document.getElementById("rescheduleDate")?.value || "",
          hora: document.getElementById("rescheduleTime")?.value || ""
        });
        if (body) {
          setStatus("rescheduleMessage", body.message, false);
          await loadWorkspace();
        }
      } catch (err) {
        setStatus("rescheduleMessage", err.message, true);
      } finally {
        rescheduleSubmitBtn.disabled = false;
      }
    });
  }

  const rescheduleCancelBtn = document.getElementById("rescheduleCancelBtn");
  if (rescheduleCancelBtn) {
    rescheduleCancelBtn.addEventListener("click", () => {
      const d = document.getElementById("rescheduleDate");
      const t = document.getElementById("rescheduleTime");
      if (d) d.value = "";
      if (t) t.value = "";
      setStatus("rescheduleMessage", "", false);
    });
  }

  // Subir actuación desde Expediente completo
  const actuacionFileInput = document.getElementById("actuacionFileInput");
  if (actuacionFileInput) {
    actuacionFileInput.addEventListener("change", async () => {
      const file = actuacionFileInput.files?.[0];
      if (!file) return;
      setStatus("actuacionUploadMsg", "Subiendo PDF…", false);
      try {
        const body = await uploadPdf("ACTUACION", file, file.name.replace(/\.pdf$/i, ""));
        if (body) {
          selectedDocId = body.documentId;
          setStatus("actuacionUploadMsg", body.message, false);
          actuacionFileInput.value = "";
          await loadWorkspace();
        }
      } catch (err) {
        setStatus("actuacionUploadMsg", err.message, true);
      }
    });
  }

  // Expediente final consolidado (Resolución)
  const compiledFileInput = document.getElementById("compiledFileInput");
  if (compiledFileInput) {
    compiledFileInput.addEventListener("change", () => {
      const label = document.getElementById("compiledFileName");
      if (label) label.textContent = compiledFileInput.files[0]?.name || "Arrastra tu PDF aquí";
    });
  }

  const compiledSaveDraftBtn = document.getElementById("compiledSaveDraftBtn");
  if (compiledSaveDraftBtn) {
    compiledSaveDraftBtn.addEventListener("click", async () => {
      const file = compiledFileInput?.files?.[0];
      if (!file) {
        setStatus("resolucionMessage", "Selecciona un archivo PDF para guardar el borrador.", true);
        return;
      }
      compiledSaveDraftBtn.disabled = true;
      setStatus("resolucionMessage", "Subiendo borrador…", false);
      try {
        const body = await uploadPdf("EXPEDIENTE_FINAL_BORRADOR", file);
        if (body) {
          setStatus("resolucionMessage", body.message, false);
          compiledFileInput.value = "";
          const label = document.getElementById("compiledFileName");
          if (label) label.textContent = "Arrastra tu PDF aquí";
          await loadWorkspace();
        }
      } catch (err) {
        setStatus("resolucionMessage", err.message, true);
      } finally {
        compiledSaveDraftBtn.disabled = false;
      }
    });
  }

  async function loadWorkspace() {
    if (!currentExp) return;
    try {
      const response = await fetch(`${ctx}/audiencia-detalle?expediente=${encodeURIComponent(currentExp)}`, {
        credentials: "same-origin"
      });
      if (response.status === 401) {
        window.location.assign(`${ctx}/login`);
        return;
      }
      const body = await response.json();
      if (response.ok && body.ok) {
        renderWorkspace(body);
      }
    } catch (e) {
      // Mantiene lo mostrado si falla momentáneamente la red
    }
  }

  window.audienciasWorkspace = {
    reload: loadWorkspace,
    async uploadCompiledFinalIfSelected() {
      const file = compiledFileInput?.files?.[0];
      if (!file) return true;
      await uploadPdf("EXPEDIENTE_FINAL", file);
      compiledFileInput.value = "";
      const label = document.getElementById("compiledFileName");
      if (label) label.textContent = "Arrastra tu PDF aquí";
      return true;
    }
  };

  if (tabs.length > 0) {
    tabs[0].tabIndex = 0;
    tabs.slice(1).forEach((tab) => { tab.tabIndex = -1; });
  }

  currentExp = resolveExpediente();
  loadWorkspace();
});
