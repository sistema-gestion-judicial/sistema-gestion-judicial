<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="req" value="${item.request}" />
<c:set var="pageTitle" value="Realizar dictamen" />
<c:set var="crumbParent" value="Mis peritajes" />
<c:set var="crumbParentUrl" value="/my-cases" />
<c:set var="activeNav" value="assignments" />
<c:set var="pageStyle" value="my-report.css" />
<c:set var="pageScript" value="my-report.js" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>
<c:url var="caseFileUrl" value="/my-cases/case-file">
  <c:param name="folio" value="${req.folio}" />
</c:url>

<header class="page-head is-form">
  <div class="page-head-main">
    <a class="back-link" href="${ctx}/my-cases"><i class="bi bi-arrow-left"></i> Volver a Mis peritajes</a>
    <div class="report-title">
      <h1 class="page-title">Realizar dictamen</h1>
      <span class="badge-mor request-status ${item.stage.badgeClass}"><c:out value="${item.stage.label}" /></span>
    </div>
    <p class="page-subtitle">
      Solicitud <c:out value="${req.folio}" /> &middot; Expediente <c:out value="${req.caseFileNumber}" /> &middot; <c:out value="${req.subject.label}" />
    </p>
    <c:if test="${not empty errors}">
      <p class="page-subtitle">
        <c:choose>
          <c:when test="${missingCount == 1}">Revise los campos marcados en rojo: falta 1 dato obligatorio.</c:when>
          <c:when test="${missingCount > 1}">Revise los campos marcados en rojo: faltan ${missingCount} datos obligatorios.</c:when>
          <c:otherwise>Revise los campos marcados en rojo.</c:otherwise>
        </c:choose>
      </p>
    </c:if>
  </div>
  <div class="page-head-side">
    <a class="btn btn-secondary" href="${caseFileUrl}">Ver expediente completo</a>
  </div>
</header>

