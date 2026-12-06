<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:appealPage appeal="${appeal}" tab="expediente">
  <jsp:attribute name="scripts"><script src="${ctx}/assets/js/viewer.js"></script></jsp:attribute>
  <jsp:body>
  <c:choose><c:when test="${empty docs}">
  <section class="panel"><div class="panel-head"><h2>Actuaciones</h2></div>
    <div class="empty-state"><t:icon name="doc" size="48"/><h3>El expediente aún no tiene documentos</h3>
      <p>Las actuaciones de primera instancia y de la apelación aparecen aquí cuando Oficialía de Partes las envía con la toca.</p></div>
  </section>
  </c:when><c:otherwise>
  <div class="row g-3">
    <div class="col-lg-4">
      <section class="panel"><div class="panel-head"><h2>Actuaciones</h2></div>
        <div class="p-3">
          <p class="small">Mostrando las ${docs.size()} actuaciones · ${totalPages} páginas</p>
          <c:forEach var="group" items="FIRST,APPEAL"><c:set var="groupCount" value="0"/><c:forEach var="d" items="${docs}"><c:if test="${d.instance == group}"><c:set var="groupCount" value="${groupCount + 1}"/></c:if></c:forEach><c:if test="${groupCount > 0}">
            <p class="group-label"><strong><c:choose><c:when test="${group == 'FIRST'}">Primera instancia · <c:out value="${appeal.originCourt}"/></c:when><c:otherwise>Apelación · Segunda instancia</c:otherwise></c:choose></strong></p>
            <c:forEach var="d" items="${docs}"><c:if test="${d.instance == group}">
              <a class="act-item ${d.id == selectedDoc.id ? 'selected' : ''}" href="${ctx}/tocas/detail?id=${appeal.id}&tab=expediente&doc=${d.id}">
                <t:icon name="doc" size="18"/><span><strong>${d.name}</strong><small>PDF · ${d.pages} páginas · ${f:dateNum(d.date)}</small></span></a>
            </c:if></c:forEach>
          </c:if></c:forEach>
        </div>
      </section>
    </div>
    <div class="col-lg-8">
      <c:choose><c:when test="${not empty selectedDoc.url}">
      <%-- PDF real enviado por Oficialía de Partes --%>
      <section class="panel"><div class="panel-head"><h2><c:out value="${selectedDoc.name}"/></h2>
          <a class="head-link" href="<c:out value='${selectedDoc.url}'/>" target="_blank" rel="noopener noreferrer">Abrir en otra pestaña</a></div>
        <div class="p-3">
          <p class="small">PDF · ${selectedDoc.pages > 0 ? selectedDoc.pages.toString().concat(' páginas · ') : ''}${f:dateNum(selectedDoc.date)} · <c:out value="${selectedDoc.court}"/></p>
          <iframe class="pdf-frame" src="<c:out value='${selectedDoc.url}'/>" title="<c:out value='${selectedDoc.name}'/>" referrerpolicy="no-referrer"></iframe>
          <p class="small text-muted mt-2 mb-0">Si el documento no se muestra, ábralo en otra pestaña.</p>
        </div>
      </section>
      </c:when><c:otherwise>
      <section class="panel" id="viewer" data-pages="${selectedDoc.pages}" data-title="${selectedDoc.name}" data-file="${appeal.originFile}">
        <div class="panel-head"><h2>${selectedDoc.name}</h2></div>
        <div class="p-3">
          <p class="small">PDF · ${selectedDoc.pages} páginas · ${f:dateNum(selectedDoc.date)} · <c:out value="${selectedDoc.court}"/></p>
          <div class="viewer-bar">
            <div class="d-flex align-items-center gap-2">
              <button type="button" class="sq-btn" id="prevPage" aria-label="Página anterior"><t:icon name="chevron-left" size="16"/></button>
              <span class="small fw-bold" id="pageLabel">Página 1 de ${selectedDoc.pages}</span>
              <button type="button" class="sq-btn" id="nextPage" aria-label="Página siguiente"><t:icon name="chevron-right" size="16"/></button>
            </div>
            <div class="d-flex align-items-center gap-2">
              <button type="button" class="sq-btn" id="zoomOut" aria-label="Alejar"><t:icon name="minus" size="16"/></button>
              <span class="small fw-bold" id="zoomLabel">100 %</span>
              <button type="button" class="sq-btn" id="zoomIn" aria-label="Acercar"><t:icon name="plus" size="16"/></button>
            </div>
          </div>
          <div class="viewer-stage"><div class="viewer-sheet" id="sheet"></div></div>
        </div>
      </section>
      </c:otherwise></c:choose>
    </div>
  </div>
  </c:otherwise></c:choose>
  </jsp:body>
</t:appealPage>
