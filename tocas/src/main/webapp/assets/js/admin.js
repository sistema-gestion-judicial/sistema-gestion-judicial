/*
 * Pantalla del administrador de Tocas (/admin). Trabaja con /api/v1/auth y /api/v1/admin, que revisan el rol.
 * Todo lo que viene del servidor se escribe con textContent o esc(), nunca como HTML sin escapar.
 */
(function () {
  "use strict";
  const ctx = document.body.dataset.ctx || "";
  const $ = (id) => document.getElementById(id);
  const MATERIAS = { CIV: "Civil", FAM: "Familiar", MER: "Mercantil", PEN: "Penal" };
  const ESTADOS = { NUEVA: "Nueva", PROXIMA: "Próxima", CONCLUIDA: "Concluida" };
  let typedPassword = null;
  let magistrates = [];
  let salas = [];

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
    let json = null;
    try { json = await response.json(); } catch (e) { json = null; }
    if (!response.ok) {
      const detail = (json && (json.error || json)) || {};
      const error = new Error(detail.message || "No se pudo completar la operación.");
      error.status = response.status;
      error.code = detail.code;
      throw error;
    }
    return json ? json.data : null;
  }

  function show(section) {
    ["signIn", "changePassword", "app"].forEach((id) => { $(id).hidden = id !== section; });
  }

  function notice(message, kind) {
    const box = $("notice");
    box.className = "alert alert-" + (kind || "success");
    box.replaceChildren();
    if (message instanceof Node) box.appendChild(message); else box.textContent = message;
  }

  function clearNotice() { $("notice").className = "alert d-none"; }

  // ---- sesión ----

  async function start() {
    let me;
    try {
      me = await api("GET", "/api/v1/auth/me");
    } catch (e) {
      show("signIn");
      return;
    }
    await enter(me, false);
  }

  async function enter(me, mustChange) {
    if (me.role !== "ADMIN_TOCAS") {
      show("signIn");
      $("signInError").textContent = "Esta pantalla es para el administrador de Tocas.";
      await api("POST", "/api/v1/auth/logout").catch(() => {});
      return;
    }
    $("whoami").textContent = me.fullName + " · " + me.email;
    if (mustChange) {
      askForNewPassword();
      return;
    }
    try {
      await loadAll();
      show("app");
    } catch (e) {
      if (e.code === "PASSWORD_CHANGE_REQUIRED") askForNewPassword(); else throw e;
    }
  }

  function askForNewPassword() {
    $("currentWrap").hidden = typedPassword !== null;
    show("changePassword");
  }

  $("signInForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    $("signInError").textContent = "";
    const email = $("email").value.trim();
    const password = $("password").value;
    if (!email || !password) {
      $("signInError").textContent = "Escriba su correo y su contraseña.";
      return;
    }
    try {
      const me = await api("POST", "/api/v1/auth/login", { email, password });
      typedPassword = password;
      $("password").value = "";
      await enter(me, me.mustChangePassword === true);
    } catch (e) {
      $("signInError").textContent = e.message;
    }
  });

  $("changeForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    $("changeError").textContent = "";
    const next = $("newPassword").value;
    if (next !== $("confirmPassword").value) {
      $("changeError").textContent = "Las dos contraseñas no coinciden.";
      return;
    }
    const current = typedPassword !== null ? typedPassword : $("currentPassword").value;
    try {
      await api("POST", "/api/v1/auth/password", { currentPassword: current, newPassword: next });
      typedPassword = null;
      $("changeForm").reset();
      await loadAll();
      show("app");
      notice("Su contraseña quedó actualizada.");
    } catch (e) {
      $("changeError").textContent = e.message;
    }
  });

  $("signOut").addEventListener("click", async () => {
    await api("POST", "/api/v1/auth/logout").catch(() => {});
    typedPassword = null;
    show("signIn");
  });

  // ---- pestañas ----

  document.querySelectorAll(".admin-tabs button").forEach((tab) => {
    tab.addEventListener("click", () => {
      document.querySelectorAll(".admin-tabs button").forEach((t) => t.classList.toggle("active", t === tab));
      document.querySelectorAll(".admin-panel").forEach((p) => { p.hidden = p.dataset.panel !== tab.dataset.tab; });
      clearNotice();
    });
  });

  async function loadAll() {
    const [report, salaList, magList, tocas] = await Promise.all([
      api("GET", "/api/v1/admin/tocas/report"),
      api("GET", "/api/v1/admin/salas"),
      api("GET", "/api/v1/admin/magistrates"),
      api("GET", "/api/v1/admin/tocas")
    ]);
    salas = salaList;
    magistrates = magList;
    renderWorkload(report);
    renderSalas();
    renderMagistrates();
    renderUnassigned(tocas.filter((t) => t.magistradoId == null && t.estado !== "CONCLUIDA"));
  }

  function renderWorkload(report) {
    const t = report.totals;
    $("totals").innerHTML = [["Nuevas", t.nuevas], ["Próximas", t.proximas], ["Concluidas", t.concluidas], ["Total", t.total]]
      .map(([label, value]) => '<div class="admin-card"><div class="label">' + esc(label) + '</div><div class="value">' + esc(value) + "</div></div>")
      .join("");
    $("workloadRows").innerHTML = report.rows.length === 0
      ? '<tr><td colspan="6" class="text-muted">Todavía no hay salas registradas.</td></tr>'
      : report.rows.map((r) => "<tr><td>" + esc(r.sala) + "</td><td>" + esc(r.magistrado || "Sin magistrado") + '</td><td class="num">'
        + esc(r.nuevas) + '</td><td class="num">' + esc(r.proximas) + '</td><td class="num">' + esc(r.concluidas)
        + '</td><td class="num"><strong>' + esc(r.total) + "</strong></td></tr>").join("");
  }

  function activeMagistrateOptions(selected) {
    return '<option value="">Sin asignar</option>' + magistrates.filter((m) => m.active)
      .map((m) => '<option value="' + esc(m.id) + '"' + (m.id === selected ? " selected" : "") + ">" + esc(m.fullName) + "</option>").join("");
  }

  function renderSalas() {
    $("salaTitular").innerHTML = activeMagistrateOptions(null);
    $("salaRows").innerHTML = salas.length === 0
      ? '<tr><td colspan="5" class="text-muted">Todavía no hay salas.</td></tr>'
      : salas.map((s) => "<tr><td>" + esc(s.nombre) + (s.ubicacion ? '<div class="small text-muted">' + esc(s.ubicacion) + "</div>" : "")
        + "</td><td>" + esc(MATERIAS[s.materia] || s.materia) + "</td><td>" + esc(s.distrito) + "</td><td>"
        + esc(s.magistradoTitularNombre || "Sin titular") + "</td><td>" + esc(s.estado) + "</td></tr>").join("");
  }

  function renderMagistrates() {
    $("magRows").innerHTML = magistrates.length === 0
      ? '<tr><td colspan="4" class="text-muted">Todavía no hay magistrados.</td></tr>'
      : magistrates.map((m) => "<tr><td>" + esc(m.fullName) + "</td><td>" + esc(m.email) + "</td><td>"
        + (m.active ? "Activo" : "De baja") + "</td><td class=\"text-end\">"
        + (m.active ? '<button type="button" class="btn btn-link btn-sm text-danger" data-deactivate="' + esc(m.id) + '">Dar de baja</button>' : "")
        + "</td></tr>").join("");
  }

  function renderUnassigned(tocas) {
    $("unassignedRows").innerHTML = tocas.length === 0
      ? '<tr><td colspan="7" class="text-muted">No hay tocas por asignar.</td></tr>'
      : tocas.map((t) => "<tr><td>" + esc(t.folio) + "</td><td>" + esc(t.expedienteOrigen) + "</td><td>" + esc(MATERIAS[t.materia] || t.materia)
        + "</td><td>" + esc(t.salaNombre) + "</td><td>" + esc(t.fechaRecepcion) + '</td><td><select class="form-select form-select-sm" data-toca="'
        + esc(t.id) + '">' + activeMagistrateOptions(null) + '</select></td><td><button type="button" class="btn btn-dark-g btn-sm" data-assign="'
        + esc(t.id) + '" data-sala="' + esc(t.salaId) + '">Asignar</button></td></tr>').join("");
  }

  // ---- acciones ----

  $("salaForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const titular = $("salaTitular").value;
    try {
      await api("POST", "/api/v1/admin/salas", {
        nombre: $("salaNombre").value.trim(),
        ubicacion: $("salaUbicacion").value.trim() || null,
        materia: $("salaMateria").value,
        distrito: $("salaDistrito").value,
        magistradoTitularId: titular ? Number(titular) : null
      });
      $("salaForm").reset();
      await loadAll();
      notice("La sala quedó registrada.");
    } catch (e) {
      notice(e.message, "warning");
    }
  });

  $("magForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const created = await api("POST", "/api/v1/admin/magistrates", { fullName: $("magName").value.trim(), email: $("magEmail").value.trim() });
      $("magForm").reset();
      await loadAll();
      const message = document.createElement("div");
      message.append("Se registró a " + created.user.fullName + ". Entréguele su contraseña temporal; no se volverá a mostrar: ");
      const code = document.createElement("code");
      code.className = "temp-password";
      code.textContent = created.temporaryPassword;
      message.appendChild(code);
      notice(message);
    } catch (e) {
      notice(e.message, "warning");
    }
  });

  document.addEventListener("click", async (event) => {
    const deactivate = event.target.closest("[data-deactivate]");
    const assign = event.target.closest("[data-assign]");
    try {
      if (deactivate) {
        await api("DELETE", "/api/v1/admin/magistrates/" + deactivate.dataset.deactivate);
        await loadAll();
        notice("El magistrado quedó dado de baja.");
      } else if (assign) {
        const select = document.querySelector('select[data-toca="' + assign.dataset.assign + '"]');
        if (!select.value) {
          notice("Seleccione un magistrado para la toca.", "warning");
          return;
        }
        await api("PUT", "/api/v1/admin/tocas/" + assign.dataset.assign + "/assignment",
          { salaId: Number(assign.dataset.sala), magistradoId: Number(select.value) });
        await loadAll();
        notice("La toca quedó asignada.");
      }
    } catch (e) {
      notice(e.message, "warning");
    }
  });

  start();
})();
