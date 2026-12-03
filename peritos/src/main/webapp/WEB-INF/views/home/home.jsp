<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Resumen" />
<c:set var="activeNav" value="home" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Inicio</h1>
    <p class="page-subtitle">Esto es lo que requiere su atención hoy.</p>
  </div>
</header>

<section class="summary-cards is-four" aria-label="Resumen">
  <div class="summary-card"><strong><c:out value="${requestSummary.unassigned}" /></strong><span>Solicitudes sin asignar</span></div>
  <div class="summary-card"><strong><c:out value="${requestSummary.inProgress}" /></strong><span>En proceso</span></div>
  <div class="summary-card"><strong><c:out value="${summary.active}" /></strong><span>Peritos activos</span></div>
  <div class="summary-card"><strong><c:out value="${summary.certificationExpiring}" /></strong><span>Certificación por vencer</span></div>
</section>

<section class="home-card">
  <div class="home-card-header">
    <h2 class="home-card-title">Solicitudes recientes</h2>
    <a class="home-card-link" href="${ctx}/requests">Ver todas las solicitudes</a>
  </div>
  <c:choose>
    <c:when test="${empty recentRequests}">
      <div class="empty-state is-small">
        <p class="empty-state-text">Todavía no hay solicitudes de peritaje.</p>
      </div>
    </c:when>
    <c:otherwise>
      <table class="table table-mor list-table is-compact mb-0">
        <thead>
          <tr>
            <th>Folio</th>
            <th>Expediente</th>
            <th>Especialidad</th>
            <th>Perito asignado</th>
            <th>Estado</th>
          </tr>
        </thead>
        <tbody>
          <c:forEach var="recent" items="${recentRequests}">
            <c:url var="recentUrl" value="/requests/detail">
              <c:param name="folio" value="${recent.request.folio}" />
            </c:url>
            <tr>
              <td class="cell-strong"><a class="link-dark" href="${recentUrl}"><c:out value="${recent.request.folio}" /></a></td>
              <td><c:out value="${recent.request.caseFileNumber}" /></td>
              <td><c:out value="${recent.request.specialty}" /></td>
              <td>
                <c:choose>
                  <c:when test="${empty recent.expertName}">&mdash;</c:when>
                  <c:otherwise><c:out value="${recent.expertName}" /></c:otherwise>
                </c:choose>
              </td>
              <td>
                <span class="badge-mor request-status ${recent.request.status.badgeClass}">
                  <c:if test="${recent.request.status.badgeClass == 'is-received'}"><span class="dot"></span></c:if>
                  <c:out value="${recent.request.status.label}" />
                </span>
              </td>
            </tr>
          </c:forEach>
        </tbody>
      </table>
    </c:otherwise>
  </c:choose>
</section>

<div class="home-row">
  <section class="home-card">
    <div class="home-card-header">
      <h2 class="home-card-title">Actividad reciente</h2>
      <a class="home-card-link" href="${ctx}/audit-log">Ver bitácora</a>
    </div>
    <c:choose>
      <c:when test="${empty recentActivity}">
        <div class="empty-state is-small">
          <p class="empty-state-text">Todavía no hay movimientos registrados.</p>
        </div>
      </c:when>
      <c:otherwise>
        <table class="table table-mor list-table is-compact mb-0">
          <thead>
            <tr>
              <th>Fecha</th>
              <th>Folio</th>
              <th>Acción</th>
              <th>Estado</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="entry" items="${recentActivity}">
              <tr>
                <td>${entry.dateText}</td>
                <td class="cell-strong">
                  <c:choose>
                    <c:when test="${empty entry.folio}">&mdash;</c:when>
                    <c:otherwise><c:out value="${entry.folio}" /></c:otherwise>
                  </c:choose>
                </td>
                <td>
                  <c:out value="${entry.actionLabel}" />
                  <span class="cell-sub"><c:out value="${entry.entityLabel}" /></span>
                </td>
                <td>
                  <c:if test="${not empty entry.statusLabel}">
                    <span class="badge-mor ${entry.status == 'ACTIVE' ? 'status-admissible' : 'is-neutral'}">
                      <c:if test="${entry.status == 'ACTIVE'}"><span class="dot"></span></c:if>
                      <c:out value="${entry.statusLabel}" />
                    </span>
                  </c:if>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </c:otherwise>
    </c:choose>
  </section>

  <section class="home-card is-hearing">
    <div class="home-card-header is-plain">
      <h2 class="home-card-title is-small"><i class="bi bi-calendar3"></i> Próxima audiencia</h2>
    </div>
    <c:choose>
      <c:when test="${empty nextHearing}">
        <p class="home-card-text">No hay audiencias programadas.</p>
      </c:when>
      <c:otherwise>
        <c:url var="hearingUrl" value="/requests/detail">
          <c:param name="folio" value="${nextHearing.folio}" />
        </c:url>
        <p class="home-card-text">
          <strong><c:out value="${nextHearing.nextHearingText}" /></strong><br>
          Expediente <c:out value="${nextHearing.caseFileNumber}" /> &middot;
          <a class="link-dark" href="${hearingUrl}"><c:out value="${nextHearing.folio}" /></a>
        </p>
      </c:otherwise>
    </c:choose>
  </section>
</div>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