<form id="reportForm" class="report-layout" method="post" action="${ctx}/my-cases/report" enctype="multipart/form-data"
      novalidate data-folio="<c:out value='${req.folio}' />">
  <input type="hidden" name="folio" value="<c:out value='${req.folio}' />">
  <input type="hidden" name="action" value="draft" id="reportAction">

  <section class="report-card report-main">
    <h2 class="report-card-title">Dictamen pericial</h2>

    <div class="report-request">
      <h3 class="report-request-title">Lo que solicita el abogado</h3>
      <div class="report-request-row">
        <div class="report-fact is-narrow">
          <p class="report-fact-label">Especialidad requerida</p>
          <p class="report-fact-value"><c:out value="${req.specialty}" /></p>
        </div>
        <div class="report-fact">
          <p class="report-fact-label">Anexos a revisar (enviados por el abogado)</p>
          <p class="report-fact-value">
            <c:choose>
              <c:when test="${empty req.annexes}">Sin anexos.</c:when>
              <c:otherwise>
                <c:forEach var="annex" items="${req.annexes}" varStatus="loop">
                  <c:url var="annexUrl" value="/my-cases/annex">
                    <c:param name="folio" value="${req.folio}" />
                    <c:param name="id" value="${annex.id}" />
                  </c:url>
                  <a href="${annexUrl}" target="_blank" rel="noopener"><c:out value="${annex.fileName}" /></a><c:if test="${not loop.last}"> &middot; </c:if>
                </c:forEach>
              </c:otherwise>
            </c:choose>
          </p>
        </div>
      </div>
      <div class="report-fact">
        <p class="report-fact-label">Objeto del peritaje y puntos a dictaminar</p>
        <p class="report-fact-value"><c:out value="${req.justification}" /></p>
      </div>
    </div>

    <div class="report-field">
      <label for="methodology" class="form-label ${not empty errors.methodology ? 'is-invalid' : ''}">Metodología utilizada</label>
      <textarea id="methodology" name="methodology" rows="3" maxlength="${maxText}"
                class="form-control is-short ${not empty errors.methodology ? 'is-invalid' : ''}"
                placeholder="Describa los métodos y documentos revisados&hellip;"><c:out value="${form.methodology}" /></textarea>
      <div class="invalid-feedback"><c:out value="${errors.methodology}" /></div>
    </div>

    <div class="report-field">
      <label for="answers" class="form-label ${not empty errors.answers ? 'is-invalid' : ''}">Respuesta a los puntos a dictaminar</label>
      <textarea id="answers" name="answers" rows="3" maxlength="${maxText}"
                class="form-control is-short ${not empty errors.answers ? 'is-invalid' : ''}"
                placeholder="Responda cada uno de los puntos que pidió el abogado&hellip;"><c:out value="${form.answers}" /></textarea>
      <div class="invalid-feedback"><c:out value="${errors.answers}" /></div>
    </div>

    <div class="report-field">
      <label for="conclusion" class="form-label ${not empty errors.conclusion ? 'is-invalid' : ''}">Conclusión técnica *</label>
      <textarea id="conclusion" name="conclusion" rows="5" maxlength="${maxText}"
                class="form-control is-tall ${not empty errors.conclusion ? 'is-invalid' : ''}"
                placeholder="Escriba aquí la conclusión técnica del peritaje&hellip;"><c:out value="${form.conclusion}" /></textarea>
      <div class="invalid-feedback"><c:out value="${errors.conclusion}" /></div>
    </div>

    <div class="report-foot">
      <p class="report-lock"><i class="bi bi-lock" aria-hidden="true"></i> Una vez enviado, el dictamen no se puede modificar y se entrega al juzgado.</p>
      <div class="report-actions">
        <button type="submit" class="btn btn-secondary" data-report-action="draft">Guardar borrador</button>
        <button type="submit" class="btn btn-primary" data-report-action="send">Enviar dictamen</button>
      </div>
    </div>
  </section>

  <aside class="report-side">
    <section class="report-card">
      <h2 class="report-card-title">Resumen</h2>
      <div class="report-fact">
        <p class="report-fact-label">Expediente</p>
        <p class="report-fact-value"><c:out value="${req.caseFileNumber}" /> &middot; <c:out value="${req.subject.label}" /></p>
      </div>
      <div class="report-fact">
        <p class="report-fact-label">Participantes</p>
        <p class="report-fact-value">
          <c:choose>
            <c:when test="${empty caseFile}">&mdash;</c:when>
            <c:otherwise><c:out value="${caseFile.partiesText}" /></c:otherwise>
          </c:choose>
        </p>
      </div>
    </section>

    <section class="report-card">
      <h2 class="report-card-title">Anexos del dictamen</h2>
      <c:if test="${not empty report.evidence}">
        <ul class="report-files">
          <c:forEach var="file" items="${report.evidence}">
            <c:url var="fileUrl" value="/my-cases/report/evidence">
              <c:param name="folio" value="${req.folio}" />
              <c:param name="id" value="${file.id}" />
            </c:url>
            <li><i class="bi bi-file-earmark-pdf" aria-hidden="true"></i><a href="${fileUrl}" target="_blank" rel="noopener"><c:out value="${file.fileName}" /></a></li>
          </c:forEach>
        </ul>
      </c:if>
      <label class="upload-zone report-upload ${not empty errors.evidence ? 'is-invalid' : ''}" for="evidence">
        <i class="bi bi-upload" aria-hidden="true"></i>
        <strong>Arrastre o seleccione archivos</strong>
        <span>PDF &middot; máximo 10 MB por archivo</span>
        <input id="evidence" name="evidence" type="file" accept=".pdf,application/pdf" multiple class="visually-hidden">
      </label>
      <ul id="selectedEvidence" class="upload-list"></ul>
      <div class="invalid-feedback ${not empty errors.evidence ? 'd-block' : ''}"><c:out value="${errors.evidence}" /></div>
    </section>

    <section class="report-card">
      <h2 class="report-card-title">Seguimiento</h2>
      <ol class="report-timeline">
        <li class="is-done">
          <strong>Peritaje asignado</strong>
          <span><c:out value="${item.assignedDateText}" /></span>
        </li>
        <li class="is-current">
          <strong>Dictamen en elaboración</strong>
        </li>
        <li>
          <span class="report-timeline-title">Dictamen recibido en audiencia</span>
          <span>Pendiente</span>
        </li>
      </ol>
    </section>
  </aside>
</form>

<div class="modal fade modal-mor" id="sendReportModal" tabindex="-1" aria-labelledby="sendReportTitle" aria-hidden="true">
  <div class="modal-dialog modal-dialog-centered">
    <div class="modal-content">
      <div class="modal-header">
        <h2 class="modal-title" id="sendReportTitle">Enviar dictamen</h2>
      </div>
      <div class="modal-body">
        <p class="mb-0">¿Desea enviar el dictamen de <c:out value="${req.folio}" />? Una vez enviado ya no podrá editarlo y se entregará al juzgado.</p>
      </div>
      <div class="modal-footer">
        <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancelar</button>
        <button type="button" class="btn btn-primary" id="sendReportAccept">Enviar dictamen</button>
      </div>
    </div>
  </div>
</div>

<c:if test="${reportDraftSaved}">
  <div class="modal fade modal-mor" id="draftSavedModal" tabindex="-1" aria-labelledby="draftSavedTitle" aria-hidden="true" data-open-on-load>
    <div class="modal-dialog modal-dialog-centered">
      <div class="modal-content">
        <div class="modal-header">
          <h2 class="modal-title" id="draftSavedTitle">Borrador guardado</h2>
        </div>
        <div class="modal-body">
          <p class="mb-0">Su dictamen se guardó como borrador. Puede seguir editándolo y enviarlo cuando esté listo.</p>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-primary" data-bs-dismiss="modal">Aceptar</button>
        </div>
      </div>
    </div>
  </div>
</c:if>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
