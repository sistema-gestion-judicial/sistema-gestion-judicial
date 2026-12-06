/*
 * Pantallas del administrador de Tocas (/admin). La sesión viene del inicio de sesión compartido (/login);
 * los datos, de /api/v1/admin, que revisa el rol. Cada sección es un enlace (#inicio, #salas...).
 * Todo lo que viene del servidor se escribe con textContent o esc(), nunca como HTML sin escapar.
 */
(function () {
  "use strict";
  const ctx = document.body.dataset.ctx || "";
  const $ = (id) => document.getElementById(id);
  const MATERIAS = { CIV: "Civil", FAM: "Familiar", MER: "Mercantil", PEN: "Penal" };
  const ACCIONES = {
    LOGIN: "Inicio de sesión", LOGIN_FALLIDO: "Inicio de sesión fallido", LOGOUT: "Cierre de sesión",
    CAMBIAR_CONTRASENA: "Cambio de contraseña", CREAR_USUARIO: "Registrar usuario", ACTUALIZAR_USUARIO: "Editar usuario",
    BAJA_USUARIO: "Dar de baja usuario", CREAR_SALA: "Registrar sala", ACTUALIZAR_SALA: "Editar sala",
    ELIMINAR_SALA: "Dar de baja sala", ASIGNAR_MAGISTRADO: "Asignar magistrado a sala", ASIGNAR_TOCA: "Asignar toca",
    ACTUALIZAR_CONFIG_VISUAL: "Configuración visual", RECIBIR_TOCA: "Recibir toca"
  };
  const VIEWS = {
    inicio: { view: "inicio", nav: "inicio", title: "Inicio", sub: "Resumen de la carga de trabajo de las salas.", crumb: "Resumen" },
    asignar: { view: "asignar", nav: "asignar", title: "Tocas sin magistrado", sub: "Pasan solas al titular de su sala en cuanto la sala tenga uno.", crumb: "Tocas sin magistrado" },
    salas: { view: "salas", nav: "salas", tab: "salas", title: "Salas y magistrados", sub: "Registre, actualice o dé de baja salas y magistrados.", crumb: "Salas y magistrados" },
    magistrados: { view: "magistrados", nav: "salas", tab: "magistrados", title: "Salas y magistrados", sub: "Registre, actualice o dé de baja salas y magistrados.", crumb: "Salas y magistrados" },
    "sala-nueva": { view: "sala-form", nav: "salas", title: "Registrar sala", sub: "Complete los datos de la nueva sala.", crumb: "Registrar sala" },
    "sala-editar": { view: "sala-form", nav: "salas", title: "Editar sala", sub: "", crumb: "Editar sala" },
    "magistrado-nuevo": { view: "mag-form", nav: "salas", title: "Registrar magistrado", sub: "Complete los datos del nuevo magistrado.", crumb: "Registrar magistrado" },
    "magistrado-editar": { view: "mag-form", nav: "salas", title: "Editar magistrado", sub: "", crumb: "Editar magistrado" },
    bitacora: { view: "bitacora", nav: "bitacora", title: "Bitácora general del sistema", sub: "Registro inalterable de todos los movimientos.", crumb: "Bitácora general del sistema" },
    apariencia: { view: "apariencia", nav: "apariencia", title: "Configuración visual", sub: "Colores institucionales que verán todos los usuarios.", crumb: "Configuración visual" }
  };
  const ENTIDADES = { users: "Usuarios", salas: "Salas", tocas: "Tocas", visual_config: "Configuración visual", ponencias: "Ponencias",
    resoluciones: "Resoluciones", toca_documents: "Documentos" };
  const PAGE = 15;

  let magistrates = [];
  let salas = [];
  let tocas = [];
  let report = { totals: {}, rows: [] };
  let audit = null;
  let auditPage = 1;
  let editing = null;
  let pendingBaja = null;
  let flash = null;

  function esc(value) {
    return String(value ?? "").replace(/[&<>"']/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[ch]);
  }

  async function api(method, path, body) {
    const response = await fetch(ctx + path, {
      method,
      credentials: "same-origin",
      headers: body ? { "Content-Type": "application/json" } : {},
      body: body ? JSON.stringify(body) : undefined
    });
    if (response.status === 401) { // the session ended: back to the shared sign in
      location.href = ctx + "/login";
      throw new Error("Su sesión terminó.");
    }
    let json = null;
    try { json = await response.json(); } catch (e) { json = null; }
    if (!response.ok) {
      const detail = (json && (json.error || json)) || {};
      const error = new Error(detail.message || "No se pudo completar la operación.");
      error.status = response.status;
      throw error;
    }
    return json ? json.data : null;
  }

  // ---- avisos ----

  function notice(message, kind) {
    const box = $("notice");
    box.className = "alert-g " + (kind === "error" ? "alert-error" : kind === "info" ? "alert-info-g" : "alert-success");
    box.replaceChildren();
    if (message instanceof Node) box.appendChild(message); else box.textContent = message;
    window.scrollTo({ top: 0, behavior: "smooth" });
  }
  function clearNotice() { $("notice").className = "alert-g d-none"; }
  window.adminNotice = notice;

  // ---- datos de apoyo ----

  function salaLoad(salaId) {
    const r = report.rows.find((x) => x.salaId === salaId);
    return r ? { active: r.nuevas + r.proximas, total: r.total } : { active: 0, total: 0 };
  }
  function magistrateLoad(id) {
    return report.rows.filter((r) => r.magistradoId === id).reduce((n, r) => n + r.nuevas + r.proximas, 0);
  }
  function salaOf(magistradoId) { return salas.find((s) => s.magistradoTitularId === magistradoId); }
  function maxLoad() { return Math.max(1, ...magistrates.map((m) => magistrateLoad(m.id)), ...salas.map((s) => salaLoad(s.id).active)); }
  function loadBar(n) {
    const pct = Math.round((n / maxLoad()) * 100);
    const level = n === 0 ? "Sin carga" : pct > 66 ? "Alta" : pct > 33 ? "Media" : "Baja";
    return '<div class="load"><span class="load-bar' + (level === "Alta" ? " high" : "") + '"><i style="width:' + pct + '%"></i></span><span class="load-label">' + level + "</span></div>";
  }
  function date(d) {
    if (!d) return "—";
    const p = String(d).slice(0, 10).split("-");
    return p.length === 3 ? p[2] + "/" + p[1] + "/" + p[0] : esc(d);
  }
  function dateTime(d) {
    if (!d) return "—";
    const s = String(d);
    return date(s) + " " + s.slice(11, 19);
  }
  function matches(text, q) { return !q || text.toLowerCase().includes(q.toLowerCase()); }
  function filterValue(name) { return document.querySelector('[data-filter="' + name + '"]').dataset.value || ""; }

  // ---- carga ----

  async function loadAll() {
    const [rep, salaList, magList, tocaList] = await Promise.all([
      api("GET", "/api/v1/admin/tocas/report"),
      api("GET", "/api/v1/admin/salas"),
      api("GET", "/api/v1/admin/magistrates"),
      api("GET", "/api/v1/admin/tocas")
    ]);
    report = rep;
    salas = salaList;
    magistrates = magList;
    tocas = tocaList;
    renderAll();
  }

  function renderAll() {
    renderWorkload();
    renderUnassigned();
    renderSalas();
    renderMagistrates();
  }

  function renderWorkload() {
    const t = report.totals || {};
    const unassigned = tocas.filter(withoutMagistrate).length;
    $("totals").innerHTML = [["Tocas nuevas", t.nuevas], ["Tocas próximas", t.proximas], ["Tocas concluidas", t.concluidas], ["Total de tocas", t.total]]
      .map(([label, value]) => '<div class="stat"><div class="stat-num">' + esc(value ?? 0) + '</div><div class="stat-label">' + esc(label) + "</div></div>").join("")
      + '<a class="stat stat-link" href="#asignar"><div class="stat-num">' + unassigned + '</div><div class="stat-label">Sin magistrado</div></a>';
    $("workloadRows").innerHTML = report.rows.length === 0
      ? '<tr><td colspan="7" class="admin-empty">Todavía no hay salas registradas.</td></tr>'
      : report.rows.map((r) => "<tr><td><strong>" + esc(r.sala) + "</strong></td><td>" + esc(r.magistrado || "Sin magistrado") + '</td><td class="num">'
        + esc(r.nuevas) + '</td><td class="num">' + esc(r.proximas) + '</td><td class="num">' + esc(r.concluidas)
        + '</td><td class="num"><strong>' + esc(r.total) + "</strong></td><td>" + loadBar(r.nuevas + r.proximas) + "</td></tr>").join("");
  }

  /** Active magistrates without a sala (a magistrate holds one sala and does not change it), plus the selected one. */
  function magistrateOptions(selected, empty) {
    return '<option value="">' + esc(empty) + "</option>" + magistrates.filter((m) => m.active && (m.id === selected || !salaOf(m.id)))
      .map((m) => '<option value="' + esc(m.id) + '"' + (m.id === selected ? " selected" : "") + ">" + esc(m.fullName) + "</option>").join("");
  }

  function withoutMagistrate(t) {
    if (t.estado === "CONCLUIDA") return false;
    if (t.magistradoId == null) return true;
    const m = magistrates.find((x) => x.id === t.magistradoId);
    return !!m && !m.active;
  }
  function renderUnassigned() {
    const list = tocas.filter(withoutMagistrate);
    $("unassignedCount").textContent = list.length + (list.length === 1 ? " toca" : " tocas");
    $("unassignedRows").innerHTML = list.length === 0
      ? '<tr><td colspan="7" class="admin-empty">Todas las tocas tienen magistrado.</td></tr>'
      : list.map((t) => "<tr><td><strong>" + esc(t.folio) + "</strong></td><td>" + esc(t.expedienteOrigen) + "</td><td>" + esc(MATERIAS[t.materia] || t.materia)
        + "</td><td>" + esc(t.salaNombre) + "</td><td>" + date(t.fechaRecepcion) + "</td><td>Sin magistrado titular</td>"
        + '<td class="text-end"><a class="btn btn-dark-g btn-row" href="#sala-editar/' + esc(t.salaId) + '">Asignar titular a la sala</a></td></tr>').join("");
  }

  function renderSalas() {
    const q = $("salaSearch").value.trim();
    const estado = filterValue("salaEstado");
    const list = salas.filter((s) => (!estado || s.estado === estado)
      && matches([s.nombre, s.ubicacion, s.magistradoTitularNombre, MATERIAS[s.materia]].join(" "), q));
    $("salaCount").textContent = list.length + (list.length === 1 ? " sala" : " salas");
    $("salaRows").innerHTML = list.length === 0
      ? '<tr><td colspan="7" class="admin-empty">' + (salas.length === 0 ? "Todavía no hay salas. Registre la primera con «Registrar sala»." : "No hay salas con esos filtros.") + "</td></tr>"
      : list.map((s) => "<tr><td><strong>" + esc(s.nombre) + "</strong><small>" + esc(MATERIAS[s.materia] || s.materia) + " · " + esc(s.distrito) + "</small></td><td>"
        + esc(s.ubicacion || "—") + "</td><td>" + esc(s.magistradoTitularNombre || "Sin magistrado") + "</td><td>"
        + (s.estado === "OCUPADA" ? '<span class="tag tag-tan">Ocupada</span>' : '<span class="tag tag-green tag-dot">Disponible</span>')
        + '</td><td class="num">' + salaLoad(s.id).active + "</td><td>" + date(s.fechaLibre) + '</td><td class="text-end row-links">'
        + '<a href="#sala-editar/' + esc(s.id) + '">Editar</a> · <button type="button" class="link-btn" data-baja-sala="' + esc(s.id) + '">Dar de baja</button></td></tr>').join("");
  }

  function renderMagistrates() {
    const q = $("magSearch").value.trim();
    const estado = filterValue("magEstado");
    const list = magistrates.filter((m) => (!estado || (estado === "ACTIVO") === m.active)
      && matches([m.fullName, m.email, (salaOf(m.id) || {}).nombre].join(" "), q));
    $("magCount").textContent = list.length + (list.length === 1 ? " magistrado" : " magistrados");
    $("magRows").innerHTML = list.length === 0
      ? '<tr><td colspan="6" class="admin-empty">' + (magistrates.length === 0 ? "Todavía no hay magistrados. Registre el primero con «Registrar magistrado»." : "No hay magistrados con esos filtros.") + "</td></tr>"
      : list.map((m) => {
        const sala = salaOf(m.id);
        const load = magistrateLoad(m.id);
        return "<tr><td><strong>" + esc(m.fullName) + "</strong><small>" + esc(m.email) + "</small></td><td>" + esc(sala ? sala.nombre : "Sin sala") + "</td><td>"
          + (m.active ? '<span class="tag tag-green tag-dot">Activo</span>' : '<span class="tag tag-sage">De baja</span>')
          + '</td><td class="num">' + load + "</td><td>" + (m.active ? loadBar(load) : "—") + '</td><td class="text-end row-links">'
          + '<a href="#magistrado-editar/' + esc(m.id) + '">Editar</a>'
          + (m.active ? ' · <button type="button" class="link-btn" data-baja-mag="' + esc(m.id) + '">Dar de baja</button>' : "") + "</td></tr>";
      }).join("");
  }

  // ---- bitácora ----

  async function loadAudit() {
    const response = await fetch(ctx + "/admin?audit", { credentials: "same-origin" });
    if (response.status === 401) { location.href = ctx + "/login"; return; }
    const json = await response.json();
    audit = json.data || [];
    const codes = [...new Set(audit.map((a) => a.accion))].sort((a, b) => label(a).localeCompare(label(b)));
    $("auditActions").innerHTML = '<li><button type="button" class="dropdown-item js-filter-option active" data-value="">Todas las acciones</button></li>'
      + codes.map((c) => '<li><button type="button" class="dropdown-item js-filter-option" data-value="' + esc(c) + '">' + esc(label(c)) + "</button></li>").join("");
    renderAudit();
  }
  function label(code) {
    return ACCIONES[code] || String(code || "").toLowerCase().replace(/_/g, " ").replace(/^./, (c) => c.toUpperCase());
  }
  function renderAudit() {
    if (!audit) return;
    const q = $("auditSearch").value.trim();
    const accion = filterValue("auditAccion");
    const list = audit.filter((a) => (!accion || a.accion === accion) && matches([a.userEmail, a.detalle, a.toca, ENTIDADES[a.entidad], label(a.accion)].join(" "), q));
    const pages = Math.max(1, Math.ceil(list.length / PAGE));
    auditPage = Math.min(auditPage, pages);
    const from = (auditPage - 1) * PAGE;
    const rows = list.slice(from, from + PAGE);
    $("auditRows").innerHTML = rows.length === 0
      ? '<tr><td colspan="5" class="admin-empty">No hay movimientos con esos filtros.</td></tr>'
      : rows.map((a) => "<tr><td><strong>" + dateTime(a.fechaHora) + "</strong></td><td>" + esc(a.userEmail ? a.userEmail.split("@")[0] : "sistema")
        + "</td><td>" + esc(label(a.accion)) + "</td><td>" + esc(a.toca || "—") + '</td><td class="audit-detail">' + esc(a.detalle || "—") + "</td></tr>").join("");
    $("auditCount").textContent = list.length === 0 ? "Sin movimientos"
      : "Mostrando " + (from + 1) + "–" + (from + rows.length) + " de " + list.length.toLocaleString("es-MX") + " movimientos";
    let pager = "";
    if (pages > 1) {
      const start = Math.max(1, Math.min(auditPage - 2, pages - 4));
      for (let p = start; p <= Math.min(pages, start + 4); p++) {
        pager += '<button type="button" class="pg' + (p === auditPage ? " active" : "") + '" data-page="' + p + '">' + p + "</button>";
      }
    }
    $("auditPager").innerHTML = pager;
  }

  // ---- secciones ----

  function route() {
    const hash = (location.hash || "#inicio").slice(1);
    const [key, id] = hash.split("/");
    const v = VIEWS[key] || VIEWS.inicio;
    if (!flash) clearNotice();
    document.querySelectorAll(".admin-view").forEach((s) => { s.hidden = s.dataset.view !== v.view; });
    document.querySelectorAll("[data-nav]").forEach((a) => {
      const on = a.dataset.nav === v.nav;
      a.classList.toggle("active", on);
      if (on) a.setAttribute("aria-current", "page"); else a.removeAttribute("aria-current");
    });
    document.querySelector(".admin-tabs-row").hidden = !v.tab;
    document.querySelectorAll("[data-tab]").forEach((a) => a.classList.toggle("active", a.dataset.tab === v.tab));
    document.querySelectorAll(".admin-actions").forEach((a) => { a.hidden = a.dataset.for !== v.view; });
    let sub = v.sub;
    if (key === "sala-nueva" || key === "sala-editar") sub = openSalaForm(key === "sala-editar" ? Number(id) : null) || sub;
    if (key === "magistrado-nuevo" || key === "magistrado-editar") sub = openMagForm(key === "magistrado-editar" ? Number(id) : null) || sub;
    if (v.view === "bitacora" && audit === null) loadAudit().catch((e) => notice(e.message, "error"));
    document.querySelector(".page-title").textContent = v.title;
    let p = document.querySelector(".page-sub");
    if (!p) {
      p = document.createElement("p");
      p.className = "page-sub";
      document.querySelector(".page-head-text").appendChild(p);
    }
    p.textContent = sub;
    $("crumbCurrent").textContent = v.crumb;
    document.title = v.title + " · SSCT";
    if (flash) { notice(flash.message, flash.kind); flash = null; }
  }

  /** Goes to a section and shows the message there. */
  function go(hash, message, kind) {
    flash = { message, kind };
    if (location.hash === hash) route(); else location.hash = hash;
  }

  // ---- formularios ----

  function clearErrors(form) {
    form.querySelectorAll(".field-error").forEach((e) => { e.textContent = ""; });
    form.querySelectorAll(".is-error").forEach((e) => e.classList.remove("is-error"));
  }
  function fieldError(id, message) {
    $(id).classList.add("is-error");
    document.querySelector('[data-error="' + id + '"]').textContent = message;
  }

  function openSalaForm(id) {
    const form = $("salaForm");
    clearErrors(form);
    form.reset();
    editing = id ? salas.find((s) => s.id === id) : null;
    if (id && !editing) {
      location.hash = "#salas";
      return null;
    }
    const titular = editing ? editing.magistradoTitularId : null;
    $("salaTitular").innerHTML = magistrateOptions(titular, "Sin magistrado por ahora");
    $("salaTitular").disabled = !!titular;
    $("salaTitularHint").textContent = titular
      ? "El magistrado titular no cambia de sala. La sala solo queda libre si el magistrado se da de baja."
      : "Solo aparecen los magistrados activos que aún no tienen sala. Al asignarlo recibe las tocas de la sala que no tienen magistrado.";
    $("salaBaja").hidden = !editing;
    const side = $("salaSide");
    if (editing) {
      const parts = (editing.ubicacion || "").split(" · ");
      $("salaNombre").value = editing.nombre;
      $("salaEdificio").value = parts[0] || "";
      $("salaPiso").value = parts[1] || "";
      $("salaReferencia").value = parts.slice(2).join(" · ");
      $("salaMateria").value = editing.materia;
      $("salaDistrito").value = editing.distrito;
      form.querySelector('input[name="salaEstado"][value="' + editing.estado + '"]').checked = true;
      $("salaFechaLibre").value = editing.fechaLibre || "";
      $("salaSideTitle").textContent = "INFORMACIÓN";
      side.innerHTML = '<p class="kv"><span>Tocas activas</span><strong>' + salaLoad(editing.id).active + "</strong></p>"
        + '<p class="kv"><span>Total de tocas</span><strong>' + salaLoad(editing.id).total + "</strong></p>"
        + '<p class="kv"><span>Próxima fecha libre para ponencias</span><strong>' + date(editing.fechaLibre) + "</strong></p>"
        + "<p>Las salas no se relacionan con juzgados. Los campos con * son obligatorios.</p>";
      return editing.nombre;
    }
    $("salaSideTitle").textContent = "IMPORTANTE";
    side.innerHTML = "<p>Las salas no se relacionan con juzgados. El juzgado solo es el origen de una toca. Los campos con * son obligatorios.</p>";
    return null;
  }

  $("salaForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = $("salaForm");
    clearErrors(form);
    const nombre = $("salaNombre").value.trim();
    const edificio = $("salaEdificio").value.trim();
    let ok = true;
    if (!nombre) { fieldError("salaNombre", "Este campo es obligatorio."); ok = false; }
    if (!edificio) { fieldError("salaEdificio", "Escriba al menos el edificio."); ok = false; }
    if (!ok) return;
    const titular = $("salaTitular").value;
    const body = {
      nombre,
      ubicacion: [edificio, $("salaPiso").value.trim(), $("salaReferencia").value.trim()].filter(Boolean).join(" · "),
      materia: $("salaMateria").value,
      distrito: $("salaDistrito").value,
      magistradoTitularId: titular ? Number(titular) : null,
      estado: form.querySelector('input[name="salaEstado"]:checked').value,
      fechaLibre: $("salaFechaLibre").value || null
    };
    try {
      if (editing) await api("PUT", "/api/v1/admin/salas/" + editing.id, body);
      else await api("POST", "/api/v1/admin/salas", body);
      await loadAll();
      go("#salas", editing ? "Los datos de la sala quedaron actualizados." : "La sala quedó registrada.");
    } catch (e) {
      notice(e.message, "error");
    }
  });

  function openMagForm(id) {
    const form = $("magForm");
    clearErrors(form);
    form.reset();
    editing = id ? magistrates.find((m) => m.id === id) : null;
    if (id && !editing) {
      location.hash = "#magistrados";
      return null;
    }
    const current = editing ? salaOf(editing.id) : null;
    // one sala per magistrate, fixed: only free salas are offered, and once assigned it no longer changes
    $("magSala").innerHTML = '<option value="">Sin sala asignada</option>' + salas
      .filter((s) => !s.magistradoTitularId || (current && current.id === s.id))
      .map((s) => '<option value="' + esc(s.id) + '"' + (current && current.id === s.id ? " selected" : "") + ">" + esc(s.nombre) + "</option>").join("");
    $("magSala").disabled = !!current;
    $("magSalaHint").textContent = current
      ? "Un magistrado no cambia de sala. Para liberar la sala, dé de baja al magistrado."
      : "Solo aparecen las salas sin titular. Una vez asignada, la sala ya no cambia.";
    $("magEstadoField").hidden = !editing;
    $("magBaja").hidden = !editing || !editing.active;
    if (editing) {
      $("magName").value = editing.fullName;
      $("magEmail").value = editing.email;
      form.querySelector('input[name="magEstado"][value="' + (editing.active ? "ACTIVO" : "BAJA") + '"]').checked = true;
      $("magSide").innerHTML = '<p class="kv"><span>Tocas activas</span><strong>' + magistrateLoad(editing.id) + "</strong></p>"
        + '<p class="kv"><span>Registrado</span><strong>' + date(editing.createdAt) + "</strong></p>"
        + "<p>El correo es su usuario de acceso. Si lo cambia, avísele: entrará con el correo nuevo y la misma contraseña.</p>";
      return editing.fullName;
    }
    $("magSide").innerHTML = "<p>El correo será su usuario de acceso. Al registrarlo se genera una contraseña temporal que se muestra una sola vez; el magistrado la cambia al entrar. Los campos con * son obligatorios.</p>";
    return null;
  }

  $("magForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = $("magForm");
    clearErrors(form);
    const fullName = $("magName").value.trim();
    const email = $("magEmail").value.trim();
    let ok = true;
    if (!fullName) { fieldError("magName", "Este campo es obligatorio."); ok = false; }
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)) { fieldError("magEmail", "Escriba un correo electrónico válido."); ok = false; }
    if (!ok) return;
    const salaId = $("magSala").value ? Number($("magSala").value) : null;
    try {
      let id;
      let temporary = null;
      if (editing) {
        const active = form.querySelector('input[name="magEstado"]:checked').value === "ACTIVO";
        await api("PUT", "/api/v1/admin/magistrates/" + editing.id, { fullName, email, active });
        id = editing.id;
        if (!active) { // de baja: deja de ser titular (lo hace el servidor)
          await loadAll();
          go("#magistrados", "El magistrado quedó dado de baja.");
          return;
        }
      } else {
        const created = await api("POST", "/api/v1/admin/magistrates", { fullName, email });
        id = created.user.id;
        temporary = created.temporaryPassword;
      }
      const current = salaOf(id);
      if (salaId && !current) {
        await api("PUT", "/api/v1/admin/magistrates/" + id + "/assign", { salaId });
      }
      await loadAll();
      const back = "#magistrados";
      if (temporary) {
        const message = document.createElement("div");
        message.append("Se registró a " + fullName + ". Entréguele su contraseña temporal; no se volverá a mostrar: ");
        const code = document.createElement("code");
        code.className = "temp-password";
        code.textContent = temporary;
        message.appendChild(code);
        go(back, message);
      } else {
        go(back, "Los datos del magistrado quedaron actualizados.");
      }
    } catch (e) {
      notice(e.message, "error");
    }
  });

  // ---- dar de baja ----

  function askBaja(kind, id) {
    const modal = bootstrap.Modal.getOrCreateInstance($("bajaModal"));
    const warn = $("bajaWarn");
    const confirm = $("bajaConfirm");
    warn.hidden = true;
    confirm.disabled = false;
    if (kind === "sala") {
      const s = salas.find((x) => x.id === id);
      const load = salaLoad(id);
      $("bajaTitle").textContent = "Dar de baja la sala";
      $("bajaText").textContent = "¿Desea dar de baja la " + s.nombre + "? Dejará de aparecer en el reporte a Oficialía de Partes.";
      if (load.total > 0) {
        warn.textContent = "La sala tiene " + load.total + (load.total === 1 ? " toca registrada" : " tocas registradas") + ", así que no se puede dar de baja: "
          + "su historial debe conservarse. Márquela como «Ocupada» para que se agenden fechas más lejanas. Ninguna toca será rechazada.";
        warn.hidden = false;
        confirm.disabled = true;
      }
    } else {
      const m = magistrates.find((x) => x.id === id);
      const load = magistrateLoad(id);
      $("bajaTitle").textContent = "Dar de baja al magistrado";
      $("bajaText").textContent = "¿Desea dar de baja a " + m.fullName + "? Ya no podrá iniciar sesión y dejará de ser titular de su sala.";
      if (load > 0) {
        warn.textContent = "Tiene " + load + (load === 1 ? " toca activa" : " tocas activas") + ". Pasarán al magistrado que se asigne después como titular de su sala. Ninguna toca será rechazada.";
        warn.hidden = false;
      }
    }
    pendingBaja = { kind, id };
    modal.show();
  }

  $("bajaConfirm").addEventListener("click", async () => {
    if (!pendingBaja) return;
    const { kind, id } = pendingBaja;
    bootstrap.Modal.getOrCreateInstance($("bajaModal")).hide();
    try {
      await api("DELETE", (kind === "sala" ? "/api/v1/admin/salas/" : "/api/v1/admin/magistrates/") + id);
      await loadAll();
      go(kind === "sala" ? "#salas" : "#magistrados", kind === "sala" ? "La sala quedó dada de baja." : "El magistrado quedó dado de baja.");
    } catch (e) {
      notice(e.message, "error");
    }
    pendingBaja = null;
  });
  $("salaBaja").addEventListener("click", () => editing && askBaja("sala", editing.id));
  $("magBaja").addEventListener("click", () => editing && askBaja("mag", editing.id));

  // ---- clics generales ----

  document.addEventListener("click", async (event) => {
    const option = event.target.closest(".js-filter-option");
    if (option) {
      const drop = option.closest("[data-filter]");
      drop.dataset.value = option.dataset.value;
      drop.querySelector(".js-filter-label").textContent = option.textContent;
      drop.querySelectorAll(".js-filter-option").forEach((o) => o.classList.toggle("active", o === option));
      auditPage = 1;
      renderSalas();
      renderMagistrates();
      renderAudit();
      return;
    }
    const page = event.target.closest("[data-page]");
    if (page) { auditPage = Number(page.dataset.page); renderAudit(); return; }
    const bajaSala = event.target.closest("[data-baja-sala]");
    if (bajaSala) { askBaja("sala", Number(bajaSala.dataset.bajaSala)); return; }
    const bajaMag = event.target.closest("[data-baja-mag]");
    if (bajaMag) { askBaja("mag", Number(bajaMag.dataset.bajaMag)); return; }
  });
  ["salaSearch", "magSearch"].forEach((id) => $(id).addEventListener("input", () => { renderSalas(); renderMagistrates(); }));
  $("auditSearch").addEventListener("input", () => { auditPage = 1; renderAudit(); });

  window.addEventListener("hashchange", route);
  loadAll()
    .then(() => { $("loading").hidden = true; route(); })
    .catch((e) => { $("loading").hidden = true; route(); notice(e.message, "error"); });
})();
