<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="img" value="${ctx}/assets/img/figma"/>
<%-- Figma: Inicio | Resumen general (763:1505) --%>
<t:page title="${greeting}, ${firstName}" subtitle="Este es el resumen de sus tocas, ponencias y avisos." active="home" crumb="Resumen">
  <div class="stat-row">
    <div class="stat"><div class="stat-num">${assignedCount}</div><div class="stat-label">Tocas asignadas</div></div>
    <div class="stat"><div class="stat-num">${hearingsIn15Days}</div><div class="stat-label">Ponencias en 15 días</div></div>
    <div class="stat"><div class="stat-num">${draftCount}</div><div class="stat-label">Resolución en borrador</div></div>
    <a class="stat stat-link" href="${ctx}/tocas?status=PENDING"><div class="stat-num">${pendingResolutionCount}</div><div class="stat-label">Por resolver</div></a>
    <div class="stat"><div class="stat-num">${unreadCount}</div><div class="stat-label">Avisos sin leer</div></div>
  </div>
  <div class="home-grid">
    <section class="panel home-card"><div class="panel-head"><h2>Próximas ponencias</h2></div>
      <div class="home-card-body hearing-stack">
        <c:forEach var="h" items="${upcoming}">
          <t:hearingCard hearing="${h}" href="${ctx}/tocas/detail?id=${h.appealId}&tab=ponencias&hearing=${h.id}"/>
        </c:forEach>
        <c:if test="${empty upcoming}"><p class="muted-text m-0">No tiene ponencias próximas.</p></c:if>
      </div>
      <div class="home-card-foot"><a class="btn btn-outline-g w-100" href="${ctx}/agenda">Ver agenda</a></div>
    </section>
    <section class="panel home-card"><div class="panel-head"><h2>Avisos recientes</h2></div>
      <div class="notice-list">
        <c:forEach var="n" items="${notices}">
          <a class="notice ${n.read ? '' : 'unread'}" href="${ctx}/notifications/open?id=${n.id}">
            <img class="notice-ico" width="32" height="32" alt="" src="${img}/${n.type == 'NEW_APPEAL' or n.type == 'RESOLUTION_PENDING' ? 'aviso-documento' : n.type == 'FILE_RECEIVED' ? 'aviso-bandeja' : 'aviso-calendario'}.svg">
            <span class="notice-body"><strong><c:out value="${n.title}"/></strong><span><c:out value="${n.message}"/></span><small>${f:dateTime24(n.createdAt)}</small></span>
          </a>
        </c:forEach>
        <c:if test="${empty notices}"><p class="muted-text p-3 m-0">No tiene avisos.</p></c:if>
      </div>
      <div class="home-card-foot"><a class="btn btn-outline-g btn-w240" href="${ctx}/notifications">Ver todos los avisos</a></div>
    </section>
  </div>
</t:page>
