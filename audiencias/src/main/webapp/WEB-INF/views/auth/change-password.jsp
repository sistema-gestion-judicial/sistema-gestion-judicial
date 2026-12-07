<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- errorMessage lo pone ChangePasswordServlet cuando la contraseña nueva no sirve --%>
<!DOCTYPE html>
<html lang="es">
<head>
  <title>Cambiar contraseña - Audiencias</title>
  <%@ include file="../layout/head.jspf" %>
</head>
<body>
<div class="container-fluid vh-100 p-0 overflow-hidden">
  <div class="row g-0 h-100">
    <div class="col-12 bg-auth-right d-flex align-items-center justify-content-center p-4">
      <div class="card auth-card p-4 p-md-5">
        <h2 class="font-serif fw-bold text-dark mb-3">Cambie su contraseña</h2>
        <p class="text-muted small mb-4">
          Entró con una contraseña temporal. Escriba una propia para continuar: al menos 10 caracteres,
          con letras y números.
        </p>
        <form action="${pageContext.request.contextPath}/cambiar-contrasena" method="post" autocomplete="off">
          <div class="mb-3">
            <label for="password" class="form-label small text-secondary fw-semibold">Contraseña nueva</label>
            <input type="password" id="password" name="password" required minlength="10" autocomplete="new-password"
                   class="form-control py-2 ${not empty errorMessage ? 'is-invalid' : ''}">
          </div>
          <div class="mb-3">
            <label for="confirmation" class="form-label small text-secondary fw-semibold">Repita la contraseña</label>
            <input type="password" id="confirmation" name="confirmation" required autocomplete="new-password"
                   class="form-control py-2 ${not empty errorMessage ? 'is-invalid' : ''}">
          </div>
          <c:if test="${not empty errorMessage}">
            <div class="text-danger small mb-3" role="alert"><c:out value="${errorMessage}" /></div>
          </c:if>
          <button type="submit" class="btn btn-auth-primary w-100 py-2">Guardar y continuar</button>
        </form>
        <form action="${pageContext.request.contextPath}/logout" method="post" class="mt-3 text-center">
          <button type="submit" class="btn btn-link small">Cerrar sesión</button>
        </form>
      </div>
    </div>
  </div>
</div>
</body>
</html>
