<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Administración · SSCT</title>
  <link href="https://fonts.googleapis.com/css2?family=Merriweather:wght@400;700&family=Roboto:wght@400;500;700&display=swap" rel="stylesheet">
  <link rel="stylesheet" href="${ctx}/webjars/bootstrap/5.3.3/css/bootstrap.min.css">
  <link rel="stylesheet" href="${ctx}/assets/css/styles.css?v=${requestScope.assetV}">
  <link rel="stylesheet" href="${ctx}/assets/css/admin.css">
</head>
<body class="admin-body" data-ctx="${ctx}">

<%-- Sign in, with the same API the magistrates' screens use --%>
<section id="signIn" class="login-split" hidden>
  <aside class="login-left">
    <span class="logo-box logo-lg" role="img" aria-label="Tocas"><img src="${pageContext.request.contextPath}/assets/img/figma/logo-balanza.svg" width="60" height="60" alt=""></span>
    <div class="login-hero">
      <span class="accent-line"></span>
      <h2>Sistema de Seguimiento y Control de Tocas</h2>
      <small>Administración</small>
      <p>Salas, magistrados y carga de trabajo de la segunda instancia.</p>
    </div>
    <div class="login-foot"><p>Acceso exclusivo para el administrador de Tocas.</p></div>
  </aside>
  <section class="login-right">
    <div class="login-card">
      <h1>Iniciar sesión</h1>
      <form id="signInForm" novalidate>
        <label class="mini-label" for="email">Correo electrónico</label>
        <input class="field" type="email" id="email" name="email" autocomplete="username" required>
        <label class="mini-label mt-3" for="password">Contraseña</label>
        <input class="field" type="password" id="password" name="password" autocomplete="current-password" required>
        <div class="login-row"><span class="login-error" id="signInError" role="alert"></span></div>
        <button type="submit" class="btn btn-dark-g w-100 mt-2">Entrar</button>
      </form>
      <p class="mt-3 small text-muted">¿Es magistrado? Entre por <a class="link-g" href="${ctx}/login">la pantalla de magistrados</a>.</p>
    </div>
  </section>
</section>

<%-- Temporary password: it must be changed before anything else --%>
<section id="changePassword" class="login-split" hidden>
  <aside class="login-left">
    <span class="logo-box logo-lg" role="img" aria-label="Tocas"><img src="${pageContext.request.contextPath}/assets/img/figma/logo-balanza.svg" width="60" height="60" alt=""></span>
    <div class="login-hero"><span class="accent-line"></span><h2>Cambie su contraseña</h2></div>
  </aside>
  <section class="login-right">
    <div class="login-card">
      <h1>Contraseña temporal</h1>
      <p class="login-intro">Escriba una contraseña propia para continuar: 8 caracteres o más, con letras y números.</p>
      <form id="changeForm" novalidate autocomplete="off">
        <div id="currentWrap" hidden>
          <label class="mini-label" for="currentPassword">Contraseña temporal</label>
          <input class="field" type="password" id="currentPassword" autocomplete="current-password">
        </div>
        <label class="mini-label mt-3" for="newPassword">Contraseña nueva</label>
        <input class="field" type="password" id="newPassword" autocomplete="new-password" required>
        <label class="mini-label mt-3" for="confirmPassword">Repita la contraseña</label>
        <input class="field" type="password" id="confirmPassword" autocomplete="new-password" required>
        <div class="login-row"><span class="login-error" id="changeError" role="alert"></span></div>
        <button type="submit" class="btn btn-dark-g w-100 mt-2">Guardar y continuar</button>
      </form>
    </div>
  </section>
</section>

