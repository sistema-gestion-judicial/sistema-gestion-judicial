<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Iniciar sesión" />
<c:set var="pageStyle" value="login.css" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<body>
<div class="login-page">
  <section class="login-brand-panel">
    <div class="login-logo">Logo</div>
    <div class="login-presentation">
      <span class="login-rule" aria-hidden="true"></span>
      <span class="login-code">SGP-2026</span>
      <h1>Sistema de Gestión de Peritos</h1>
      <span class="login-area">Gobierno del Estado de Morelos</span>
      <p>Consulte peritos, solicitudes de peritaje y dictámenes en un solo lugar.</p>
    </div>
    <div class="login-notice">
      <p>Acceso exclusivo para personal autorizado.</p>
      <p>¿Tiene problemas para entrar? Contacte al administrador del sistema.</p>
    </div>
  </section>

  <section class="login-access-panel">
    <form class="login-access-card" method="post" action="${ctx}/login" novalidate>
      <h2>Iniciar sesión</h2>
      <p class="login-intro">
        Bienvenido al Sistema de Gestión de Peritos. Para ingresar, escriba su correo electrónico y contraseña.
      </p>

      <c:if test="${not empty infoMessage}">
        <p class="login-message is-info" role="status"><c:out value="${infoMessage}" /></p>
      </c:if>
      <c:if test="${not empty errorMessage}">
        <p class="login-message is-error" id="signInError" role="alert"><c:out value="${errorMessage}" /></p>
      </c:if>

      <div class="login-field">
        <label for="email" class="form-label">Correo electrónico</label>
        <input type="email" class="form-control ${not empty errorMessage ? 'is-invalid' : ''}" id="email"
               name="email" autocomplete="username" maxlength="150" value="<c:out value='${email}' />"
               ${not empty errorMessage ? 'aria-describedby="signInError"' : ''} required autofocus>
      </div>

      <div class="login-field">
        <label for="password" class="form-label">Contraseña</label>
        <input type="password" class="form-control ${not empty errorMessage ? 'is-invalid' : ''}" id="password"
               name="password" autocomplete="current-password"
               ${not empty errorMessage ? 'aria-describedby="signInError"' : ''} required>
      </div>

      <a href="#recoverModal" class="login-forgot" data-bs-toggle="modal" role="button">¿Olvidó su contraseña?</a>

      <button type="submit" class="btn btn-primary w-100">Entrar</button>
    </form>
  </section>
</div>

<div class="modal fade login-recover" id="recoverModal" tabindex="-1" aria-labelledby="recoverTitle" aria-hidden="true">
  <div class="modal-dialog modal-dialog-centered">
    <div class="modal-content">
      <div class="modal-header">
        <h2 class="modal-title" id="recoverTitle">Recuperar acceso</h2>
      </div>
      <div class="modal-body">
        <p>Comuníquese con el administrador del sistema para restablecer su contraseña.</p>
        <button type="button" class="btn btn-primary" data-bs-dismiss="modal">Entendido</button>
      </div>
    </div>
  </div>
</div>
<%@ include file="/WEB-INF/views/layout/scripts.jspf" %>
