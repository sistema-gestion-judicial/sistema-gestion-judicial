<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Solicitudes de demanda" />
<c:set var="activeNav" value="requests" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Solicitudes de demanda</h1>
    <p class="page-subtitle">
      Consulte y califique las solicitudes recibidas en la Oficialía de Partes de
      <c:out value="${sessionScope.currentUser.courtName}" />.
    </p>
  </div>
  <div class="d-flex flex-column align-items-end gap-3">
    <c:if test="${sessionScope.currentUser.clerk}">
      <a class="btn btn-primary" href="${ctx}/demand-requests/new">
        <i class="bi bi-plus-lg me-1"></i> Registrar solicitud
      </a>
    </c:if>
  </div>
</header>

<c:if test="${not empty flashMessage}">
  <div class="alert alert-mor-info d-flex gap-2 align-items-start" role="status">
    <i class="bi bi-info-circle mt-1"></i> <span><c:out value="${flashMessage}" /></span>
  </div>
</c:if>

<form class="filter-bar" method="get" action="${ctx}/demand-requests" novalidate>
  <div class="row g-3 align-items-start">
    <div class="col-md-4 col-lg-3">
      <input type="search" class="form-control" name="folio" value="<c:out value='${filter.folio}' />"
             placeholder="Folio" aria-label="Folio">
    </div>
    <div class="col-md-4 col-lg-3">
      <input type="search" class="form-control" name="plaintiff" value="<c:out value='${filter.plaintiff}' />"
             placeholder="Demandante: nombre, RFC o CURP" aria-label="Demandante: nombre, RFC o CURP">
    </div>
    <div class="col-md-4 col-lg-3">
      <input type="search" class="form-control" name="defendant" value="<c:out value='${filter.defendant}' />"
             placeholder="Demandado: nombre, RFC o CURP" aria-label="Demandado: nombre, RFC o CURP">
    </div>
    <div class="col-md-6 col-lg-3">
      <select class="form-select" name="matter" aria-label="Materia">
        <option value="">Materia: Todas</option>
        <c:forEach var="matter" items="${matters}">
          <option value="<c:out value='${matter}' />" ${filter.matter == matter ? 'selected' : ''}>
            <c:out value="${matter}" />
          </option>
        </c:forEach>
      </select>
    </div>
    <div class="col-md-6 col-lg-3">
      <select class="form-select" name="status" aria-label="Estado">
        <option value="">Estado: Todos</option>
        <c:forEach var="status" items="${statuses}">
          <option value="${status.name()}" ${filter.statusName == status.name() ? 'selected' : ''}>
            <c:out value="${status.label}" />
          </option>
        </c:forEach>
      </select>
    </div>
    <div class="col-md-6 col-lg-3">
      <div class="input-group has-validation">
        <span class="input-group-text">Desde</span>
        <input type="date" class="form-control ${not empty errors.receivedFrom ? 'is-invalid' : ''}"
               name="receivedFrom" value="<c:out value='${filter.receivedFrom}' />"
               aria-label="Recibidas desde">
        <div class="invalid-feedback"><c:out value="${errors.receivedFrom}" /></div>
      </div>
    </div>
    <div class="col-md-6 col-lg-3">
      <div class="input-group has-validation">
        <span class="input-group-text">Hasta</span>
        <input type="date" class="form-control ${not empty errors.receivedTo ? 'is-invalid' : ''}"
               name="receivedTo" value="<c:out value='${filter.receivedTo}' />"
               aria-label="Recibidas hasta">
        <div class="invalid-feedback"><c:out value="${errors.receivedTo}" /></div>
      </div>
    </div>
    <div class="col-lg-3 d-flex justify-content-lg-end align-items-center gap-3">
      <a class="link-dark text-nowrap" href="${ctx}/demand-requests">Limpiar filtros</a>
      <button type="submit" class="btn btn-primary text-nowrap">
        <i class="bi bi-funnel me-1"></i> Aplicar filtros
      </button>
    </div>
  </div>
</form>

