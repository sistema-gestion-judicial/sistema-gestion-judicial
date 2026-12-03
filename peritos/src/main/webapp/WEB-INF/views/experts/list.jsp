<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Peritos" />
<c:set var="activeNav" value="experts" />
<c:set var="pageScript" value="expert-list.js" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Peritos registrados</h1>
    <p class="page-subtitle">Consulte, registre y edite a los peritos, y cambie su estado.</p>
  </div>
</header>

<section class="summary-cards" aria-label="Resumen">
  <div class="summary-card"><strong><c:out value="${summary.total}" /></strong><span>Peritos registrados</span></div>
  <div class="summary-card"><strong><c:out value="${summary.active}" /></strong><span>Activos</span></div>
  <div class="summary-card"><strong><c:out value="${summary.inactive}" /></strong><span>Inactivos</span></div>
  <div class="summary-card"><strong><c:out value="${summary.certificationExpiring}" /></strong><span>Certificación por vencer</span></div>
  <div class="summary-card"><strong><c:out value="${totalActiveCases}" /></strong><span>Casos activos</span></div>
</section>

<section class="list-card">
  <form class="list-filters" method="get" action="${ctx}/experts">
    <div class="input-group list-search">
      <span class="input-group-text"><i class="bi bi-search"></i></span>
      <input type="search" class="form-control" name="q" value="<c:out value='${query}' />"
             placeholder="Buscar por nombre o materia" aria-label="Buscar por nombre o materia">
    </div>
    <select class="form-select list-select" name="subject" aria-label="Materia" data-auto-submit>
      <option value="">Materia: Todas</option>
      <c:forEach var="subject" items="${subjectOptions}">
        <option value="${subject.code}" ${selectedSubject == subject.code ? 'selected' : ''}>Materia: <c:out value="${subject.label}" /></option>
      </c:forEach>
    </select>
    <select class="form-select list-select" name="status" aria-label="Estado" data-auto-submit>
      <option value="">Estado: Todos</option>
      <option value="active" ${selectedStatus == 'active' ? 'selected' : ''}>Estado: Activos</option>
      <option value="inactive" ${selectedStatus == 'inactive' ? 'selected' : ''}>Estado: Inactivos</option>
    </select>
    <a class="link-dark text-nowrap" href="${ctx}/experts">Limpiar filtros</a>
    <a class="btn btn-primary ms-auto text-nowrap" href="${ctx}/experts/new">Registrar perito</a>
  </form>

  <div class="list-band">
    <div>
      <h2 class="list-band-title">PERITOS REGISTRADOS</h2>
      <p class="list-band-text">Padrón de peritos del sistema y su estado.</p>
    </div>
    <p class="list-band-count"><c:out value="${page.totalItems}" /> registros</p>
  </div>

  <c:choose>
    <c:when test="${empty page.items}">
      <div class="empty-state">
        <span class="empty-state-icon" aria-hidden="true"></span>
        <c:choose>
          <c:when test="${filtered}">
            <p class="empty-state-title">No se encontraron peritos</p>
            <p class="empty-state-text">
              <c:choose>
                <c:when test="${not empty query}">No hay peritos que coincidan con <c:out value="${query}" />. Revise la búsqueda o limpie los filtros.</c:when>
                <c:otherwise>No hay peritos con esos filtros. Revise la búsqueda o limpie los filtros.</c:otherwise>
              </c:choose>
            </p>
          </c:when>
          <c:otherwise>
            <p class="empty-state-title">Todavía no hay peritos registrados</p>
          </c:otherwise>
        </c:choose>
      </div>
    </c:when>
    <c:otherwise>
      <div class="table-responsive">
        <table class="table table-mor list-table">
          <thead>
            <tr>
              <th>NOMBRE</th>
              <th>MATERIAS</th>
              <th>CERTIFICACIONES</th>
              <th>CASOS ACTIVOS</th>
              <th>ESTADO</th>
              <th>ACCIONES</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="expert" items="${page.items}">
              <tr>
                <td class="cell-strong"><c:out value="${expert.fullName}" /></td>
                <td><c:out value="${expert.subjectsText}" /></td>
                <td>
                  <c:choose>
                    <c:when test="${empty expert.currentCertificationStatus}">&mdash;</c:when>
                    <c:otherwise><c:out value="${expert.currentCertificationStatus.label}" /></c:otherwise>
                  </c:choose>
                </td>
                <td><c:out value="${empty activeCases[expert.id] ? 0 : activeCases[expert.id]}" /></td>
                <td>
                  <span class="badge-mor ${expert.active ? 'status-admissible' : 'is-neutral'}">
                    <c:if test="${expert.active}"><span class="dot"></span></c:if>
                    <c:out value="${expert.active ? 'Activo' : 'Inactivo'}" />
                  </span>
                </td>
                <td>
                  <div class="list-actions">
                    <a class="list-action" href="${ctx}/experts/edit?id=${expert.id}"><i class="bi bi-pencil"></i> Editar</a>
                    <button type="button" class="list-action ${expert.active ? 'is-danger' : 'is-success'}" data-bs-toggle="modal" data-bs-target="#statusModal"
                            data-expert-id="${expert.id}" data-expert-name="<c:out value='${expert.fullName}' />"
                            data-expert-active="${expert.active}"
                            data-expert-cases="${empty activeCases[expert.id] ? 0 : activeCases[expert.id]}">
                      <i class="bi bi-power"></i> <c:out value="${expert.active ? 'Desactivar' : 'Activar'}" />
                    </button>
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
      <c:when test="${empty page.items}"><span>Mostrando 0 de ${summary.total} peritos</span></c:when>
      <c:otherwise><span>Mostrando ${page.firstItem}&ndash;${page.lastItem} de ${page.totalItems} peritos</span></c:otherwise>
    </c:choose>
    <c:if test="${page.totalPages > 1}">
      <nav aria-label="Páginas de peritos">
        <ul class="pagination mb-0">
          <c:url var="previousUrl" value="/experts">
            <c:param name="q" value="${query}" />
            <c:param name="subject" value="${selectedSubject}" />
            <c:param name="status" value="${selectedStatus}" />
            <c:param name="page" value="${page.number - 1}" />
          </c:url>
          <li class="page-item ${page.first ? 'disabled' : ''}">
            <a class="page-link" href="${page.first ? '#' : previousUrl}" aria-label="Anterior"><i class="bi bi-chevron-left"></i></a>
          </li>
          <c:forEach var="number" begin="1" end="${page.totalPages}">
            <c:url var="numberUrl" value="/experts">
              <c:param name="q" value="${query}" />
              <c:param name="subject" value="${selectedSubject}" />
              <c:param name="status" value="${selectedStatus}" />
              <c:param name="page" value="${number}" />
            </c:url>
            <li class="page-item ${number == page.number ? 'active' : ''}">
              <a class="page-link" href="${numberUrl}" ${number == page.number ? 'aria-current="page"' : ''}>${number}</a>
            </li>
          </c:forEach>
          <c:url var="nextUrl" value="/experts">
            <c:param name="q" value="${query}" />
            <c:param name="subject" value="${selectedSubject}" />
            <c:param name="status" value="${selectedStatus}" />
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

