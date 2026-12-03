<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="req" value="${row.request}" />
<c:set var="pageTitle" value="Detalle de solicitud" />
<c:set var="crumbParent" value="Solicitudes" />
<c:set var="crumbParentUrl" value="/requests" />
<c:set var="activeNav" value="requests" />
<c:set var="pageStyle" value="request-detail.css" />
<c:set var="pageScript" value="request-detail.js" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="page-head is-form">
  <div class="page-head-main">
    <a class="back-link" href="${ctx}/requests"><i class="bi bi-arrow-left"></i> Volver a Solicitudes</a>
    <h1 class="page-title">Solicitud <c:out value="${req.folio}" /></h1>
    <p class="page-subtitle">
      Expediente <c:out value="${req.caseFileNumber}" /> &middot; <c:out value="${req.subject.label}" />
      <span class="badge-mor ${req.status.badgeClass} ms-2"><span class="dot"></span><c:out value="${req.status.label}" /></span>
    </p>
  </div>
  <div class="page-head-side">
    <c:url var="caseFileUrl" value="/case-files/detail">
      <c:param name="number" value="${req.caseFileNumber}" />
    </c:url>
    <a class="btn btn-secondary" href="${caseFileUrl}">Ver expediente completo</a>
    <c:if test="${not empty row.expert}">
      <button type="button" class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#noticeModal">Notificar al perito</button>
    </c:if>
  </div>
</header>

<div class="home-row">
  <div>
    <section class="home-card">
      <div class="home-card-header">
        <h2 class="home-card-title">Datos de la solicitud</h2>
      </div>
      <div class="detail-body">
        <dl class="detail-grid">
          <div><dt>Folio</dt><dd><c:out value="${req.folio}" /></dd></div>
          <div><dt>Fecha de solicitud</dt><dd><c:out value="${req.receivedDateText}" /></dd></div>
          <div><dt>Número de expediente</dt><dd><c:out value="${req.caseFileNumber}" /></dd></div>
          <div><dt>Materia</dt><dd><c:out value="${req.subject.label}" /></dd></div>
          <div><dt>Especialidad requerida</dt><dd><c:out value="${req.specialty}" /></dd></div>
          <div><dt>Origen</dt><dd>Audiencias</dd></div>
        </dl>
        <div class="detail-block">
          <p class="detail-label">Razón o justificación</p>
          <p class="detail-text"><c:out value="${req.justification}" /></p>
        </div>
        <div class="detail-block">
          <p class="detail-label">Anexos a revisar (enviados por el abogado)</p>
          <c:choose>
            <c:when test="${empty req.annexes}">
              <p class="detail-text">Sin anexos.</p>
            </c:when>
            <c:otherwise>
              <ul class="detail-annexes">
                <c:forEach var="annex" items="${req.annexes}">
                  <c:url var="annexUrl" value="/requests/annex">
                    <c:param name="folio" value="${req.folio}" />
                    <c:param name="id" value="${annex.id}" />
                  </c:url>
                  <li><a href="${annexUrl}" target="_blank" rel="noopener"><c:out value="${annex.fileName}" /></a> <span>(<c:out value="${annex.sizeText}" />)</span></li>
                </c:forEach>
              </ul>
            </c:otherwise>
          </c:choose>
        </div>
      </div>
    </section>

    <section class="home-card">
      <div class="home-card-header">
        <h2 class="home-card-title">
          Perito asignado
          <c:if test="${not empty history}">
            <span class="assignment-tag"><i class="bi ${history[history.size() - 1].type == 'AUTOMATIC' ? 'bi-lightning' : 'bi-person-check'}"></i>
              <c:out value="${history[history.size() - 1].type.label}" /></span>
          </c:if>
        </h2>
        <c:if test="${req.status.assignable}">
          <button type="button" class="btn btn-secondary" data-bs-toggle="modal" data-bs-target="#assignmentModal">
            <c:out value="${empty row.expert ? 'Asignar' : 'Editar'}" />
          </button>
        </c:if>
      </div>
      <div class="detail-body">
        <c:choose>
          <c:when test="${not empty row.expert}">
            <div class="assigned-expert">
              <span class="assigned-expert-avatar" aria-hidden="true"><i class="bi bi-person"></i></span>
              <div>
                <p class="assigned-expert-name"><c:out value="${row.expert.fullName}" /></p>
                <p class="assigned-expert-meta">
                  <c:out value="${row.expert.specialty}" /> &middot; <c:out value="${row.expert.subjectsText}" /> &middot;
                  ${expertCases}${expertCases == 1 ? ' caso activo' : ' casos activos'}
                </p>
              </div>
            </div>
          </c:when>
          <c:otherwise>
            <p class="detail-text">Sin perito asignado. No hay un perito activo de la materia y la especialidad requeridas con certificación vigente; asígnelo de forma manual.</p>
          </c:otherwise>
        </c:choose>
        <c:if test="${not empty history}">
          <p class="assignment-note"><i class="bi bi-info-circle"></i> <c:out value="${history[history.size() - 1].reason}" /></p>
        </c:if>
      </div>
    </section>
  </div>

  <div>
    <section class="home-card">
      <div class="home-card-header is-plain">
        <h2 class="home-card-title is-small">Seguimiento</h2>
      </div>
      <ol class="timeline">
        <c:forEach var="entry" items="${timeline}">
          <li>
            <strong><c:out value="${entry.actionLabel}" /></strong>
            <span>${entry.dateText} ${entry.timeText}<c:if test="${entry.actorType == 'API_CLIENT'}"> &middot; desde Audiencias</c:if></span>
            <c:if test="${not empty entry.reason and entry.action != 'REQUEST_AUTO_ASSIGNED'}"><span><c:out value="${entry.reason}" /></span></c:if>
          </li>
        </c:forEach>
      </ol>
    </section>

    <section class="home-card is-hearing">
      <div class="home-card-header is-plain">
        <h2 class="home-card-title is-small"><i class="bi bi-calendar3"></i> Próxima audiencia</h2>
      </div>
      <c:choose>
        <c:when test="${empty req.nextHearingAt}">
          <p class="home-card-text">No hay audiencias programadas.</p>
        </c:when>
        <c:otherwise>
          <p class="home-card-text"><c:out value="${req.nextHearingText}" /></p>
        </c:otherwise>
      </c:choose>
    </section>
  </div>
