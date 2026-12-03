<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Resumen" />
<c:set var="activeNav" value="home" />
<c:set var="pageStyle" value="my-report.css" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Inicio</h1>
    <p class="page-subtitle">Esto es lo que requiere su atención hoy.</p>
  </div>
</header>

<section class="summary-cards is-three" aria-label="Resumen">
  <div class="summary-card"><strong><c:out value="${activeCases.size()}" /></strong><span>Peritajes activos</span></div>
  <div class="summary-card">
    <strong><c:out value="${empty nextHearing ? '—' : nextHearing.nextHearingDateText}" /></strong><span>Próxima audiencia</span>
  </div>
  <div class="summary-card"><strong><c:out value="${unreadNotices}" /></strong><span>Avisos sin leer</span></div>
</section>

<section class="home-card">
  <div class="home-card-header">
    <h2 class="home-card-title">Peritajes activos</h2>
    <a class="home-card-link" href="${ctx}/my-cases">Ver mis peritajes</a>
  </div>
  <c:choose>
    <c:when test="${empty activeCases}">
      <div class="empty-state is-small">
        <p class="empty-state-text">No tiene peritajes activos.</p>
      </div>
    </c:when>
    <c:otherwise>
      <table class="table table-mor list-table is-cases mb-0">
        <thead>
          <tr>
            <th>Folio</th>
            <th>Expediente</th>
            <th>Materia</th>
            <th>Asignado el</th>
            <th>Próxima audiencia</th>
            <th>Estado</th>
            <th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          <c:forEach var="row" items="${activeCases}">
            <c:url var="caseFileUrl" value="/my-cases/case-file">
              <c:param name="folio" value="${row.request.folio}" />
            </c:url>
            <c:url var="reportUrl" value="/my-cases/report">
              <c:param name="folio" value="${row.request.folio}" />
            </c:url>
            <tr>
              <td class="cell-strong"><c:out value="${row.request.folio}" /></td>
              <td><c:out value="${row.request.caseFileNumber}" /></td>
              <td><c:out value="${row.request.subject.label}" /></td>
              <td><c:out value="${row.assignedDateText}" /></td>
              <td><c:out value="${empty row.request.nextHearingAt ? '—' : row.request.nextHearingDateText}" /></td>
              <td><span class="badge-mor request-status ${row.stage.badgeClass}"><c:out value="${row.stage.label}" /></span></td>
              <td>
                <div class="list-actions">
                  <a class="list-action" href="${caseFileUrl}"><i class="bi bi-eye"></i> Ver expediente</a>
                  <a class="list-action" href="${reportUrl}"><i class="bi bi-pencil"></i> Realizar dictamen</a>
                </div>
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
      <h2 class="home-card-title">Avisos recientes</h2>
      <a class="home-card-link" href="${ctx}/my-cases/notifications">Ver todos los avisos</a>
    </div>
    <c:choose>
      <c:when test="${empty recentNotices}">
        <div class="empty-state is-small">
          <p class="empty-state-text">No hay avisos por ahora.</p>
        </div>
      </c:when>
      <c:otherwise>
        <ul class="notice-list">
          <c:forEach var="notice" items="${recentNotices}">
            <li class="notice-item ${notice.unread ? 'is-unread' : ''}">
              <i class="bi ${notice.icon}" aria-hidden="true"></i>
              <div class="notice-body">
                <strong><c:out value="${notice.title}" /></strong>
                <span><c:out value="${notice.detail}" /></span>
              </div>
              <a class="list-action" href="${ctx}${notice.link}"><i class="bi bi-eye"></i> Ver</a>
            </li>
          </c:forEach>
        </ul>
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
        <c:url var="hearingUrl" value="/my-cases/hearings">
          <c:param name="folio" value="${nextHearing.folio}" />
        </c:url>
        <p class="home-card-text">
          <strong><c:out value="${nextHearing.nextHearingText}" /></strong><br>
          Recepción del dictamen pericial &middot;
          <a class="link-dark" href="${hearingUrl}"><c:out value="${nextHearing.folio}" /></a>
        </p>
      </c:otherwise>
    </c:choose>
  </section>
</div>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
