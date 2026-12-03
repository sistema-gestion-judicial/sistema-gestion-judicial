<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Solicitudes" />
<c:set var="activeNav" value="requests" />
<c:set var="pageScript" value="request-list.js" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Solicitudes de peritaje</h1>
    <p class="page-subtitle">Consulte todas las solicitudes y seleccione una para ver su detalle y asignación.</p>
  </div>
</header>

<section class="summary-cards" aria-label="Resumen">
  <div class="summary-card"><strong><c:out value="${summary.total}" /></strong><span>Total de solicitudes</span></div>
  <div class="summary-card"><strong><c:out value="${summary.unassigned}" /></strong><span>Recibidas</span></div>
  <div class="summary-card"><strong><c:out value="${summary.assigned}" /></strong><span>Asignadas</span></div>
  <div class="summary-card"><strong><c:out value="${summary.inProgress}" /></strong><span>En proceso</span></div>
  <div class="summary-card"><strong><c:out value="${summary.concluded}" /></strong><span>Resueltas</span></div>
</section>

<section class="list-card">
  <form class="list-filters" method="get" action="${ctx}/requests">
    <div class="input-group list-search">
      <span class="input-group-text"><i class="bi bi-search"></i></span>
      <input type="search" class="form-control" name="q" value="<c:out value='${query}' />"
             placeholder="Buscar folio o expediente" aria-label="Buscar folio o expediente">
    </div>
    <select class="form-select list-select" name="subject" aria-label="Materia" data-auto-submit>
      <option value="">Materia: Todas</option>
      <c:forEach var="subject" items="${subjectOptions}">
        <option value="${subject.code}" ${selectedSubject == subject.code ? 'selected' : ''}>Materia: <c:out value="${subject.label}" /></option>
      </c:forEach>
    </select>
    <select class="form-select list-select" name="status" aria-label="Estado" data-auto-submit>
      <option value="">Estado: Todos</option>
      <c:forEach var="status" items="${statusOptions}">
        <option value="${status.code}" ${selectedStatus == status.code ? 'selected' : ''}>Estado: <c:out value="${status.label}" /></option>
      </c:forEach>
    </select>
    <select class="form-select list-select" name="period" aria-label="Fechas" data-auto-submit>
      <option value="">Fechas: Todas</option>
      <option value="today" ${selectedPeriod == 'today' ? 'selected' : ''}>Fechas: Hoy</option>
      <option value="week" ${selectedPeriod == 'week' ? 'selected' : ''}>Fechas: Esta semana</option>
    </select>
    <a class="link-dark text-nowrap" href="${ctx}/requests">Limpiar filtros</a>
    <button type="submit" class="btn btn-primary text-nowrap">Aplicar filtros</button>
  </form>

  <div class="list-band">
    <div>
      <h2 class="list-band-title">SOLICITUDES DE PERITAJE</h2>
      <p class="list-band-text">Solicitudes recibidas desde Audiencias y su asignación.</p>
    </div>
    <p class="list-band-count"><c:out value="${page.totalItems}" /> registros</p>
  </div>

  <c:choose>
    <c:when test="${empty page.items}">
      <div class="empty-state">
        <span class="empty-state-icon" aria-hidden="true"></span>
        <c:choose>
          <c:when test="${filtered}">
            <p class="empty-state-title">No se encontraron solicitudes</p>
            <p class="empty-state-text">
              <c:choose>
                <c:when test="${not empty query}">No hay solicitudes que coincidan con <c:out value="${query}" />. Revise la búsqueda o limpie los filtros.</c:when>
                <c:otherwise>No hay solicitudes con esos filtros. Revise la búsqueda o limpie los filtros.</c:otherwise>
              </c:choose>
            </p>
          </c:when>
          <c:otherwise>
            <p class="empty-state-title">Todavía no hay solicitudes de peritaje</p>
          </c:otherwise>
        </c:choose>
      </div>
    </c:when>
    <c:otherwise>
      <div class="table-responsive">
        <table class="table table-mor list-table">
          <thead>
            <tr>
              <th>FOLIO</th>
              <th>EXPEDIENTE</th>
              <th>MATERIA</th>
              <th>FECHA DE SOLICITUD</th>
              <th>PERITO ASIGNADO</th>
              <th>ESTADO</th>
              <th>ACCIONES</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="row" items="${page.items}">
              <tr>
                <td class="cell-strong"><c:out value="${row.request.folio}" /></td>
                <td><c:out value="${row.request.caseFileNumber}" /></td>
                <td><c:out value="${row.request.subject.label}" /></td>
                <td><c:out value="${row.request.receivedDateText}" /></td>
                <td>
                  <c:choose>
                    <c:when test="${empty row.expertName}">Sin asignar</c:when>
                    <c:otherwise><c:out value="${row.expertName}" /></c:otherwise>
                  </c:choose>
                </td>
                <td>
                  <span class="badge-mor request-status ${row.request.status.badgeClass}">
                    <c:if test="${row.request.status.badgeClass == 'is-received'}"><span class="dot"></span></c:if>
                    <c:out value="${row.request.status.label}" />
                  </span>
                </td>
                <td>
                  <div class="list-actions">
                    <c:url var="detailUrl" value="/requests/detail">
                      <c:param name="folio" value="${row.request.folio}" />
                    </c:url>
                    <a class="list-action" href="${detailUrl}"><i class="bi bi-eye"></i> Ver</a>
                  </div>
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
      <c:when test="${empty page.items}"><span>Mostrando 0 de ${summary.total} solicitudes</span></c:when>
      <c:otherwise><span>Mostrando ${page.firstItem}&ndash;${page.lastItem} de ${page.totalItems} solicitudes</span></c:otherwise>
    </c:choose>
    <c:if test="${page.totalPages > 1}">
      <nav aria-label="Páginas de solicitudes">
        <ul class="pagination mb-0">
          <c:url var="previousUrl" value="/requests">
            <c:param name="q" value="${query}" />
            <c:param name="subject" value="${selectedSubject}" />
            <c:param name="status" value="${selectedStatus}" />
            <c:param name="period" value="${selectedPeriod}" />
            <c:param name="page" value="${page.number - 1}" />
          </c:url>
          <li class="page-item ${page.first ? 'disabled' : ''}">
            <a class="page-link" href="${page.first ? '#' : previousUrl}" aria-label="Anterior"><i class="bi bi-chevron-left"></i></a>
          </li>
          <c:forEach var="number" begin="1" end="${page.totalPages}">
            <c:choose>
              <c:when test="${number == 1 or number == page.totalPages or (number >= page.number - 1 and number <= page.number + 1)}">
                <c:url var="numberUrl" value="/requests">
                  <c:param name="q" value="${query}" />
                  <c:param name="subject" value="${selectedSubject}" />
                  <c:param name="status" value="${selectedStatus}" />
                  <c:param name="period" value="${selectedPeriod}" />
                  <c:param name="page" value="${number}" />
                </c:url>
                <li class="page-item ${number == page.number ? 'active' : ''}">
                  <a class="page-link" href="${numberUrl}" ${number == page.number ? 'aria-current="page"' : ''}>${number}</a>
                </li>
              </c:when>
              <c:when test="${number == page.number - 2 or number == page.number + 2}">
                <li class="page-item disabled"><span class="page-link page-gap">&hellip;</span></li>
              </c:when>
            </c:choose>
          </c:forEach>
          <c:url var="nextUrl" value="/requests">
            <c:param name="q" value="${query}" />
            <c:param name="subject" value="${selectedSubject}" />
            <c:param name="status" value="${selectedStatus}" />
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
