<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Carga de trabajo" />
<c:set var="activeNav" value="workload" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Carga de trabajo</h1>
    <p class="page-subtitle">
      Solicitudes que atendió cada oficial de partes de <c:out value="${sessionScope.currentUser.courtName}" />.
    </p>
  </div>
</header>

<div class="alert alert-mor-info d-flex gap-2 align-items-start" role="note">
  <i class="bi bi-shield-lock mt-1"></i>
  <span>Solo se muestran cantidades. El contenido de las solicitudes y los expedientes es confidencial y lo
    consulta únicamente el oficial de partes.</span>
</div>

<div class="card-mor overflow-hidden">
  <div class="card-mor-header">
    <div>
      <h2 class="card-mor-title">Oficiales de partes</h2>
      <p class="card-mor-subtitle">
        <c:out value="${totalRegistered}" /> solicitudes registradas, <c:out value="${totalRuled}" /> calificadas
        (<c:out value="${totalAdmissible}" /> procedentes) y <c:out value="${totalPending}" /> sin calificar.
      </p>
    </div>
    <p class="card-mor-count"><c:out value="${summary.size()}" /> oficiales</p>
  </div>
  <c:choose>
    <c:when test="${empty summary}">
      <div class="empty-state">
        <span class="empty-state-icon" aria-hidden="true"></span>
        <p class="empty-state-title">Todavía no hay oficiales de partes</p>
        <p class="empty-state-text">Regístrelos en Usuarios para ver aquí su carga de trabajo.</p>
        <a class="btn btn-outline-primary" href="${ctx}/users/new">Registrar usuario</a>
      </div>
    </c:when>
    <c:otherwise>
      <div class="table-responsive">
        <table class="table table-mor">
          <thead>
            <tr>
              <th>Oficial de partes</th>
              <th class="text-end">Registradas</th>
              <th class="text-end">Calificadas</th>
              <th class="text-end">Procedentes</th>
              <th class="text-end">No procedentes</th>
              <th class="text-end">Sin calificar</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="row" items="${summary}">
              <tr>
                <td class="cell-strong">
                  <c:out value="${row.clerkName}" />
                  <c:if test="${not row.active}"><span class="cell-muted small ms-1">(sin cuenta activa)</span></c:if>
                </td>
                <td class="text-end"><c:out value="${row.registered}" /></td>
                <td class="text-end"><c:out value="${row.ruled}" /></td>
                <td class="text-end"><c:out value="${row.admissible}" /></td>
                <td class="text-end"><c:out value="${row.inadmissible}" /></td>
                <td class="text-end"><c:out value="${row.pending}" /></td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>
</div>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
