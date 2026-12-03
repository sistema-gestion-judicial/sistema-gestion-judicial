<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="req" value="${row.request}" />
<c:set var="pageTitle" value="Dictamen pericial" />
<c:set var="crumbParent" value="Solicitudes" />
<c:set var="crumbParentUrl" value="/requests" />
<c:set var="activeNav" value="requests" />
<c:set var="pageStyle" value="request-detail.css" />
<c:set var="pageStyleExtra" value="my-report.css" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>
<c:url var="detailUrl" value="/requests/detail">
  <c:param name="folio" value="${req.folio}" />
</c:url>
<c:url var="caseFileUrl" value="/case-files/detail">
  <c:param name="number" value="${req.caseFileNumber}" />
</c:url>
<c:url var="hearingsUrl" value="/case-files/hearings">
  <c:param name="number" value="${req.caseFileNumber}" />
</c:url>
<c:url var="logUrl" value="/audit-log">
  <c:param name="q" value="${req.folio}" />
</c:url>

<header class="page-head is-form">
  <div class="page-head-main">
    <a class="back-link" href="${ctx}/requests"><i class="bi bi-arrow-left"></i> Volver a Solicitudes</a>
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

<nav class="detail-tabs" aria-label="Secciones de la solicitud">
  <a class="detail-tab" href="${detailUrl}">Resumen</a>
  <a class="detail-tab" href="${caseFileUrl}">Expediente completo</a>
  <span class="detail-tab is-disabled">Asignación</span>
  <span class="detail-tab active" aria-current="page">Dictamen</span>
  <a class="detail-tab" href="${logUrl}">Bitácora</a>
</nav>

<c:set var="assignedDateText" value="${lastAssignment.assignedDateText}" />
<c:set var="evidencePath" value="/requests/report/evidence" />
<%@ include file="/WEB-INF/views/reports/sent-report.jspf" %>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
