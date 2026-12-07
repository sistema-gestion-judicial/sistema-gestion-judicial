<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Administradores de los sistemas" />
<c:set var="activeNav" value="system-admins" />
<c:set var="pageScript" value="system-admin-new.js" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Administradores de los sistemas</h1>
    <p class="page-subtitle">Registre al administrador de cada sistema: Oficialía y Audiencias, de un juzgado;
      Tocas y Peritos, de todo el órgano judicial. Cada uno da de alta después al personal de su sistema.</p>
  </div>
</header>

<div class="row g-4">
  <div class="col-xl-8">
    <c:if test="${not empty temporaryPassword}">
      <div class="alert alert-success" role="status">
        <p class="mb-1"><i class="bi bi-check-circle me-1"></i>
          Se registró a <strong><c:out value="${registered.fullName}" /></strong> como administrador de
          <c:out value="${registered.systemLabel}" />.</p>
        <p class="mb-1">Entréguele su contraseña temporal; no se volverá a mostrar:</p>
        <p class="mb-1"><code class="fs-5" id="temporaryPassword"><c:out value="${temporaryPassword}" /></code></p>
        <p class="mb-0 small">Entra con <c:out value="${registered.email}" /> en <c:out value="${registered.systemLabel}" />
          y el sistema le pedirá cambiarla.</p>
        <c:if test="${simulated}">
          <p class="mb-0 mt-2 small"><i class="bi bi-info-circle me-1"></i>Modo demostración:
            <c:out value="${registered.systemLabel}" /> todavía no está conectado con Oficialía, así que el registro
            se simuló y la cuenta no existe en ese sistema.</p>
        </c:if>
      </div>
    </c:if>

    <form class="card-mor p-4" method="post" action="${ctx}/system-admins" novalidate autocomplete="off">
      <c:if test="${not empty problem}">
        <div class="alert alert-mor-warning py-2" role="alert">
          <i class="bi bi-exclamation-triangle me-1"></i> <c:out value="${problem}" />
        </div>
      </c:if>
      <c:if test="${not empty errors}">
        <div class="alert alert-mor-warning py-2" role="alert">
          <i class="bi bi-exclamation-triangle me-1"></i> Revise los campos marcados. No se registró al administrador.
        </div>
      </c:if>

      <div class="row g-3">
        <div class="col-md-6">
          <label for="system" class="form-label">Sistema *</label>
          <select id="system" name="system" class="form-select ${not empty errors.system ? 'is-invalid' : ''}">
            <option value="">Seleccione</option>
            <option value="OFICIALIA" ${form.system == 'OFICIALIA' ? 'selected' : ''}>Oficialía (de un juzgado)</option>
            <option value="AUDIENCIAS" ${form.system == 'AUDIENCIAS' ? 'selected' : ''}>Audiencias</option>
            <option value="TOCAS" ${form.system == 'TOCAS' ? 'selected' : ''}>Tocas (magistrados)</option>
            <option value="PERITOS" ${form.system == 'PERITOS' ? 'selected' : ''}>Peritos</option>
          </select>
          <c:if test="${not empty errors.system}">
            <div class="invalid-feedback"><c:out value="${errors.system}" /></div>
          </c:if>
        </div>
        <div class="col-md-6">
          <label for="courtCode" class="form-label">Juzgado (Oficialía y Audiencias)</label>
          <select id="courtCode" name="courtCode" aria-describedby="courtHelp"
                  class="form-select ${not empty errors.courtCode ? 'is-invalid' : ''}">
            <option value="">Seleccione</option>
            <c:forEach var="court" items="${courts}">
              <option value="${court.code}" ${form.courtCode == court.code ? 'selected' : ''}><c:out value="${court.name}" /></option>
            </c:forEach>
          </select>
          <c:if test="${not empty errors.courtCode}">
            <div class="invalid-feedback"><c:out value="${errors.courtCode}" /></div>
          </c:if>
          <div id="courtHelp" class="form-text">Solo para Oficialía y Audiencias. Tocas y Peritos atienden a todo el órgano judicial.</div>
        </div>
        <div class="col-md-6">
          <label for="firstName" class="form-label">Nombre(s) *</label>
          <input type="text" id="firstName" name="firstName" maxlength="${maxNameLength}"
                 class="form-control ${not empty errors.firstName ? 'is-invalid' : ''}" value="<c:out value='${form.firstName}' />">
          <c:if test="${not empty errors.firstName}">
            <div class="invalid-feedback"><c:out value="${errors.firstName}" /></div>
          </c:if>
        </div>
        <div class="col-md-6">
          <label for="lastName" class="form-label">Apellidos *</label>
          <input type="text" id="lastName" name="lastName" maxlength="${maxNameLength}"
                 class="form-control ${not empty errors.lastName ? 'is-invalid' : ''}" value="<c:out value='${form.lastName}' />">
          <c:if test="${not empty errors.lastName}">
            <div class="invalid-feedback"><c:out value="${errors.lastName}" /></div>
          </c:if>
        </div>
        <div class="col-md-8">
          <label for="email" class="form-label">Correo electrónico *</label>
          <input type="email" id="email" name="email" maxlength="150"
                 class="form-control ${not empty errors.email ? 'is-invalid' : ''}" value="<c:out value='${form.email}' />">
          <c:if test="${not empty errors.email}">
            <div class="invalid-feedback"><c:out value="${errors.email}" /></div>
          </c:if>
        </div>
      </div>

      <div class="d-flex justify-content-end gap-3 mt-4">
        <button type="submit" class="btn btn-primary"><i class="bi bi-person-plus me-1"></i> Registrar administrador</button>
      </div>
    </form>
  </div>
</div>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
