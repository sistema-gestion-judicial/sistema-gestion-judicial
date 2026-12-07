<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Bitácora" />
<c:set var="activeNav" value="log" />
<c:set var="pageScript" value="audit-log.js" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Bitácora</h1>
    <p class="page-subtitle">Consulte los movimientos registrados en el sistema: quién hizo qué y cuándo.</p>
  </div>
</header>

<section class="summary-cards" aria-label="Resumen">
  <div class="summary-card"><strong>${total}</strong><span>Movimientos registrados</span></div>
  <div class="summary-card"><strong>${today}</strong><span>Hoy</span></div>
  <div class="summary-card"><strong>${week}</strong><span>Esta semana</span></div>
  <div class="summary-card"><strong>&mdash;</strong><span>Dictámenes enviados</span></div>
  <div class="summary-card"><strong>&mdash;</strong><span>Reasignaciones</span></div>
</section>

<section class="list-card">
  <form class="list-filters" method="get" action="${ctx}/audit-log">
    <div class="input-group list-search">
      <span class="input-group-text"><i class="bi bi-search"></i></span>
      <input type="search" class="form-control" name="q" value="<c:out value='${query}' />"
             placeholder="Buscar por folio o usuario&hellip;" aria-label="Buscar por folio o usuario">
    </div>
    <select class="form-select list-select" name="actor" data-auto-submit aria-label="Usuario">
      <option value="">Usuario: Todos</option>
      <c:forEach var="actor" items="${actors}">
        <option value="<c:out value='${actor}' />" ${selectedActor == actor ? 'selected' : ''}>Usuario: <c:out value="${actor}" /></option>
      </c:forEach>
    </select>
    <select class="form-select list-select" name="action" data-auto-submit aria-label="Acción">
      <option value="">Acción: Todas</option>
      <c:forEach var="action" items="${actionOptions}">
        <option value="${action.code}" ${selectedAction == action.code ? 'selected' : ''}>Acción: <c:out value="${action.label}" /></option>
      </c:forEach>
    </select>
    <select class="form-select list-select" name="period" data-auto-submit aria-label="Fechas">
      <option value="">Fechas: Todas</option>
      <option value="today" ${selectedPeriod == 'today' ? 'selected' : ''}>Fechas: Hoy</option>
      <option value="week" ${selectedPeriod == 'week' ? 'selected' : ''}>Fechas: Esta semana</option>
    </select>
    <a class="link-dark text-nowrap" href="${ctx}/audit-log">Limpiar filtros</a>
  </form>

  <div class="list-band">
    <div>
      <h2 class="list-band-title">MOVIMIENTOS REGISTRADOS</h2>
      <p class="list-band-text">Acciones realizadas en el módulo de peritos.</p>
    </div>
    <p class="list-band-count">${page.totalItems} registros</p>
  </div>

  <c:choose>
    <c:when test="${empty page.items}">
      <div class="empty-state">
        <span class="empty-state-icon" aria-hidden="true"></span>
        <c:choose>
          <c:when test="${filtered}">
            <p class="empty-state-title">No se encontraron movimientos</p>
            <p class="empty-state-text">No hay movimientos con esos filtros. Revise la búsqueda o limpie los filtros.</p>
          </c:when>
          <c:otherwise>
            <p class="empty-state-title">Todavía no hay movimientos registrados</p>
          </c:otherwise>
        </c:choose>
      </div>
    </c:when>
    <c:otherwise>
      <div class="table-responsive">
        <table class="table table-mor list-table is-compact">
          <thead>
            <tr>
              <th>FECHA</th>
              <th>HORA</th>
              <th>FOLIO</th>
              <th>USUARIO</th>
              <th>ACCIÓN</th>
              <th>ESTADO</th>
              <th>ACCIONES</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="entry" items="${page.items}">
              <tr>
                <td>${entry.dateText}</td>
                <td>${entry.timeText}</td>
                <td class="cell-strong">
                  <c:choose>
                    <c:when test="${empty entry.folio}">&mdash;</c:when>
                    <c:otherwise><c:out value="${entry.folio}" /></c:otherwise>
                  </c:choose>
                </td>
                <td>
                  <c:choose>
                    <c:when test="${empty entry.actorName}">&mdash;</c:when>
                    <c:otherwise><c:out value="${entry.actorName}" /></c:otherwise>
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
                <td>
                  <c:if test="${entry.entityType == 'EXPERT'}">
                    <a class="list-action" href="${ctx}/experts/edit?id=${entry.entityId}"><i class="bi bi-eye"></i> Ver</a>
                  </c:if>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>

  <div class="list-footer">
    <c:choose>
      <c:when test="${empty page.items}"><span>Mostrando 0 de ${total} movimientos</span></c:when>
      <c:otherwise><span>Mostrando ${page.firstItem}&ndash;${page.lastItem} de ${page.totalItems} movimientos</span></c:otherwise>
    </c:choose>
    <c:if test="${page.totalPages > 1}">
      <nav aria-label="Páginas de movimientos">
        <ul class="pagination mb-0">
          <c:url var="previousUrl" value="/audit-log">
            <c:param name="q" value="${query}" />
            <c:param name="actor" value="${selectedActor}" />
            <c:param name="action" value="${selectedAction}" />
            <c:param name="period" value="${selectedPeriod}" />
            <c:param name="page" value="${page.number - 1}" />
          </c:url>
          <li class="page-item ${page.first ? 'disabled' : ''}">
            <a class="page-link" href="${page.first ? '#' : previousUrl}" aria-label="Anterior"><i class="bi bi-chevron-left"></i></a>
          </li>
          <c:forEach var="number" begin="1" end="${page.totalPages}">
            <c:url var="numberUrl" value="/audit-log">
              <c:param name="q" value="${query}" />
              <c:param name="actor" value="${selectedActor}" />
              <c:param name="action" value="${selectedAction}" />
              <c:param name="period" value="${selectedPeriod}" />
              <c:param name="page" value="${number}" />
            </c:url>
            <li class="page-item ${number == page.number ? 'active' : ''}">
              <a class="page-link" href="${numberUrl}" ${number == page.number ? 'aria-current="page"' : ''}>${number}</a>
            </li>
          </c:forEach>
          <c:url var="nextUrl" value="/audit-log">
            <c:param name="q" value="${query}" />
            <c:param name="actor" value="${selectedActor}" />
            <c:param name="action" value="${selectedAction}" />
            <c:param name="period" value="${selectedPeriod}" />
            <c:param name="page" value="${page.number + 1}" />
          </c:url>
          <li class="page-item ${page.last ? 'disabled' : ''}">
            <a class="page-link" href="${page.last ? '#' : nextUrl}" aria-label="Siguiente"><i class="bi bi-chevron-right"></i></a>
          </li>
        </ul>
      </nav>
    </c:if>
  </div>
</section>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
