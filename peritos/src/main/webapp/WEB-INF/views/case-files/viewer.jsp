<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Visor de documento" />
<c:set var="crumbParent" value="Expedientes" />
<c:set var="crumbParentUrl" value="/case-files" />
<c:set var="activeNav" value="case-files" />
<c:set var="pageStyle" value="request-detail.css" />
<c:set var="backTo" value="case-file" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>
<%@ include file="/WEB-INF/views/case-files/case-file-head.jspf" %>
<c:url var="fileUrl" value="/requests/annex">
  <c:param name="folio" value="${selected.folio}" />
  <c:param name="id" value="${selected.annex.id}" />
</c:url>

<div class="viewer-layout">
  <div>
    <section class="home-card detail-card">
      <div class="detail-card-head">
        <h2 class="home-card-title">Documentos</h2>
        <span class="ms-auto detail-count">${documents.size()}${documents.size() == 1 ? ' documento' : ' documentos'}</span>
      </div>
      <ul class="doc-list is-picker">
        <c:forEach var="document" items="${documents}">
          <c:url var="viewerUrl" value="/case-files/viewer">
            <c:param name="number" value="${req.caseFileNumber}" />
            <c:param name="document" value="${document.annex.id}" />
          </c:url>
          <li class="${document.annex.id == selected.annex.id ? 'active' : ''}">
            <i class="bi bi-paperclip" aria-hidden="true"></i>
            <a href="${viewerUrl}" ${document.annex.id == selected.annex.id ? 'aria-current="true"' : ''}>
              <strong><c:out value="${document.title}" /></strong>
              <span>PDF &middot; <c:out value="${document.pagesText}" /></span>
            </a>
          </li>
        </c:forEach>
      </ul>
    </section>

    <section class="home-card detail-card">
      <h2 class="home-card-title">Detalles</h2>
      <dl class="detail-grid is-two">
        <div><dt>Tipo</dt><dd>PDF</dd></div>
        <div><dt>Páginas</dt><dd><c:out value="${selected.pages gt 0 ? selected.pages : '—'}" /></dd></div>
        <div><dt>Fecha</dt><dd><c:out value="${selected.dateText}" /></dd></div>
        <div><dt>Origen</dt><dd>Solicitud <c:out value="${selected.folio}" /></dd></div>
      </dl>
    </section>
  </div>

  <section class="home-card detail-card">
    <div class="detail-card-head">
      <h2 class="home-card-title"><c:out value="${selected.title}" /></h2>
      <a class="ms-auto home-card-link" href="${fileUrl}" target="_blank" rel="noopener">Abrir en otra pestaña</a>
    </div>
    <p class="detail-text mb-3">PDF &middot; <c:out value="${selected.pagesText}" /> &middot; <c:out value="${selected.origin}" /></p>
    <iframe class="viewer-frame" src="${fileUrl}" title="<c:out value='${selected.title}' />"></iframe>
  </section>
</div>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