</div>

<c:if test="${req.status.assignable}">
  <div class="modal fade modal-mor" id="assignmentModal" tabindex="-1" aria-labelledby="assignmentTitle" aria-hidden="true"
       ${not empty assignmentError ? 'data-open-on-load' : ''}>
    <div class="modal-dialog modal-dialog-centered">
      <form class="modal-content" method="post" action="${ctx}/requests/assignment" novalidate>
        <input type="hidden" name="folio" value="<c:out value='${req.folio}' />">
        <div class="modal-header">
          <h2 class="modal-title" id="assignmentTitle"><c:out value="${empty row.expert ? 'Asignar perito' : 'Editar perito asignado'}" /></h2>
          <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
        </div>
        <div class="modal-body">
          <c:choose>
            <c:when test="${empty row.expert}">
              <p>Elija de forma manual el perito que atenderá la solicitud.</p>
            </c:when>
            <c:otherwise>
              <p>Cambie de forma manual el perito que el sistema asignó.</p>
              <p class="assignment-current">Perito actual: <strong><c:out value="${row.expert.fullName}" /></strong></p>
            </c:otherwise>
          </c:choose>
          <label for="assignmentExpert" class="form-label ${not empty assignmentError.errors.expertId ? 'is-invalid' : ''}">Nuevo perito *</label>
          <select id="assignmentExpert" name="expertId" class="form-select ${not empty assignmentError.errors.expertId ? 'is-invalid' : ''}">
            <option value="">Seleccione un perito activo de la materia <c:out value="${req.subject.label}" /></option>
            <c:forEach var="candidate" items="${candidates}">
              <c:if test="${candidate.expert.id != row.request.expertId}">
                <option value="${candidate.expert.id}" ${assignmentError.expertId == candidate.expert.id.toString() ? 'selected' : ''}>
                  <c:out value="${candidate.expert.fullName}" /> &middot; <c:out value="${candidate.expert.specialty}" /> &middot; ${candidate.activeCases}${candidate.activeCases == 1 ? ' caso activo' : ' casos activos'}
                </option>
              </c:if>
            </c:forEach>
          </select>
          <div class="invalid-feedback"><c:out value="${assignmentError.errors.expertId}" /></div>
          <label for="assignmentReason" class="form-label mt-3 ${not empty assignmentError.errors.reason ? 'is-invalid' : ''}">Motivo del cambio *</label>
          <textarea id="assignmentReason" name="reason" rows="4" maxlength="500"
                    class="form-control ${not empty assignmentError.errors.reason ? 'is-invalid' : ''}"
                    placeholder="Escriba el motivo de la asignación&hellip;"><c:out value="${assignmentError.reason}" /></textarea>
          <div class="invalid-feedback"><c:out value="${assignmentError.errors.reason}" /></div>
          <p class="form-text mb-0">El cambio quedará registrado en la bitácora.</p>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancelar</button>
          <button type="submit" class="btn btn-primary">Guardar cambio</button>
        </div>
      </form>
    </div>
  </div>
</c:if>

<c:if test="${not empty row.expert}">
  <div class="modal fade modal-mor" id="noticeModal" tabindex="-1" aria-labelledby="noticeTitle" aria-hidden="true"
       ${not empty expertAssigned ? 'data-open-on-load' : ''}>
    <div class="modal-dialog modal-dialog-centered">
      <form class="modal-content" method="post" action="${ctx}/requests/notify">
        <input type="hidden" name="folio" value="<c:out value='${req.folio}' />">
        <div class="modal-header">
          <h2 class="modal-title" id="noticeTitle">Confirmar notificación</h2>
          <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
        </div>
        <div class="modal-body">
          <p class="mb-0">&iquest;Desea notificar a <strong><c:out value="${row.expert.fullName}" /></strong> que tiene asignada la solicitud <strong><c:out value="${req.folio}" /></strong>?</p>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancelar</button>
          <button type="submit" class="btn btn-primary">Notificar al perito</button>
        </div>
      </form>
    </div>
  </div>
</c:if>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
