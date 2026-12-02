<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Acuse de calificación" />
<c:set var="activeNav" value="requests" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<c:url var="detailUrl" value="/demand-requests/detail">
  <c:param name="folio" value="${demandRequest.folio}" />
</c:url>
<c:set var="admissible" value="${demandRequest.status == 'ADMISSIBLE'}" />

<header class="page-head d-print-none">
  <div class="page-head-main">
    <h1 class="page-title is-record">Acuse de calificación</h1>
    <p class="page-subtitle">Imprímalo y entréguelo al demandante.</p>
  </div>
  <div class="page-head-side">
    <button type="button" class="btn btn-primary" onclick="window.print()">Imprimir acuse</button>
    <a class="back-link" href="<c:out value='${detailUrl}' />">Volver a la solicitud</a>
  </div>
</header>

<c:if test="${not empty flashMessage}">
  <div class="alert alert-mor-success d-flex gap-2 align-items-start d-print-none" role="status">
    <i class="bi bi-check-circle mt-1"></i> <span><c:out value="${flashMessage}" /></span>
  </div>
</c:if>

<div class="row g-4">
  <div class="col-xl-8">
    <section class="section-card">
      <div class="section-card-header">
        <h2 class="section-card-title">Oficialía de Partes · <c:out value="${demandRequest.courtName}" /></h2>
        <span class="badge-mor ${demandRequest.status.cssClass}">
          <span class="dot"></span> <c:out value="${demandRequest.status.label}" />
        </span>
      </div>
      <div class="section-card-body">
        <p class="section-card-text">
          Se hace constar que la solicitud de demanda <strong><c:out value="${demandRequest.folio}" /></strong>,
          recibida el <c:out value="${demandRequest.receivedDateText}" />, se calificó como
          <strong><c:out value="${admissible ? 'procedente' : 'no procedente'}" /></strong>
          el <c:out value="${demandRequest.ruledAtText}" />.
        </p>
        <dl class="field-list">
          <div><dt>Folio</dt><dd><c:out value="${demandRequest.folio}" /></dd></div>
          <div><dt>Materia</dt><dd><c:out value="${demandRequest.matter}" /></dd></div>
          <div><dt>Demandante</dt><dd><c:out value="${demandRequest.plaintiff.displayName}" /></dd></div>
          <div><dt>Demandado</dt><dd><c:out value="${demandRequest.defendant.displayName}" /></dd></div>
          <c:choose>
            <c:when test="${admissible}">
              <div><dt>Número de expediente</dt><dd><c:out value="${demandRequest.caseFileNumber}" /></dd></div>
              <div><dt>Mesa de la primera audiencia</dt>
                <dd><c:out value="${demandRequest.deskPending
                    ? 'Pendiente: se asignará en cuanto responda el sistema de audiencias'
                    : demandRequest.deskName}" /></dd></div>
            </c:when>
            <c:otherwise>
              <div><dt>Motivo del descarte</dt><dd><c:out value="${demandRequest.rejectionReason}" /></dd></div>
            </c:otherwise>
          </c:choose>
          <div><dt>Calificó</dt><dd><c:out value="${demandRequest.ruledBy}" /></dd></div>
        </dl>
      </div>
    </section>
  </div>
</div>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