<div class="modal fade modal-mor" id="statusModal" tabindex="-1" aria-labelledby="statusTitle" aria-hidden="true"
     ${not empty statusError ? 'data-open-on-load' : ''}>
  <div class="modal-dialog modal-dialog-centered">
    <form class="modal-content" method="post" action="${ctx}/experts/status" novalidate>
      <input type="hidden" name="id" value="${statusError.id}">
      <input type="hidden" name="active" value="${statusError.active}">
      <input type="hidden" name="listQuery" value="<c:out value='${pageContext.request.queryString}' />">
      <div class="modal-header">
        <h2 class="modal-title" id="statusTitle" data-text-deactivate="Desactivar perito" data-text-activate="Activar perito">
          <c:out value="${statusError.active ? 'Activar perito' : 'Desactivar perito'}" />
        </h2>
        <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
      </div>
      <div class="modal-body">
        <p data-when="deactivate" ${statusError.active ? 'hidden' : ''}>&iquest;Seguro que desea desactivar a <strong data-expert-name><c:out value="${statusError.name}" /></strong>? Mientras esté inactivo no recibirá nuevas asignaciones automáticas.</p>
        <p class="status-warning" data-cases-warning hidden><i class="bi bi-exclamation-triangle"></i> Tiene <strong data-expert-cases></strong> en curso. Deberá reasignarse a otro perito desde el detalle de cada solicitud.</p>
        <p data-when="activate" ${statusError.active ? '' : 'hidden'}>&iquest;Seguro que desea activar a <strong data-expert-name><c:out value="${statusError.name}" /></strong>? Volverá a recibir asignaciones automáticas según su materia y especialidad.</p>
        <label for="statusReason" class="form-label ${not empty statusError ? 'is-invalid' : ''}">Motivo del cambio de estado *</label>
        <textarea id="statusReason" name="reason" rows="3" maxlength="500"
                  class="form-control ${not empty statusError ? 'is-invalid' : ''}"
                  placeholder="Escriba el motivo&hellip;"><c:out value="${statusError.reason}" /></textarea>
        <div class="invalid-feedback"><c:out value="${statusError.message}" /></div>
      </div>
      <div class="modal-footer">
        <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancelar</button>
        <button type="submit" class="btn ${statusError.active ? 'btn-primary' : 'btn-danger-mor'}" data-text-deactivate="Desactivar perito" data-text-activate="Activar perito">
          <c:out value="${statusError.active ? 'Activar perito' : 'Desactivar perito'}" />
        </button>
      </div>
    </form>
  </div>
</div>

<c:if test="${not empty expertRegistered}">
  <div class="modal fade modal-mor" id="registeredModal" tabindex="-1" aria-labelledby="registeredTitle" aria-hidden="true" data-open-on-load>
    <div class="modal-dialog modal-dialog-centered">
      <div class="modal-content">
        <div class="modal-header">
          <h2 class="modal-title" id="registeredTitle">Perito registrado</h2>
        </div>
        <div class="modal-body">
          <p class="mb-0">El perito se registró correctamente y ya aparece en la lista de peritos.</p>
          <c:if test="${not empty expertTemporaryPassword}">
            <div class="temporary-password">
              <span>Contraseña temporal para su primer acceso</span>
              <strong><c:out value="${expertTemporaryPassword}" /></strong>
              <small>Entréguela al perito. Solo se muestra esta vez y deberá cambiarla al entrar.</small>
            </div>
          </c:if>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-primary" data-bs-dismiss="modal">Aceptar</button>
        </div>
      </div>
    </div>
  </div>
</c:if>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
