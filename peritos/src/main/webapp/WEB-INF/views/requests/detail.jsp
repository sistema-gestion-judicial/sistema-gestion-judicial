<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="req" value="${row.request}" />
<c:set var="lastAssignment" value="${empty history ? null : history[history.size() - 1]}" />
<c:set var="pageTitle" value="Detalle de solicitud" />
<c:set var="crumbParent" value="Solicitudes" />
<c:set var="crumbParentUrl" value="/requests" />
<c:set var="activeNav" value="requests" />
<c:set var="pageStyle" value="request-detail.css" />
<c:set var="pageScript" value="request-detail.js" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>
<c:url var="caseFileUrl" value="/case-files/detail">
  <c:param name="number" value="${req.caseFileNumber}" />
</c:url>
<c:url var="hearingsUrl" value="/case-files/hearings">
  <c:param name="number" value="${req.caseFileNumber}" />
</c:url>
<c:url var="logUrl" value="/audit-log">
  <c:param name="q" value="${req.folio}" />
</c:url>

<header class="page-head is-form">
  <div class="page-head-main">
    <a class="back-link" href="${ctx}/requests"><i class="bi bi-arrow-left"></i> Volver a Solicitudes</a>
    <div class="detail-title">
      <h1 class="page-title">Solicitud <c:out value="${req.folio}" /></h1>
      <span class="badge-mor request-status ${req.status.badgeClass}">
        <c:if test="${req.status.badgeClass == 'is-received'}"><span class="dot"></span></c:if>
        <c:out value="${req.status.label}" />
      </span>
    </div>
    <p class="page-subtitle">
      Expediente <c:out value="${req.caseFileNumber}" /> &middot; <c:out value="${req.subject.label}" /><c:if test="${not empty caseFile.courtName}"> &middot; <c:out value="${caseFile.courtName}" /></c:if>
    </p>
  </div>
  <div class="page-head-side">
    <a class="btn btn-secondary" href="${caseFileUrl}">Ver expediente completo</a>
    <c:if test="${not empty row.expert}">
      <button type="button" class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#noticeModal">Notificar al perito</button>
    </c:if>
  </div>
</header>

<nav class="detail-tabs" aria-label="Secciones de la solicitud">
  <span class="detail-tab active" aria-current="page">Resumen</span>
  <a class="detail-tab" href="${caseFileUrl}">Expediente completo</a>
  <c:choose>
    <c:when test="${req.status.assignable}">
      <button type="button" class="detail-tab" data-bs-toggle="modal" data-bs-target="#assignmentModal">Asignación</button>
    </c:when>
    <c:otherwise><span class="detail-tab is-disabled">Asignación</span></c:otherwise>
  </c:choose>
  <c:choose>
    <c:when test="${reportSent}">
      <c:url var="reportUrl" value="/requests/report">
        <c:param name="folio" value="${req.folio}" />
      </c:url>
      <a class="detail-tab" href="${reportUrl}">Dictamen</a>
    </c:when>
    <c:otherwise><span class="detail-tab is-disabled">Dictamen</span></c:otherwise>
  </c:choose>
  <a class="detail-tab" href="${logUrl}">Bitácora</a>
</nav>

