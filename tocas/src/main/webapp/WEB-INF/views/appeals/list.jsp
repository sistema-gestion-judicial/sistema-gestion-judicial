<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Mis tocas" subtitle="Aquí puedes consultar y gestionar tus tocas asignadas en el sistema." active="tocas" headClass="page-head-lg">
  <%-- Figma: Barra de opciones | Listado tocas (763:1662) --%>
  <c:set var="img" value="${ctx}/assets/img/figma"/>
  <section class="panel table-panel">
    <form class="filter-bar" method="get" action="${ctx}/tocas">
      <label class="search-box glass-field"><img class="search-ico" src="${img}/icon-buscar.svg" width="20" height="20" alt=""><input type="search" name="q" value="<c:out value='${q}'/>" placeholder="Buscar por folio, juzgado o partes" aria-label="Buscar"></label>
      <%-- Estado: menú propio con el mismo vidrio que el campo cerrado (el select nativo se abría con el estilo del sistema) --%>
      <c:set var="statusLabel" value="${status == 'NEW' ? 'Nuevas' : status == 'UPCOMING' ? 'Próximas' : status == 'CONCLUDED' ? 'Concluidas' : status == 'PENDING' ? 'Por resolver' : 'Todas las tocas'}"/>
      <div class="dropdown glass-select">
        <input type="hidden" name="status" value="<c:out value='${status}'/>" id="statusInput">
        <button type="button" class="range-btn select-btn glass-field" data-bs-toggle="dropdown" data-bs-offset="0,8" aria-expanded="false" aria-label="Estado: ${statusLabel}">
          <span id="statusLabel">${statusLabel}</span>
          <img class="field-chevron" src="${img}/icon-flecha-abajo.svg" width="15" height="8" alt=""></button>
        <ul class="dropdown-menu glass-menu option-menu">
          <li><button type="button" class="dropdown-item js-status-option${status == '' ? ' active' : ''}" data-value=""${status == '' ? ' aria-current="true"' : ''}>Todas las tocas</button></li>
          <li><button type="button" class="dropdown-item js-status-option${status == 'NEW' ? ' active' : ''}" data-value="NEW"${status == 'NEW' ? ' aria-current="true"' : ''}>Nuevas</button></li>
          <li><button type="button" class="dropdown-item js-status-option${status == 'UPCOMING' ? ' active' : ''}" data-value="UPCOMING"${status == 'UPCOMING' ? ' aria-current="true"' : ''}>Próximas</button></li>
          <li><button type="button" class="dropdown-item js-status-option${status == 'CONCLUDED' ? ' active' : ''}" data-value="CONCLUDED"${status == 'CONCLUDED' ? ' aria-current="true"' : ''}>Concluidas</button></li>
          <li><button type="button" class="dropdown-item js-status-option${status == 'PENDING' ? ' active' : ''}" data-value="PENDING"${status == 'PENDING' ? ' aria-current="true"' : ''}>Por resolver</button></li>
        </ul>
      </div>
      <div class="dropdown">
        <button type="button" class="range-btn glass-field" data-bs-toggle="dropdown" data-bs-auto-close="outside" data-bs-offset="0,8" aria-expanded="false">
          <span><c:choose><c:when test="${not empty from or not empty to}">${f:dateNum(from)} – ${f:dateNum(to)}</c:when><c:otherwise>Rango de fechas</c:otherwise></c:choose></span>
          <img class="field-chevron" src="${img}/icon-flecha-abajo.svg" width="15" height="8" alt=""></button>
        <div class="dropdown-menu glass-menu range-menu">
          <p class="menu-title">Fecha de recepción</p>
          <label class="menu-label" for="from">Desde</label><input class="glass-input" type="date" id="from" name="from" value="${from}">
          <label class="menu-label" for="to">Hasta</label><input class="glass-input" type="date" id="to" name="to" value="${to}">
          <div class="menu-actions"><button type="button" class="link-g js-clear-dates">Quitar fechas</button><button type="submit" class="btn btn-dark-g btn-sm-48">Aplicar</button></div>
        </div>
      </div>
      <a class="link-g ms-lg-auto" href="${ctx}/tocas">Limpiar filtros</a>
      <button class="btn btn-dark-g btn-filter" type="submit"><img src="${img}/icon-filtro.svg" width="21" height="21" alt=""> Aplicar filtros</button>
    </form>
    <div class="list-head">
      <h2>EXPEDIENTES ASIGNADOS</h2><span class="list-count">${result.total} registros</span>
      <p>Consulta y da seguimiento a tus tocas en el sistema.</p>
    </div>
    <div class="table-responsive">
    <table class="grid-table">
      <thead><tr><th>TOCA</th><th>PARTES</th><th>FECHAS</th><th>ESTADO</th><th class="text-end">ACCIONES</th></tr></thead>
      <tbody>
      <c:forEach var="a" items="${result.items}">
        <tr>
          <td><strong>${a.number}</strong><small><c:out value="${a.originCourt}"/></small></td>
          <td><c:out value="${a.plaintiff}"/><small>vs. <c:out value="${a.defendant}"/></small></td>
          <td><c:choose><c:when test="${not empty a.nextHearing}">${f:dateShort(a.nextHearing.date)}</c:when><c:otherwise><span class="muted-text">${a.resolutionPending ? 'Ponencia concluida' : 'Sin ponencia'}</span></c:otherwise></c:choose></td>
          <td><span class="tag ${a.stage == 'CONCLUDED' ? 'tag-green' : a.stage == 'UPCOMING' ? 'tag-tan' : 'tag-blue'} tag-dot">${f:appealStage(a.stage)}</span><c:if test="${a.resolutionPending}"><small class="pending-mark">Resolución pendiente</small></c:if></td>
          <td class="text-end"><a class="row-action" href="${ctx}/tocas/detail?id=${a.id}" aria-label="Ver expediente ${a.number}"><img src="${img}/icon-ojo.svg" width="20" height="20" alt=""> Ver</a></td>
        </tr>
      </c:forEach>
      </tbody>
    </table>
    </div>
    <c:if test="${result.total == 0}">
      <c:choose><c:when test="${empty q and empty status and empty from and empty to}">
      <div class="empty-state"><t:icon name="doc" size="48"/><h3>Aún no tiene tocas asignadas</h3>
        <p>Las tocas aparecen aquí cuando Oficialía de Partes las turna a su sala.</p></div>
      </c:when><c:otherwise>
      <div class="empty-state"><t:icon name="search" size="48"/><h3>No hay tocas con esos filtros</h3>
        <p>Pruebe con otro número de toca, juzgado o parte, o limpie los filtros.</p>
        <a class="btn btn-outline-g" href="${ctx}/tocas">Limpiar filtros</a></div>
      </c:otherwise></c:choose>
    </c:if>
    <div class="table-foot">
      <span>Mostrando <c:choose><c:when test="${result.total == 0}">0 de 0</c:when><c:otherwise>${result.firstIndex}–${result.lastIndex} de ${result.total}</c:otherwise></c:choose></span>
      <c:if test="${result.total > 0}">
      <nav class="pager" aria-label="Paginación">
        <a class="pg ${result.page <= 1 ? 'disabled' : ''}" href="?${queryBase}&page=${result.page - 1}" aria-label="Anterior"><img src="${img}/icon-flecha-pag.svg" width="13" height="18.5" alt=""></a>
        <c:forEach var="p" items="${result.window}">
          <c:choose>
            <c:when test="${p == -1}"><span class="pg-gap">…</span></c:when>
            <c:otherwise><a class="pg ${p == result.page ? 'active' : ''}" href="?${queryBase}&page=${p}">${p}</a></c:otherwise>
          </c:choose>
        </c:forEach>
        <a class="pg ${result.page >= result.pages ? 'disabled' : ''}" href="?${queryBase}&page=${result.page + 1}" aria-label="Siguiente"><img class="flip-x" src="${img}/icon-flecha-pag.svg" width="13" height="18.5" alt=""></a>
      </nav></c:if>
    </div>
  </section>
</t:page>
