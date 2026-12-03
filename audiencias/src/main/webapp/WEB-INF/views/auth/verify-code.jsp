<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="hasError" value="${not empty error}" />
<!DOCTYPE html>
<html lang="es">
<head>
  <title>Confirmar Código - Audiencias</title>
  <%@ include file="../layout/head.jspf" %>
  <style>
    .otp-group {
      display: flex;
      justify-content: space-between;
      gap: 0.5rem;
    }
    .otp-input {
      width: 46px;
      height: 52px;
      text-align: center;
      font-size: 1.35rem;
      font-weight: 700;
      border-radius: 8px;
      border: 1px solid #ced4da;
      background-color: #f4f4f1;
      color: #212529;
      transition: border-color 0.2s, background-color 0.2s, box-shadow 0.2s;
    }
    .otp-input:focus {
      outline: none;
      border-color: #2b3929;
      background-color: #ffffff;
      box-shadow: 0 0 0 3px rgba(43, 57, 41, 0.15);
    }
  </style>
</head>
<body>
<div class="container-fluid vh-100 p-0 overflow-hidden">
  <div class="row g-0 h-100">

    <!-- Panel Izquierdo -->
    <div class="col-lg-6 bg-auth-left p-5 d-flex flex-column justify-content-between">
      <div>
        <div class="logo-container">
          <span class="logo-text">Logo</span>
        </div>
      </div>

      <div class="my-auto py-4">
        <span class="accent-line"></span>
        <h1 class="font-serif display-5 fw-bold mb-3">Sistema de Gestión de Audiencias</h1>
        <p class="text-white-50 fs-6 mb-0">Verificación de identidad</p>
      </div>

      <div class="border-top border-secondary border-opacity-50 pt-3">
        <p class="small text-white-50 mb-1">Acceso exclusivo para personal autorizado.</p>
        <p class="small text-white-50 mb-0">¿Tiene problemas para entrar? Contacte al administrador del sistema.</p>
      </div>
    </div>

    <!-- Panel Derecho -->
    <div class="col-lg-6 bg-auth-right d-flex align-items-center justify-content-center p-4">
      <div class="card auth-card p-4 p-md-5">
        <h2 class="font-serif fw-bold text-dark mb-2">Confirmar código</h2>
        <p class="text-muted small mb-4">
          Ingresa el código de 6 dígitos que enviamos a
          <strong class="text-dark"><c:out value="${not empty sessionScope.recoveryEmail ? sessionScope.recoveryEmail : 'tu correo electrónico'}"/></strong>.
        </p>

        <c:if test="${not empty info}">
          <div class="alert alert-success py-2 px-3 small mb-3" role="alert">
            <c:out value="${info}"/>
          </div>
        </c:if>

        <form action="${pageContext.request.contextPath}/verify-code" method="post" id="otpForm" autocomplete="off">
          <input type="hidden" name="code" id="fullCode">

          <div class="otp-group mb-3" id="otpContainer">
            <input type="text" inputmode="numeric" maxlength="1" class="otp-input" aria-label="Dígito 1" required>
            <input type="text" inputmode="numeric" maxlength="1" class="otp-input" aria-label="Dígito 2" required>
            <input type="text" inputmode="numeric" maxlength="1" class="otp-input" aria-label="Dígito 3" required>
            <input type="text" inputmode="numeric" maxlength="1" class="otp-input" aria-label="Dígito 4" required>
            <input type="text" inputmode="numeric" maxlength="1" class="otp-input" aria-label="Dígito 5" required>
            <input type="text" inputmode="numeric" maxlength="1" class="otp-input" aria-label="Dígito 6" required>
          </div>

          <div class="mb-3">
            <span id="clientOtpError" class="error-msg d-none align-items-center gap-1"></span>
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

          <button type="submit" class="btn btn-auth-primary w-100 py-2">Verificar código</button>
        </form>

        <!-- Formulario oculto para reenviar código por POST -->
        <form action="${pageContext.request.contextPath}/recover" method="post" id="resendForm" class="d-none">
          <input type="hidden" name="email" value="<c:out value='${sessionScope.recoveryEmail}'/>">
          <input type="hidden" name="resend" value="true">
        </form>

        <div class="text-center mt-4 pt-3 border-top">
          <span class="small text-muted">¿No recibiste el código?</span>
          <a href="#" onclick="document.getElementById('resendForm').submit(); return false;"
             class="link-auth fw-semibold ms-1">Reenviar código</a>
        </div>
      </div>
    </div>

  </div>
</div>

<script>
  const inputs = document.querySelectorAll('.otp-input');
  const fullCodeInput = document.getElementById('fullCode');
  const clientOtpError = document.getElementById('clientOtpError');

  inputs.forEach((input, idx) => {
    input.addEventListener('input', (e) => {
      const val = e.target.value.replace(/\D/g, '');
      e.target.value = val;
      if (val && idx < inputs.length - 1) {
        inputs[idx + 1].focus();
      }
    });

    input.addEventListener('keydown', (e) => {
      if (e.key === 'Backspace' && !e.target.value && idx > 0) {
        inputs[idx - 1].focus();
      }
    });

    input.addEventListener('paste', (e) => {
      e.preventDefault();
      const pasted = (e.clipboardData || window.clipboardData).getData('text').replace(/\D/g, '').slice(0, 6);
      pasted.split('').forEach((char, i) => {
        if (inputs[i]) inputs[i].value = char;
      });
      const nextFocus = Math.min(pasted.length, inputs.length - 1);
      inputs[nextFocus].focus();
    });
  });

  document.getElementById('otpForm').addEventListener('submit', (e) => {
    const code = Array.from(inputs).map(i => i.value).join('');
    if (code.length < 6) {
      e.preventDefault();
      clientOtpError.textContent = 'Ingresa los 6 dígitos del código de verificación.';
      clientOtpError.classList.remove('d-none');
      clientOtpError.classList.add('d-inline-flex');
      return;
    }
    fullCodeInput.value = code;
  });

  window.addEventListener('DOMContentLoaded', () => inputs[0].focus());
</script>
</body>
</html>
