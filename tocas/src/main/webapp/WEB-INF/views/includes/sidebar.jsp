<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="active" value="${param.active}"/>
<c:set var="img" value="${ctx}/assets/img/figma"/>
<%-- Figma: Barra lateral | Vidrio líquido (763:467) --%>
<svg class="svg-defs" width="0" height="0" aria-hidden="true" focusable="false">
  <%-- Vidrio líquido: deforma y difumina lo que queda detrás del vidrio (efecto GLASS de Figma) --%>
  <filter id="sb-glass" x="-20%" y="-20%" width="140%" height="140%" color-interpolation-filters="sRGB">
    <feTurbulence type="fractalNoise" baseFrequency="0.006 0.018" numOctaves="2" seed="11" result="noise"/>
    <feDisplacementMap in="SourceGraphic" in2="noise" scale="70" xChannelSelector="R" yChannelSelector="G" result="warp"/>
    <feGaussianBlur in="warp" stdDeviation="9"/>
  </filter>
</svg>
<aside class="sidebar" aria-label="Navegación principal">
  <span class="sb-glare" aria-hidden="true"></span>
  <c:set var="isAdmin" value="${param.variant == 'admin'}"/>
  <a class="sb-brand" href="${ctx}${isAdmin ? '/admin#inicio' : '/home'}" aria-label="Tocas, inicio">
    <img src="${img}/logo-balanza.svg" width="88" height="88" alt="">
    <span>Tocas</span>
  </a>
  <c:if test="${isAdmin}">
  <%-- Administrador de Tocas: secciones de /admin (admin.js marca la activa) --%>
  <nav class="sb-nav" aria-label="Administración">
    <a class="sb-link" href="#inicio" data-nav="inicio"><img src="${img}/icon-inicio.svg" width="22" height="22" alt=""> Inicio</a>
    <a class="sb-link" href="#asignar" data-nav="asignar"><img src="${img}/icon-gavel.svg" width="26" height="26" alt="" class="sb-ico-lg"> Sin magistrado</a>
    <a class="sb-link sb-link-sm" href="#salas" data-nav="salas"><img src="${img}/icon-documento.svg" width="22" height="22" alt=""> Salas y magistrados</a>
    <a class="sb-link" href="#bitacora" data-nav="bitacora"><img src="${img}/icon-calendario.svg" width="22" height="22" alt=""> Bitácora</a>
    <a class="sb-link" href="#apariencia" data-nav="apariencia"><img src="${img}/icon-configuracion.svg" width="22" height="22" alt=""> Configuración</a>
  </nav>
  </c:if>
  <c:if test="${!isAdmin}">
  <nav class="sb-nav">
    <a class="sb-link ${active == 'home' ? 'active' : ''}" href="${ctx}/home" ${active == 'home' ? 'aria-current="page"' : ''}><img src="${img}/icon-inicio.svg" width="22" height="22" alt=""> Inicio</a>
    <a class="sb-link ${active == 'tocas' ? 'active' : ''}" href="${ctx}/tocas" ${active == 'tocas' ? 'aria-current="page"' : ''}><img src="${img}/icon-gavel.svg" width="26" height="26" alt="" class="sb-ico-lg"> Mis tocas</a>
    <a class="sb-link ${active == 'agenda' ? 'active' : ''}" href="${ctx}/agenda" ${active == 'agenda' ? 'aria-current="page"' : ''}><img src="${img}/icon-calendario.svg" width="22" height="22" alt=""> Calendario</a>
    <a class="sb-link sb-link-sm ${active == 'notifications' ? 'active' : ''}" href="${ctx}/notifications" ${active == 'notifications' ? 'aria-current="page"' : ''}><img src="${img}/icon-notificaciones.svg" width="22" height="22" alt=""> Notificaciones</a>
    <a class="sb-link ${active == 'settings' ? 'active' : ''}" href="${ctx}/settings" ${active == 'settings' ? 'aria-current="page"' : ''}><img src="${img}/icon-configuracion.svg" width="22" height="22" alt=""> Configuración</a>
  </nav>
  </c:if>
  <div class="sb-foot">
    <c:set var="pm" value="${empty requestScope.persistMode ? '' : requestScope.persistMode}"/>
    <div class="sb-persist ${pm == 'MYSQL' ? 'is-mysql' : pm == 'RAM' ? 'is-ram' : ''}" id="persistBadge" data-url="${ctx}/api/v1/health?probe=1" data-mode="${pm}" role="status" aria-live="polite" title="Estado de la persistencia">
      <span class="sb-persist-dot" aria-hidden="true"></span>
      <span class="sb-persist-text">${pm == 'MYSQL' ? 'BD: MySQL' : pm == 'RAM' ? 'Modo Respaldo: RAM' : 'Comprobando…'}</span>
    </div>
    <script src="${ctx}/assets/js/persistence-badge.js" defer></script>
    <form method="post" action="${ctx}/logout"><button class="sb-link" type="submit"><img src="${img}/icon-cerrar-sesion.svg" width="22" height="22" alt=""> Cerrar sesión</button></form>
  </div>
</aside>
