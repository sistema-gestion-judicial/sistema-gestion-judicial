<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Expediente completo" />
<c:set var="crumbParent" value="Expedientes" />
<c:set var="crumbParentUrl" value="/case-files" />
<c:set var="activeNav" value="case-files" />
<c:set var="pageStyle" value="request-detail.css" />
<c:set var="pageScript" value="case-file.js" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>
<%@ include file="/WEB-INF/views/case-files/case-file-head.jspf" %>

<div class="detail-layout">
  <section class="home-card detail-card">
    <div class="detail-card-head">
      <h2 class="home-card-title">Documentos</h2>
      <span class="ms-auto detail-count">${documents.size()}${documents.size() == 1 ? ' documento' : ' documentos'}</span>
    </div>
    <div class="doc-filters" role="tablist">
      <button type="button" class="doc-filter active" data-doc-tab="annexes">Anexos de evidencia <strong>${documents.size()}</strong></button>
      <button type="button" class="doc-filter" data-doc-tab="hearings">De audiencias <strong>0</strong></button>
      <button type="button" class="doc-filter" data-doc-tab="signed">Firmados <strong>0</strong></button>
      <button type="button" class="doc-filter" data-doc-tab="log">Bitácora <strong>0</strong></button>
    </div>
    <div data-doc-panel="annexes">
      <c:choose>
        <c:when test="${empty documents}">
          <p class="detail-text doc-empty">El abogado no envió anexos con la solicitud.</p>
        </c:when>
        <c:otherwise>
          <ul class="doc-list">
            <c:forEach var="document" items="${documents}">
              <c:url var="viewerUrl" value="/case-files/viewer">
                <c:param name="number" value="${req.caseFileNumber}" />
                <c:param name="document" value="${document.annex.id}" />
              </c:url>
              <li>
                <i class="bi bi-paperclip" aria-hidden="true"></i>
                <div>
                  <strong><c:out value="${document.title}" /></strong>
                  <span>PDF &middot; <c:out value="${document.pagesText}" /> &middot; <c:out value="${document.origin}" /></span>
                </div>
                <a class="btn btn-secondary btn-sm" href="${viewerUrl}">Abrir</a>
              </li>
            </c:forEach>
          </ul>
        </c:otherwise>
      </c:choose>
    </div>
    <div data-doc-panel="hearings" hidden><p class="detail-text doc-empty">Los documentos de las audiencias se mostrarán cuando Audiencias los comparta.</p></div>
    <div data-doc-panel="signed" hidden><p class="detail-text doc-empty">Todavía no hay documentos firmados.</p></div>
    <div data-doc-panel="log" hidden><p class="detail-text doc-empty">Consulte los movimientos en la pestaña Bitácora.</p></div>
    <p class="doc-source"><i class="bi bi-info-circle" aria-hidden="true"></i> Datos del módulo de Expedientes &middot; audiencias y documentos del módulo de Gestión del proceso judicial.</p>
  </section>

  <div>
    <%@ include file="/WEB-INF/views/case-files/side-cards.jspf" %>
  </div>
</div>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