<div class="card-mor overflow-hidden">
  <div class="card-mor-header">
    <div>
      <h2 class="card-mor-title">Solicitudes recibidas</h2>
      <p class="card-mor-subtitle">Solicitudes de demanda capturadas en la Oficialía de Partes del juzgado.</p>
    </div>
    <p class="card-mor-count"><c:out value="${page.totalItems}" /> registros</p>
  </div>
  <c:choose>
    <c:when test="${empty page.items}">
      <div class="empty-state">
        <span class="empty-state-icon" aria-hidden="true"></span>
        <p class="empty-state-title">No se encontraron solicitudes</p>
        <c:if test="${filter.filtered}">
          <p class="empty-state-text">Pruebe con otros filtros o límpielos para ver todas las solicitudes.</p>
          <a class="btn btn-outline-primary" href="${ctx}/demand-requests">Limpiar filtros</a>
        </c:if>
      </div>
    </c:when>
    <c:otherwise>
      <div class="table-responsive">
        <table class="table table-mor">
          <thead>
            <tr>
              <th>Folio</th>
              <th>Demandante</th>
              <th>Demandado</th>
              <th>Materia</th>
              <th>Recepción</th>
              <th>Estado</th>
              <th class="text-end">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="demandRequest" items="${page.items}">
              <tr>
                <td><span class="cell-strong"><c:out value="${demandRequest.folio}" /></span></td>
                <td>
                  <c:out value="${demandRequest.plaintiff.displayName}" />
                  <c:if test="${not empty demandRequest.plaintiff.personId}">
                    <span class="cell-sub"><c:out value="${demandRequest.plaintiff.personId}" /></span>
                  </c:if>
                </td>
                <td>
                  <c:out value="${demandRequest.defendant.displayName}" />
                  <c:if test="${not empty demandRequest.defendant.personId}">
                    <span class="cell-sub"><c:out value="${demandRequest.defendant.personId}" /></span>
                  </c:if>
                </td>
                <td><c:out value="${demandRequest.matter}" /></td>
                <td class="text-nowrap"><c:out value="${demandRequest.receivedDateText}" /></td>
                <td>
                  <span class="badge-mor ${demandRequest.status.cssClass}">
                    <span class="dot"></span> <c:out value="${demandRequest.status.label}" />
                  </span>
                </td>
                <td class="text-end text-nowrap">
                  <c:url var="detailUrl" value="/demand-requests/detail">
                    <c:param name="folio" value="${demandRequest.folio}" />
                  </c:url>
                  <a class="row-action" href="${detailUrl}"
                     aria-label="Ver solicitud ${demandRequest.folio}">
                    <span class="icon-eye" aria-hidden="true"></span> Ver
                  </a>
                  <c:if test="${demandRequest.pending and sessionScope.currentUser.clerk}">
                    <c:url var="ruleUrl" value="/demand-requests/rule">
                      <c:param name="folio" value="${demandRequest.folio}" />
                    </c:url>
                    <a class="row-action" href="${ruleUrl}"
                       aria-label="Calificar solicitud ${demandRequest.folio}">
                      <i class="bi bi-clipboard-check" aria-hidden="true"></i> Calificar
                    </a>
                  </c:if>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>
  <div class="card-mor-footer">
    <span>
      Mostrando <c:out value="${page.firstItem}" />–<c:out value="${page.lastItem}" />
      de <c:out value="${page.totalItems}" />
    </span>
    <c:if test="${page.totalPages > 1}">
      <%-- Every page link keeps the filters; only the page number changes --%>
      <c:url var="pageBase" value="/demand-requests">
        <c:param name="folio" value="${filter.folio}" />
        <c:param name="plaintiff" value="${filter.plaintiff}" />
        <c:param name="defendant" value="${filter.defendant}" />
        <c:param name="matter" value="${filter.matter}" />
        <c:param name="status" value="${filter.statusName}" />
        <c:param name="receivedFrom" value="${filter.receivedFrom}" />
        <c:param name="receivedTo" value="${filter.receivedTo}" />
      </c:url>
      <c:set var="previousUrl" value="${pageBase}&amp;page=${page.number - 1}" />
      <c:set var="nextUrl" value="${pageBase}&amp;page=${page.number + 1}" />
      <nav aria-label="Páginas de solicitudes">
        <ul class="pagination mb-0">
          <li class="page-item ${page.first ? 'disabled' : ''}">
            <a class="page-link" href="${page.first ? '#' : previousUrl}"
               aria-label="Anterior">&laquo;</a>
          </li>
          <c:forEach var="number" begin="1" end="${page.totalPages}">
            <li class="page-item ${number == page.number ? 'active' : ''}">
              <a class="page-link" href="${pageBase}&amp;page=${number}"
                 ${number == page.number ? 'aria-current="page"' : ''}><c:out value="${number}" /></a>
            </li>
          </c:forEach>
          <li class="page-item ${page.last ? 'disabled' : ''}">
            <a class="page-link" href="${page.last ? '#' : nextUrl}"
               aria-label="Siguiente">&raquo;</a>
          </li>
        </ul>
      </nav>
    </c:if>
  </div>
</div>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
