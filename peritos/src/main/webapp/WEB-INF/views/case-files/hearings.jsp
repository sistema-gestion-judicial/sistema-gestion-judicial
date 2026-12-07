<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Audiencias del expediente" />
<c:set var="crumbParent" value="Expedientes" />
<c:set var="crumbParentUrl" value="/case-files" />
<c:set var="activeNav" value="case-files" />
<c:set var="pageStyle" value="request-detail.css" />
<c:set var="backTo" value="case-file" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>
<%@ include file="/WEB-INF/views/case-files/case-file-head.jspf" %>

<div class="detail-layout">
  <div>
    <section class="home-card detail-card">
      <div class="detail-card-head">
        <h2 class="home-card-title">Audiencias</h2>
        <span class="ms-auto detail-count">
          <c:choose>
            <c:when test="${hearings != null}">${hearings.size()}${hearings.size() == 1 ? ' audiencia' : ' audiencias'}</c:when>
            <c:otherwise>${empty req.nextHearingAt ? '0 audiencias' : '1 audiencia'}</c:otherwise>
          </c:choose>
        </span>
      </div>
      <c:choose>
        <c:when test="${hearings != null and empty hearings}">
          <p class="detail-text doc-empty">Audiencias todavía no tiene audiencias de este expediente.</p>
        </c:when>
        <c:when test="${hearings != null}">
          <ul class="doc-list">
            <c:forEach var="hearing" items="${hearings}">
              <li>
                <i class="bi bi-calendar3" aria-hidden="true"></i>
                <div>
                  <strong><c:out value="${hearing.scheduledText}" /></strong>
                  <span><c:out value="${hearing.statusLabel}" /><c:if test="${not empty hearing.courtroom}"> &middot; <c:out value="${hearing.courtroom}" /></c:if><c:if test="${not empty hearing.deskName}"> &middot; <c:out value="${hearing.deskName}" /></c:if></span>
                </div>
              </li>
            </c:forEach>
          </ul>
        </c:when>
        <c:when test="${empty req.nextHearingAt}">
          <p class="detail-text doc-empty">Las audiencias del expediente se mostrarán cuando Audiencias las comparta.</p>
        </c:when>
        <c:otherwise>
          <ul class="doc-list">
            <li>
              <i class="bi bi-calendar3" aria-hidden="true"></i>
              <div>
                <strong>Recepción del dictamen pericial</strong>
                <span><c:out value="${req.nextHearingText}" /> &middot; Programada</span>
              </div>
            </li>
          </ul>
        </c:otherwise>
      </c:choose>
      <p class="doc-source"><i class="bi bi-info-circle" aria-hidden="true"></i> Datos del módulo de Expedientes &middot; audiencias y documentos del módulo de Gestión del proceso judicial.</p>
    </section>

    <section class="home-card detail-card">
      <div class="detail-card-head">
        <h2 class="home-card-title">Actas de audiencia</h2>
        <span class="ms-auto detail-count">0 actas</span>
      </div>
      <p class="detail-text doc-empty">Las actas se mostrarán cuando Audiencias las comparta.</p>
    </section>
  </div>

  <div>
    <%@ include file="/WEB-INF/views/case-files/side-cards.jspf" %>
  </div>
</div>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
