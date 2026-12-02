<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="hasError" value="${not empty error}" />
<!DOCTYPE html>
<html lang="es">
<head>
  <title>Activar Cuenta - Audiencias</title>
  <%@ include file="../layout/head.jspf" %>
  <style>
    input[type="password"]::-ms-reveal,
    input[type="password"]::-ms-clear {
      display: none;
    }
    .req-list {
      list-style: none;
      padding-left: 0;
      margin-bottom: 0;
      font-size: 0.78rem;
    }
    .req-item {
      color: #6c757d;
      transition: color 0.2s ease;
    }
    .req-item.valid {
      color: #198754;
      font-weight: 600;
    }
    .req-item.invalid {
      color: #dc3545;
    }
  </style>
</head>
<body>
<script>
  if (sessionStorage.getItem("allowActivate") !== "1") {
    window.location.replace("${pageContext.request.contextPath}/login");
  }
</script>

<div class="container-fluid vh-100 p-0 overflow-hidden">
  <div class="row g-0 h-100">

    <!-- Panel Izquierdo (Mismo diseño institucional) -->
    <div class="col-lg-6 bg-auth-left p-5 d-flex flex-column justify-content-between">
      <div>
        <div class="logo-container">
          <span class="logo-text">Logo</span>
        </div>
      </div>

      <div class="my-auto py-4">
        <span class="accent-line"></span>
        <h1 class="font-serif display-5 fw-bold mb-3">Activación de Cuenta Institucional</h1>
        <p class="text-white-50 fs-6 mb-0">Sistema de Gestión de Audiencias</p>
      </div>

      <div class="border-top border-secondary border-opacity-50 pt-3">
        <p class="small text-white-50 mb-1">Acceso exclusivo para personal judicial y abogados acreditados.</p>
        <p class="small text-white-50 mb-0">Si su correo aún no está habilitado, solicite su alta al administrador.</p>
      </div>
    </div>

    <!-- Panel Derecho (Formulario de Activación) -->
    <div class="col-lg-6 bg-auth-right d-flex align-items-center justify-content-center p-4 overflow-auto">
      <div class="card auth-card p-4 p-md-5 my-auto">
        <h2 class="font-serif fw-bold text-dark mb-2">Activar cuenta</h2>
        <p class="text-muted small mb-3">
          Configure su contraseña personal para ingresar por primera vez al sistema.
        </p>

        <!-- Aviso de pre-aprobación por el administrador -->
        <div class="alert alert-light border d-flex align-items-start gap-2 py-2 px-3 mb-3" role="alert">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" fill="#2b3929" class="flex-shrink-0 mt-1" viewBox="0 0 16 16">
            <path d="M8 16A8 8 0 1 0 8 0a8 8 0 0 0 0 16zm.93-9.412-1 4.705c-.07.34.029.533.304.533.194 0 .487-.07.686-.246l-.088.416c-.287.346-.92.598-1.465.598-.703 0-1.002-.422-.808-1.319l.738-3.468c.064-.293.006-.399-.287-.47l-.451-.081.082-.381 2.29-.287zM8 5.5a1 1 0 1 1 0-2 1 1 0 0 1 0 2z"/>
          </svg>
          <span class="small text-secondary">
            <strong>Requisito previo:</strong> Tu correo institucional debe haber sido aprobado y registrado por el administrador antes de crear tu contraseña.
          </span>
        </div>

        <form action="${pageContext.request.contextPath}/activar-cuenta" method="post" id="formActivarCuenta" autocomplete="off">
          <div class="mb-3">
            <label for="email" class="form-label small text-secondary fw-semibold">Correo institucional aprobado</label>
            <input type="email"
                   class="form-control py-2 ${hasError ? 'is-invalid' : ''}"
                   id="email"
                   name="email"
                   value="<c:out value='${email}'/>"
                   autocomplete="off"
                   required>
          </div>

          <div class="mb-2">
            <label for="newPassword" class="form-label small text-secondary fw-semibold">Nueva contraseña</label>
            <div class="position-relative">
              <input type="password"
                     class="form-control py-2 pe-5"
                     id="newPassword"
                     name="newPassword"
                     autocomplete="new-password"
                     required>
              <button type="button"
                      class="btn btn-link position-absolute end-0 top-50 translate-middle-y text-secondary p-0 me-3"
                      onclick="toggleField('newPassword', 'eyeOpen1', 'eyeClosed1')"
                      aria-label="Mostrar u ocultar contraseña">
                <svg id="eyeOpen1" xmlns="http://www.w3.org/2000/svg" width="18" height="18" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M16 8s-3-5.5-8-5.5S0 8 0 8s3 5.5 8 5.5S16 8 16 8zM1.173 8a13.133 13.133 0 0 1 1.66-2.043C4.12 4.668 5.88 3.5 8 3.5c2.12 0 3.879 1.168 5.168 2.457A13.133 13.133 0 0 1 14.828 8c-.058.087-.122.183-.195.288-.335.48-.83 1.12-1.465 1.755C11.879 11.332 10.119 12.5 8 12.5c-2.12 0-3.879-1.168-5.168-2.457A13.134 13.134 0 0 1 1.172 8z"/>
                  <path d="M8 5.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5zM4.5 8a3.5 3.5 0 1 1 7 0 3.5 3.5 0 0 1-7 0z"/>
                </svg>
                <svg id="eyeClosed1" class="d-none" xmlns="http://www.w3.org/2000/svg" width="18" height="18" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M13.359 11.238C15.06 9.72 16 8 16 8s-3-5.5-8-5.5a7.028 7.028 0 0 0-2.79.588l.77.771A5.944 5.944 0 0 1 8 3.5c2.12 0 3.879 1.168 5.168 2.457A13.134 13.134 0 0 1 14.828 8c-.058.087-.122.183-.195.288-.335.48-.83 1.12-1.465 1.755-.165.165-.337.328-.517.486l.708.709z"/>
                  <path d="M11.297 9.176a3.5 3.5 0 0 0-4.474-4.474l.823.823a2.5 2.5 0 0 1 2.829 2.829l.822.822zm-2.943 1.299.822.822a3.5 3.5 0 0 1-4.474-4.474l.823.823a2.5 2.5 0 0 0 2.829 2.829z"/>
                  <path d="M3.35 5.47c-.18.16-.353.322-.518.487A13.134 13.134 0 0 0 1.172 8l.195.288c.335.48.83 1.12 1.465 1.755C4.121 11.332 5.881 12.5 8 12.5c.716 0 1.39-.133 2.02-.36l.77.772A7.029 7.029 0 0 1 8 13.5C3 13.5 0 8 0 8s.939-1.721 2.641-3.238l.708.709zm10.296 8.884-12-12 .708-.708 12 12-.708.708z"/>
                </svg>
              </button>
            </div>
          </div>

          <!-- Lista visual de requisitos de seguridad -->
          <ul class="req-list mb-3" id="passwordReqs">
            <li id="reqLength" class="req-item">• Mínimo 8 caracteres</li>
            <li id="reqUpper" class="req-item">• Al menos una letra mayúscula (A-Z)</li>
            <li id="reqLower" class="req-item">• Al menos una letra minúscula (a-z)</li>
            <li id="reqNumber" class="req-item">• Al menos un número (0-9)</li>
            <li id="reqSpecial" class="req-item">• Al menos un carácter especial (@#$%^&+=!._-*)</li>
          </ul>

          <div class="mb-3">
            <label for="confirmPassword" class="form-label small text-secondary fw-semibold">Confirmar contraseña</label>
            <div class="position-relative">
              <input type="password"
                     class="form-control py-2 pe-5"
                     id="confirmPassword"
                     name="confirmPassword"
                     autocomplete="new-password"
                     required>
              <button type="button"
                      class="btn btn-link position-absolute end-0 top-50 translate-middle-y text-secondary p-0 me-3"
                      onclick="toggleField('confirmPassword', 'eyeOpen2', 'eyeClosed2')"
                      aria-label="Mostrar u ocultar confirmación">
                <svg id="eyeOpen2" xmlns="http://www.w3.org/2000/svg" width="18" height="18" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M16 8s-3-5.5-8-5.5S0 8 0 8s3 5.5 8 5.5S16 8 16 8zM1.173 8a13.133 13.133 0 0 1 1.66-2.043C4.12 4.668 5.88 3.5 8 3.5c2.12 0 3.879 1.168 5.168 2.457A13.133 13.133 0 0 1 14.828 8c-.058.087-.122.183-.195.288-.335.48-.83 1.12-1.465 1.755C11.879 11.332 10.119 12.5 8 12.5c-2.12 0-3.879-1.168-5.168-2.457A13.134 13.134 0 0 1 1.172 8z"/>
                  <path d="M8 5.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5zM4.5 8a3.5 3.5 0 1 1 7 0 3.5 3.5 0 0 1-7 0z"/>
                </svg>
                <svg id="eyeClosed2" class="d-none" xmlns="http://www.w3.org/2000/svg" width="18" height="18" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M13.359 11.238C15.06 9.72 16 8 16 8s-3-5.5-8-5.5a7.028 7.028 0 0 0-2.79.588l.77.771A5.944 5.944 0 0 1 8 3.5c2.12 0 3.879 1.168 5.168 2.457A13.134 13.134 0 0 1 14.828 8c-.058.087-.122.183-.195.288-.335.48-.83 1.12-1.465 1.755-.165.165-.337.328-.517.486l.708.709z"/>
                  <path d="M11.297 9.176a3.5 3.5 0 0 0-4.474-4.474l.823.823a2.5 2.5 0 0 1 2.829 2.829l.822.822zm-2.943 1.299.822.822a3.5 3.5 0 0 1-4.474-4.474l.823.823a2.5 2.5 0 0 0 2.829 2.829z"/>
                  <path d="M3.35 5.47c-.18.16-.353.322-.518.487A13.134 13.134 0 0 0 1.172 8l.195.288c.335.48.83 1.12 1.465 1.755C4.121 11.332 5.881 12.5 8 12.5c.716 0 1.39-.133 2.02-.36l.77.772A7.029 7.029 0 0 1 8 13.5C3 13.5 0 8 0 8s.939-1.721 2.641-3.238l.708.709zm10.296 8.884-12-12 .708-.708 12 12-.708.708z"/>
                </svg>
              </button>
            </div>
          </div>

          <!-- Mensaje de error -->
          <div class="mb-3">
            <span id="clientError" class="error-msg d-none align-items-center gap-1"></span>
            <c:if test="${hasError}">
              <span class="error-msg d-inline-flex align-items-center gap-1">
                <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M8 15A7 7 0 1 1 8 1a7 7 0 0 1 0 14zm0 1A8 8 0 1 0 8 0a8 8 0 0 0 0 16z"/>
                  <path d="M7.002 11a1 1 0 1 0 2 0 1 1 0 0 0-2 0zM7.1 4.995a.905.905 0 1 1 1.8 0l-.35 3.507a.552.552 0 0 1-1.1 0L7.1 4.995z"/>
                </svg>
                <c:out value="${error}"/>
              </span>
            </c:if>
          </div>

          <button type="submit" class="btn btn-auth-primary w-100 py-2">Activar cuenta</button>

          <div class="text-center mt-3">
            <a href="${pageContext.request.contextPath}/login"
               onclick="sessionStorage.removeItem('allowActivate'); window.location.replace(this.href); return false;"
               class="link-auth small">← Volver a iniciar sesión</a>
          </div>
        </form>
      </div>
    </div>

  </div>
</div>

<script>
  function toggleField(inputId, openId, closedId) {
    const input = document.getElementById(inputId);
    const open = document.getElementById(openId);
    const closed = document.getElementById(closedId);
    if (input.type === 'password') {
      input.type = 'text';
      open.classList.add('d-none');
      closed.classList.remove('d-none');
    } else {
      input.type = 'password';
      open.classList.remove('d-none');
      closed.classList.add('d-none');
    }
  }

  const pwdInput = document.getElementById('newPassword');
  const confirmInput = document.getElementById('confirmPassword');
  const clientError = document.getElementById('clientError');

  function updateReq(id, ok) {
    const el = document.getElementById(id);
    el.classList.toggle('valid', ok);
    el.classList.toggle('invalid', !ok && pwdInput.value.length > 0);
  }

  pwdInput.addEventListener('input', () => {
    const val = pwdInput.value;
    updateReq('reqLength', val.length >= 8);
    updateReq('reqUpper', /[A-Z]/.test(val));
    updateReq('reqLower', /[a-z]/.test(val));
    updateReq('reqNumber', /[0-9]/.test(val));
    updateReq('reqSpecial', /[@#$%^&+=!._\-*?]/.test(val));
  });

  document.getElementById('formActivarCuenta').addEventListener('submit', (e) => {
    const pwd = pwdInput.value;
    const confirm = confirmInput.value;
    const strongRegex = /^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!._\-*?])(?=\S+$).{8,}$/;

    if (!strongRegex.test(pwd)) {
      e.preventDefault();
      clientError.textContent = 'La contraseña no cumple con todos los requisitos de seguridad.';
      clientError.classList.remove('d-none');
      clientError.classList.add('d-inline-flex');
      return;
    }

    if (pwd !== confirm) {
      e.preventDefault();
      clientError.textContent = 'Las contraseñas no coinciden.';
      clientError.classList.remove('d-none');
      clientError.classList.add('d-inline-flex');
      return;
    }
  });

  history.pushState(null, "", location.href);
  window.addEventListener("popstate", function () {
    history.pushState(null, "", location.href);
    window.location.replace(location.href);
  });
</script>
</body>
</html>
