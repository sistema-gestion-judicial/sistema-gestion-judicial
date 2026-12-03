<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- errorMessage y email los pone LoginServlet cuando el inicio de sesión falla --%>
<c:set var="hasError" value="${not empty errorMessage}" />
<!DOCTYPE html>
<html lang="es">
<head>
  <title>Iniciar Sesión - Audiencias</title>
  <%@ include file="../layout/head.jspf" %>
  <style>
    input[type="password"]::-ms-reveal,
    input[type="password"]::-ms-clear {
      display: none;
    }
  </style>
</head>
<body>
<div class="container-fluid vh-100 p-0 overflow-hidden">
  <div class="row g-0 h-100">

    <!-- Panel Izquierdo (Logo, Título y Nota de pie) -->
    <div class="col-lg-6 bg-auth-left p-5 d-flex flex-column justify-content-between">
      <div>
        <div class="logo-container">
          <span class="logo-text">Logo</span>
        </div>
      </div>

      <div class="my-auto py-4">
        <span class="accent-line"></span>
        <h1 class="font-serif display-5 fw-bold mb-3">Sistema de Gestión de Audiencias</h1>
        <p class="text-white-50 fs-6 mb-0">Audiencias</p>
      </div>

      <div class="border-top border-secondary border-opacity-50 pt-3">
        <p class="small text-white-50 mb-1">Acceso exclusivo para personal autorizado.</p>
        <p class="small text-white-50 mb-0">¿Tiene problemas para entrar? Contacte al administrador del sistema.</p>
      </div>
    </div>

    <!-- Panel Derecho (Formulario de Login) -->
    <div class="col-lg-6 bg-auth-right d-flex align-items-center justify-content-center p-4">
      <div class="card auth-card p-4 p-md-5">
        <h2 class="font-serif fw-bold text-dark mb-3">Iniciar sesión</h2>
        <p class="text-muted small mb-4">
          Bienvenido al Sistema de Gestión de Audiencias.<br>
          Para ingresar, escriba su correo electrónico y contraseña.
        </p>

        <c:if test="${param.activated == '1'}">
          <div class="alert alert-success py-2 px-3 small mb-3 d-flex align-items-center gap-2" role="status">
            <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" fill="currentColor" viewBox="0 0 16 16" aria-hidden="true">
              <path d="M16 8A8 8 0 1 1 0 8a8 8 0 0 1 16 0zm-3.97-3.03a.75.75 0 0 0-1.08.022L7.477 9.417 5.384 7.323a.75.75 0 0 0-1.06 1.06L6.97 11.03a.75.75 0 0 0 1.079-.02l3.992-4.99a.75.75 0 0 0-.01-1.05z"/>
            </svg>
            <span><strong>¡Cuenta activada con éxito!</strong> Ya puedes iniciar sesión con tu nueva contraseña.</span>
          </div>
        </c:if>

        <form action="${pageContext.request.contextPath}/login" method="post" autocomplete="off">
          <div class="mb-3">
            <label for="email" class="form-label small text-secondary fw-semibold">Correo electrónico</label>
            <input type="email"
                   class="form-control py-2 ${hasError ? 'is-invalid' : ''}"
                   id="email"
                   name="email"
                   value="<c:out value='${email}'/>"
                   maxlength="150"
                   autocomplete="off"
                   autofocus
                   required>
          </div>

          <div class="mb-2">
            <label for="password" class="form-label small text-secondary fw-semibold">Contraseña</label>
            <div class="position-relative">
              <input type="password"
                     class="form-control py-2 pe-5 ${hasError ? 'is-invalid' : ''}"
                     id="password"
                     name="password"
                     maxlength="72"
                     autocomplete="new-password"
                     required>
              <button type="button"
                      id="btnTogglePassword"
                      aria-pressed="false"
                      aria-controls="password"
                      class="btn btn-link position-absolute end-0 top-50 translate-middle-y text-secondary p-0 me-3"
                      onclick="togglePassword()"
                      aria-label="Mostrar u ocultar contraseña">
                <svg id="iconEyeOpen" xmlns="http://www.w3.org/2000/svg" width="18" height="18" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M16 8s-3-5.5-8-5.5S0 8 0 8s3 5.5 8 5.5S16 8 16 8zM1.173 8a13.133 13.133 0 0 1 1.66-2.043C4.12 4.668 5.88 3.5 8 3.5c2.12 0 3.879 1.168 5.168 2.457A13.133 13.133 0 0 1 14.828 8c-.058.087-.122.183-.195.288-.335.48-.83 1.12-1.465 1.755C11.879 11.332 10.119 12.5 8 12.5c-2.12 0-3.879-1.168-5.168-2.457A13.134 13.134 0 0 1 1.172 8z"/>
                  <path d="M8 5.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5zM4.5 8a3.5 3.5 0 1 1 7 0 3.5 3.5 0 0 1-7 0z"/>
                </svg>
                <svg id="iconEyeClosed" class="d-none" xmlns="http://www.w3.org/2000/svg" width="18" height="18" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M13.359 11.238C15.06 9.72 16 8 16 8s-3-5.5-8-5.5a7.028 7.028 0 0 0-2.79.588l.77.771A5.944 5.944 0 0 1 8 3.5c2.12 0 3.879 1.168 5.168 2.457A13.134 13.134 0 0 1 14.828 8c-.058.087-.122.183-.195.288-.335.48-.83 1.12-1.465 1.755-.165.165-.337.328-.517.486l.708.709z"/>
                  <path d="M11.297 9.176a3.5 3.5 0 0 0-4.474-4.474l.823.823a2.5 2.5 0 0 1 2.829 2.829l.822.822zm-2.943 1.299.822.822a3.5 3.5 0 0 1-4.474-4.474l.823.823a2.5 2.5 0 0 0 2.829 2.829z"/>
                  <path d="M3.35 5.47c-.18.16-.353.322-.518.487A13.134 13.134 0 0 0 1.172 8l.195.288c.335.48.83 1.12 1.465 1.755C4.121 11.332 5.881 12.5 8 12.5c.716 0 1.39-.133 2.02-.36l.77.772A7.029 7.029 0 0 1 8 13.5C3 13.5 0 8 0 8s.939-1.721 2.641-3.238l.708.709zm10.296 8.884-12-12 .708-.708 12 12-.708.708z"/>
                </svg>
              </button>
            </div>
          </div>

          <!-- Fila inferior: Mensaje de Error + Enlace Olvidó contraseña -->
          <div class="d-flex justify-content-between align-items-center mb-4 mt-2">
            <div role="alert" aria-live="polite">
              <c:if test="${hasError}">
                <span class="error-msg d-inline-flex align-items-center gap-1">
                  <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" fill="currentColor" viewBox="0 0 16 16" aria-hidden="true">
                    <path d="M8 15A7 7 0 1 1 8 1a7 7 0 0 1 0 14zm0 1A8 8 0 1 0 8 0a8 8 0 0 0 0 16z"/>
                    <path d="M7.002 11a1 1 0 1 0 2 0 1 1 0 0 0-2 0zM7.1 4.995a.905.905 0 1 1 1.8 0l-.35 3.507a.552.552 0 0 1-1.1 0L7.1 4.995z"/>
                  </svg>
                  <c:out value="${errorMessage}"/>
                </span>
              </c:if>
            </div>
            <a href="${pageContext.request.contextPath}/recover" class="link-auth">¿Olvidó su contraseña?</a>
          </div>

          <button type="submit" class="btn btn-auth-primary w-100 py-2">Entrar</button>

          <div class="text-center mt-4 pt-3 border-top">
            <span class="small text-muted">¿Primera vez en el sistema?</span>
            <a href="${pageContext.request.contextPath}/activar-cuenta"
               onclick="sessionStorage.setItem('allowActivate', '1'); window.location.replace(this.href); return false;"
               class="link-auth fw-semibold ms-1">Activa tu cuenta</a>
          </div>
        </form>
      </div>
    </div>

  </div>
</div>

<script>window.APP_CONTEXT = "${pageContext.request.contextPath}";</script>
<script src="${pageContext.request.contextPath}/assets/js/login.js?v=1.3"></script>
<script>
  sessionStorage.removeItem("allowActivate");
  history.pushState(null, "", location.href);
  window.addEventListener("popstate", function () {
    history.pushState(null, "", location.href);
    window.location.replace(location.href);
  });
</script>
</body>
</html>