<div class="detail-layout">
  <div>
    <section class="home-card detail-card">
      <h2 class="home-card-title">Datos de la solicitud</h2>
      <dl class="detail-grid">
        <div><dt>Folio</dt><dd><c:out value="${req.folio}" /></dd></div>
        <div><dt>Fecha de solicitud</dt><dd><c:out value="${req.receivedDateText}" /></dd></div>
        <div><dt>Número de expediente</dt><dd><c:out value="${req.caseFileNumber}" /></dd></div>
        <div><dt>Materia</dt><dd><c:out value="${req.subject.label}" /></dd></div>
        <div><dt>Especialidad requerida</dt><dd><c:out value="${req.specialty}" /></dd></div>
        <div>
          <dt>Participantes</dt>
          <dd>
            <c:choose>
              <c:when test="${empty caseFile}">&mdash;</c:when>
              <c:otherwise><c:out value="${caseFile.partiesText}" /></c:otherwise>
            </c:choose>
          </dd>
        </div>
      </dl>
      <div class="detail-block">
        <p class="detail-label">Razón o justificación</p>
        <p class="detail-text is-strong"><c:out value="${req.justification}" /></p>
      </div>
      <div class="detail-block">
        <p class="detail-label">Anexos a revisar (enviados por el abogado)</p>
        <c:choose>
          <c:when test="${empty req.annexes}">
            <p class="detail-text">Sin anexos.</p>
          </c:when>
          <c:otherwise>
            <p class="detail-annexes">
              <c:forEach var="annex" items="${req.annexes}" varStatus="loop">
                <c:url var="annexUrl" value="/requests/annex">
                  <c:param name="folio" value="${req.folio}" />
                  <c:param name="id" value="${annex.id}" />
                </c:url>
                <a href="${annexUrl}" target="_blank" rel="noopener"><c:out value="${annex.fileName}" /></a><c:if test="${not loop.last}"> &middot; </c:if>
              </c:forEach>
            </p>
          </c:otherwise>
        </c:choose>
      </div>
    </section>

    <section class="home-card detail-card">
      <div class="detail-card-head">
        <h2 class="home-card-title">Perito asignado</h2>
        <c:if test="${not empty lastAssignment}">
          <span class="assignment-tag">
            <i class="bi ${lastAssignment.type == 'AUTOMATIC' ? 'bi-lightning' : 'bi-person-check'}" aria-hidden="true"></i>
            Asignación <c:out value="${lastAssignment.type == 'AUTOMATIC' ? 'automática' : 'manual'}" />
          </span>
        </c:if>
        <c:if test="${req.status.assignable}">
          <button type="button" class="btn btn-secondary ms-auto" data-bs-toggle="modal" data-bs-target="#assignmentModal">
            <c:out value="${empty row.expert ? 'Asignar' : 'Editar'}" />
          </button>
        </c:if>
      </div>
      <c:choose>
        <c:when test="${not empty row.expert}">
          <div class="assigned-expert">
            <span class="assigned-expert-avatar" aria-hidden="true"><i class="bi bi-person"></i></span>
            <div>
              <p class="assigned-expert-name"><c:out value="${row.expert.fullName}" /></p>
              <p class="assigned-expert-meta">
                <c:out value="${row.expert.subjectsText}" /> &middot; Especialidad <c:out value="${row.expert.specialty}" />
                <c:if test="${not empty row.expert.currentCertificationStatus}"> &middot; Certificación <c:out value="${row.expert.currentCertificationStatus.label == 'Vigente' ? 'vigente' : 'vencida'}" /></c:if>
                &middot; ${expertCases}${expertCases == 1 ? ' caso activo' : ' casos activos'}
              </p>
            </div>
          </div>
          <p class="assignment-note">
            <i class="bi bi-info-circle" aria-hidden="true"></i>
            <span>
              <c:choose>
                <c:when test="${lastAssignment.type == 'AUTOMATIC'}">
                  El sistema eligió a este perito porque atiende la materia <c:out value="${req.subject.label}" />, tiene la especialidad <c:out value="${req.specialty}" /> y tiene la menor carga de trabajo. Use &ldquo;Editar&rdquo; para cambiarlo de forma manual.
                </c:when>
                <c:otherwise>
                  Motivo de asignación: <c:out value="${lastAssignment.reason}" />
                </c:otherwise>
              </c:choose>
            </span>
          </p>
        </c:when>
        <c:otherwise>
          <p class="assignment-note">
            <i class="bi bi-info-circle" aria-hidden="true"></i>
            <span>No hay un perito activo de la materia <c:out value="${req.subject.label}" /> con la especialidad <c:out value="${req.specialty}" /> y certificación vigente. Use &ldquo;Asignar&rdquo; para elegirlo de forma manual.</span>
          </p>
        </c:otherwise>
      </c:choose>
    </section>
  </div>

  <div>
    <section class="home-card detail-card">
      <h2 class="home-card-title">Seguimiento</h2>
      <ol class="tracker">
        <li class="is-done">
          <strong>Solicitud recibida</strong>
          <span><c:out value="${req.receivedDateText}" /> &middot; desde Audiencias</span>
        </li>
        <li class="${empty row.expert ? 'is-current' : 'is-done'}">
          <strong>Perito asignado</strong>
          <c:choose>
            <c:when test="${empty row.expert}"><span>Pendiente</span></c:when>
            <c:otherwise><span><c:out value="${lastAssignment.assignedDateText}" /> &middot; <c:out value="${lastAssignment.type == 'AUTOMATIC' ? 'automática' : 'manual'}" /></span></c:otherwise>
          </c:choose>
        </li>
        <li class="${req.status == 'CONCLUDED' ? 'is-done' : (empty row.expert ? '' : 'is-current')}">
          <strong>Dictamen en elaboración</strong>
          <c:if test="${not empty row.expert and req.status != 'CONCLUDED'}"><span class="tracker-badge">En espera</span></c:if>
        </li>
        <li class="${req.status == 'CONCLUDED' ? 'is-done' : ''}">
          <span class="tracker-title">Dictamen recibido en audiencia</span>
          <span>
            <c:choose>
              <c:when test="${empty req.nextHearingAt}">Sin fecha</c:when>
              <c:otherwise><c:out value="${req.nextHearingDateText}" /></c:otherwise>
            </c:choose>
            &middot; <c:out value="${req.status == 'CONCLUDED' ? 'Recibido' : 'Pendiente'}" />
          </span>
        </li>
      </ol>
    </section>

    <section class="home-card detail-card is-hearing">
      <h2 class="home-card-title is-small"><i class="bi bi-calendar3"></i> Próxima audiencia</h2>
      <c:choose>
        <c:when test="${empty req.nextHearingAt}">
          <p class="detail-text">No hay audiencias programadas.</p>
        </c:when>
        <c:otherwise>
          <div class="hearing">
            <span class="hearing-date"><strong>${req.nextHearingDay}</strong>${req.nextHearingMonth}</span>
            <div>
              <p class="hearing-title">Recepción del dictamen pericial</p>
              <p class="hearing-time"><c:out value="${req.nextHearingTime}" /></p>
            </div>
          </div>
        </c:otherwise>
      </c:choose>
      <a class="home-card-link" href="${hearingsUrl}">Ver las audiencias</a>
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
              <p>Cambie de forma manual el perito que el sistema asignó automáticamente.</p>
              <p class="assignment-current">Perito actual: <strong><c:out value="${row.expert.fullName}" /></strong></p>
            </c:otherwise>
          </c:choose>
          <label for="assignmentExpert" class="form-label ${not empty assignmentError.errors.expertId ? 'is-invalid' : ''}">Nuevo perito *</label>
          <select id="assignmentExpert" name="expertId" class="form-select ${not empty assignmentError.errors.expertId ? 'is-invalid' : ''}">
            <option value="">Selecciona un perito activo de la materia <c:out value="${req.subject.label}" /> y especialidad <c:out value="${req.specialty}" /></option>
            <c:forEach var="candidate" items="${candidates}">
              <c:if test="${candidate.expert.id != req.expertId}">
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
                    placeholder="Escriba el motivo de la reasignación&hellip;"><c:out value="${assignmentError.reason}" /></textarea>
          <div class="invalid-feedback"><c:out value="${assignmentError.errors.reason}" /></div>
          <p class="form-text mb-0">El cambio quedará registrado en la bitácora y se notificará a ambos peritos.</p>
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
          <h2 class="modal-title" id="noticeTitle">Notificar al perito</h2>
        </div>
        <div class="modal-body">
          <p class="mb-0">Se enviará un aviso a <c:out value="${row.expert.fullName}" /> con la solicitud <c:out value="${req.folio}" />.</p>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancelar</button>
          <button type="submit" class="btn btn-primary">Notificar</button>
        </div>
      </form>
    </div>
  </div>
</c:if>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