<%-- The administration --%>
<div id="app" class="admin-shell" hidden>
  <header class="admin-top">
    <div>
      <h1 class="admin-title">Administración de Tocas</h1>
      <p class="admin-sub" id="whoami"></p>
    </div>
    <button type="button" class="btn btn-outline-dark btn-sm" id="signOut">Cerrar sesión</button>
  </header>

  <nav class="admin-tabs" role="tablist">
    <button type="button" role="tab" class="active" data-tab="workload">Carga de trabajo</button>
    <button type="button" role="tab" data-tab="unassigned">Tocas por asignar</button>
    <button type="button" role="tab" data-tab="salas">Salas</button>
    <button type="button" role="tab" data-tab="magistrates">Magistrados</button>
  </nav>

  <div class="alert d-none" id="notice" role="status"></div>

  <section class="admin-panel" data-panel="workload">
    <p class="text-muted small">Cuántas tocas tiene cada sala y cada magistrado. No muestra el contenido de las tocas.</p>
    <div class="admin-cards" id="totals"></div>
    <table class="table admin-table">
      <thead><tr><th>Sala</th><th>Magistrado</th><th class="num">Nuevas</th><th class="num">Próximas</th><th class="num">Concluidas</th><th class="num">Total</th></tr></thead>
      <tbody id="workloadRows"></tbody>
    </table>
  </section>

  <section class="admin-panel" data-panel="unassigned" hidden>
    <p class="text-muted small">Tocas que llegaron de Oficialía y todavía no tienen magistrado ponente.</p>
    <table class="table admin-table">
      <thead><tr><th>Folio</th><th>Expediente</th><th>Materia</th><th>Sala</th><th>Recibida</th><th>Magistrado</th><th></th></tr></thead>
      <tbody id="unassignedRows"></tbody>
    </table>
  </section>

  <section class="admin-panel" data-panel="salas" hidden>
    <form class="admin-form" id="salaForm" novalidate>
      <h2>Registrar sala</h2>
      <div class="row g-2">
        <div class="col-md-4"><label class="form-label" for="salaNombre">Nombre *</label><input class="form-control" id="salaNombre" required maxlength="100"></div>
        <div class="col-md-3"><label class="form-label" for="salaUbicacion">Ubicación</label><input class="form-control" id="salaUbicacion" maxlength="150"></div>
        <div class="col-md-2"><label class="form-label" for="salaMateria">Materia *</label>
          <select class="form-select" id="salaMateria"><option value="CIV">Civil</option><option value="FAM">Familiar</option><option value="MER">Mercantil</option><option value="PEN">Penal</option></select></div>
        <div class="col-md-3"><label class="form-label" for="salaDistrito">Distrito judicial *</label>
          <select class="form-select" id="salaDistrito">
            <option value="CVA">Cuernavaca (CVA)</option><option value="YAU">Yautepec (YAU)</option>
            <option value="JOJ">Jojutla (JOJ)</option><option value="CUA">Cuautla (CUA)</option>
          </select></div>
        <div class="col-md-4"><label class="form-label" for="salaTitular">Magistrado titular</label><select class="form-select" id="salaTitular"></select></div>
      </div>
      <button type="submit" class="btn btn-dark-g btn-sm mt-3">Registrar sala</button>
    </form>
    <table class="table admin-table">
      <thead><tr><th>Sala</th><th>Materia</th><th>Distrito</th><th>Titular</th><th>Estado</th></tr></thead>
      <tbody id="salaRows"></tbody>
    </table>
  </section>

  <section class="admin-panel" data-panel="magistrates" hidden>
    <form class="admin-form" id="magForm" novalidate>
      <h2>Registrar magistrado</h2>
      <div class="row g-2">
        <div class="col-md-5"><label class="form-label" for="magName">Nombre completo *</label><input class="form-control" id="magName" required maxlength="150"></div>
        <div class="col-md-5"><label class="form-label" for="magEmail">Correo electrónico *</label><input class="form-control" type="email" id="magEmail" required maxlength="150"></div>
      </div>
      <button type="submit" class="btn btn-dark-g btn-sm mt-3">Registrar magistrado</button>
      <p class="small text-muted mt-2 mb-0">Se genera una contraseña temporal que se muestra una sola vez; el magistrado la cambia al entrar.</p>
    </form>
    <table class="table admin-table">
      <thead><tr><th>Nombre</th><th>Correo</th><th>Estado</th><th></th></tr></thead>
      <tbody id="magRows"></tbody>
    </table>
  </section>
</div>

<script src="${ctx}/assets/js/admin.js?v=1.1"></script>
</body>
</html>
