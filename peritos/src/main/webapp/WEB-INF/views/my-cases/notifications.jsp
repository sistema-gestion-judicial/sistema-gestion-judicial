<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Notificaciones" />
<c:set var="activeNav" value="notifications" />
<c:set var="pageStyle" value="my-report.css" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Notificaciones</h1>
    <p class="page-subtitle">Avisos sobre sus peritajes, audiencias y mensajes de la administración.</p>
  </div>
</header>

<section class="home-card">
  <div class="home-card-header">
    <h2 class="home-card-title">Avisos</h2>
    <span class="list-band-count">${notices.size()}${notices.size() == 1 ? ' aviso' : ' avisos'}</span>
  </div>
  <c:choose>
    <c:when test="${empty notices}">
      <div class="empty-state is-small">
        <p class="empty-state-text">No hay avisos por ahora.</p>
      </div>
    </c:when>
    <c:otherwise>
      <ul class="notice-list">
        <c:forEach var="notice" items="${notices}">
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

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
