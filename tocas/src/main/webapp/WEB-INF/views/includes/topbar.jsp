<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="img" value="${ctx}/assets/img/figma"/>
<c:set var="unread" value="${not empty requestScope.topbarUnread ? requestScope.topbarUnread : not empty requestScope.unreadCount ? requestScope.unreadCount : requestScope.countUnread}"/>
<c:set var="isAdmin" value="${param.variant == 'admin'}"/>
<c:set var="whoName" value="${isAdmin ? requestScope.adminName : sessionScope.user.fullName}"/>
<c:set var="whoRole" value="${isAdmin ? 'Admin. de tocas' : sessionScope.user.roleTitle}"/>
<c:set var="homeUrl" value="${ctx}${isAdmin ? '/admin#inicio' : '/home'}"/>
<c:forTokens var="w" items="${whoName}" delims=" " varStatus="s">
  <c:if test="${empty first}"><c:set var="first" value="${w.substring(0, 1)}"/></c:if>
  <c:if test="${!s.first}"><c:set var="last" value="${w.substring(0, 1)}"/></c:if>
</c:forTokens>
<%-- Figma: Barra superior (763:709) --%>
<header class="topbar">
  <a class="brand" href="${homeUrl}"><strong>SSCT</strong><small>Segunda instancia</small></a>
  <span class="tb-divider" aria-hidden="true"></span>
  <nav class="crumbs" aria-label="Ruta de navegación">
    <a href="${homeUrl}">Inicio</a> <span class="crumb-sep" aria-hidden="true">›</span>
    <strong aria-current="page" id="crumbCurrent"><c:out value="${not empty param.crumb ? param.crumb : param.title}"/></strong>
  </nav>
  <div class="topbar-right">
    <c:set var="unreadLabel"><c:choose><c:when test="${not empty unread and unread > 0}">${unread}${unread == 1 ? ' nueva' : ' nuevas'}</c:when><c:otherwise>Sin nuevas</c:otherwise></c:choose></c:set>
    <%-- Figma: Panel | Notificaciones desplegadas (763:1872) --%>
    <c:if test="${!isAdmin}">
    <div class="dropdown notif-drop">
      <button class="notif-pill" type="button" data-bs-toggle="dropdown" data-bs-display="static" data-bs-auto-close="outside" aria-expanded="false" aria-haspopup="true">
        <span class="ico"><img src="${img}/icon-notificaciones-20.svg" width="20" height="20" alt=""></span>
        <span><strong>Notificaciones</strong><small>${unreadLabel}</small></span>
      </button>
      <div class="dropdown-menu dropdown-menu-end notif-menu" data-filter="all">
        <div class="nm-head"><h2>Notificaciones</h2><c:if test="${unread > 0}"><span class="nm-count">${unreadLabel}</span></c:if></div>
        <div class="nm-tabs">
          <button type="button" class="nm-tab active" data-nm-filter="all" aria-pressed="true">Todas (${empty requestScope.topbarAll ? 0 : requestScope.topbarAll})</button>
          <button type="button" class="nm-tab" data-nm-filter="unread" aria-pressed="false">Sin leer (${empty unread ? 0 : unread})</button>
          <c:if test="${unread > 0}"><form method="post" action="${ctx}/notifications/read-all" class="ms-auto"><input type="hidden" name="back" value="<c:out value='${requestScope.currentPath}'/>"><button type="submit" class="link-g nm-read">Marcar leídas</button></form></c:if>
        </div>
        <div class="nm-list">
          <c:forEach var="n" items="${requestScope.topbarNotices}">
            <a class="nm-row ${n.read ? 'is-read' : 'unread'}" href="${ctx}/notifications/open?id=${n.id}">
              <img class="nm-ico" width="32" height="32" alt="" src="${img}/${n.type == 'NEW_APPEAL' or n.type == 'RESOLUTION_PENDING' ? 'aviso-documento' : n.type == 'FILE_RECEIVED' ? 'aviso-bandeja' : 'aviso-calendario'}.svg">
              <span class="nm-body"><strong><c:out value="${n.title}"/></strong><span><c:out value="${n.message}"/></span><small>${f:dateTime24(n.createdAt)}</small></span>
              <c:if test="${!n.read}"><span class="nm-dot"><span class="visually-hidden">Sin leer</span></span></c:if>
            </a>
          </c:forEach>
          <p class="nm-empty" hidden>No tiene avisos sin leer.</p>
          <c:if test="${empty requestScope.topbarNotices}"><p class="nm-empty">No tiene avisos.</p></c:if>
        </div>
        <div class="nm-foot"><a class="btn btn-outline-g w-100" href="${ctx}/notifications">Ver todas las notificaciones</a></div>
      </div>
    </div>
    <span class="tb-divider" aria-hidden="true"></span>
    </c:if>
    <div class="dropdown user-menu">
      <button class="user-btn" type="button" data-bs-toggle="dropdown" aria-expanded="false">
        <span class="avatar" style="background-image:url('${img}/circulo-perfil.svg')"><c:out value="${first}${last}"/></span>
        <span class="user-text"><strong><c:out value="${whoName}"/></strong><small><c:out value="${whoRole}"/></small></span>
        <img src="${img}/icon-chevron.svg" width="24" height="24" alt="" class="user-chevron">
      </button>
      <ul class="dropdown-menu dropdown-menu-end">
        <li><form method="post" action="${ctx}/logout"><button class="dropdown-item" type="submit">Cerrar sesión</button></form></li>
      </ul>
    </div>
  </div>
</header>
