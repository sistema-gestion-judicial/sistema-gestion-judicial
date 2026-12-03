<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="req" value="${item.request}" />
<c:set var="pageTitle" value="Dictamen enviado" />
<c:set var="crumbParent" value="Dictámenes" />
<c:set var="crumbParentUrl" value="/my-cases/reports" />
<c:set var="activeNav" value="reports" />
<c:set var="pageStyle" value="request-detail.css" />
<c:set var="pageStyleExtra" value="my-report.css" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>
<c:url var="caseFileUrl" value="/my-cases/case-file">
  <c:param name="folio" value="${req.folio}" />
</c:url>
<c:url var="hearingsUrl" value="/my-cases/hearings">
  <c:param name="folio" value="${req.folio}" />
</c:url>

<header class="page-head is-form">
  <div class="page-head-main">
    <a class="back-link" href="${ctx}/my-cases/reports"><i class="bi bi-arrow-left"></i> Volver a Dictámenes</a>
    <div class="detail-title">
      <h1 class="page-title">Solicitud <c:out value="${req.folio}" /></h1>
      <span class="badge-mor request-status ${req.status.badgeClass}"><c:out value="${req.status.label}" /></span>
    </div>
    <p class="page-subtitle">
      Expediente <c:out value="${req.caseFileNumber}" /> &middot; <c:out value="${req.subject.label}" /><c:if test="${not empty caseFile.courtName}"> &middot; <c:out value="${caseFile.courtName}" /></c:if>
    </p>
  </div>
  <div class="page-head-side">
    <a class="btn btn-secondary" href="${caseFileUrl}">Ver expediente completo</a>
  </div>
</header>

<nav class="detail-tabs" aria-label="Secciones del peritaje">
  <a class="detail-tab" href="${caseFileUrl}">Resumen</a>
  <a class="detail-tab" href="${caseFileUrl}">Expediente completo</a>
  <span class="detail-tab active" aria-current="page">Dictamen</span>
</nav>

<div class="detail-layout">
  <section class="home-card detail-card">
    <h2 class="home-card-title">Dictamen pericial</h2>
    <dl class="detail-grid is-two">
      <div><dt>Folio</dt><dd><c:out value="${req.folio}" /></dd></div>
      <div><dt>Fecha de entrega</dt><dd><c:out value="${report.issuedDateText}" /></dd></div>
      <div><dt>Número de expediente</dt><dd><c:out value="${req.caseFileNumber}" /></dd></div>
      <div><dt>Materia</dt><dd><c:out value="${req.subject.label}" /></dd></div>
      <div><dt>Perito</dt><dd><c:out value="${expertName}" /></dd></div>
      <div><dt>Especialidad</dt><dd><c:out value="${req.specialty}" /></dd></div>
    </dl>
    <c:if test="${not empty report.methodology}">
      <div class="detail-block">
        <p class="detail-label">Metodología utilizada</p>
        <p class="detail-text is-strong report-pre"><c:out value="${report.methodology}" /></p>
      </div>
    </c:if>
    <div class="detail-block">
      <p class="detail-label">Conclusión técnica</p>
      <p class="detail-text is-strong report-pre"><c:out value="${report.conclusion}" /></p>
    </div>
    <c:if test="${not empty report.answers}">
      <div class="detail-block">
        <p class="detail-label">Respuesta a los puntos a dictaminar</p>
        <p class="detail-text is-strong report-pre"><c:out value="${report.answers}" /></p>
      </div>
    </c:if>
    <div class="detail-block">
      <p class="detail-label">Anexos del dictamen</p>
      <c:choose>
        <c:when test="${empty report.evidence}"><p class="detail-text">Sin anexos.</p></c:when>
        <c:otherwise>
          <p class="detail-annexes">
            <c:forEach var="file" items="${report.evidence}" varStatus="loop">
              <c:url var="fileUrl" value="/my-cases/report/evidence">
                <c:param name="folio" value="${req.folio}" />
                <c:param name="id" value="${file.id}" />
              </c:url>
              <a href="${fileUrl}" target="_blank" rel="noopener"><c:out value="${file.fileName}" /></a><c:if test="${not loop.last}"> &middot; </c:if>
            </c:forEach>
          </p>
        </c:otherwise>
      </c:choose>
    </div>
    <p class="report-sent-note">
      Enviado por <c:out value="${expertName}" /> el <c:out value="${report.issuedDateText}" /> a las <c:out value="${report.issuedTimeText}" />. Una vez enviado, el dictamen no se puede modificar.
    </p>
  </section>

  <div>
    <section class="home-card detail-card">
      <h2 class="home-card-title">Seguimiento</h2>
      <ol class="tracker">
        <li class="is-done">
          <strong>Solicitud recibida</strong>
          <span><c:out value="${req.receivedDateText}" /></span>
        </li>
        <li class="is-done">
          <strong>Perito asignado</strong>
          <span><c:out value="${item.assignedDateText}" /><c:if test="${not empty lastAssignment}"> &middot; <c:out value="${lastAssignment.type == 'AUTOMATIC' ? 'automática' : 'manual'}" /></c:if></span>
        </li>
        <li class="is-done">
          <strong>Dictamen entregado</strong>
          <span><c:out value="${report.issuedDateText}" /> &middot; <c:out value="${report.issuedTimeText}" /></span>
        </li>
        <li class="${report.delivery.status == 'DELIVERED' ? 'is-done' : ''}">
          <span class="tracker-title">Dictamen recibido en audiencia</span>
          <span>
            <c:choose>
              <c:when test="${empty req.nextHearingAt}">Sin fecha</c:when>
              <c:otherwise><c:out value="${req.nextHearingDateText}" /></c:otherwise>
            </c:choose>
            &middot; <c:out value="${report.delivery.status == 'DELIVERED' ? 'Recibido' : 'Pendiente'}" />
          </span>
        </li>
      </ol>
    </section>

    <section class="home-card detail-card is-hearing">
      <h2 class="home-card-title is-small"><i class="bi bi-calendar3"></i> Próxima audiencia</h2>
      <c:choose>
        <c:when test="${empty req.nextHearingAt}">
          <p class="detail-text">No hay audiencias programadas.</p>
        </c:when>
        <c:otherwise>
          <div class="hearing">
            <span class="hearing-date"><strong>${req.nextHearingDay}</strong>${req.nextHearingMonth}</span>
            <div>
              <p class="hearing-title">Recepción del dictamen pericial</p>
              <p class="hearing-time"><c:out value="${req.nextHearingTime}" /></p>
            </div>
          </div>
          <p class="report-hearing-note">En esta audiencia se revisa el dictamen entregado.</p>
        </c:otherwise>
      </c:choose>
      <a class="home-card-link" href="${hearingsUrl}">Ver las audiencias</a>
    </section>
  </div>
</div>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
