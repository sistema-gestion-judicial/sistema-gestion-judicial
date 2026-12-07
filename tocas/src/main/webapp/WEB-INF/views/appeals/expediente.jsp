<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:appealPage appeal="${appeal}" tab="expediente">
  <jsp:attribute name="scripts"><script src="${ctx}/assets/js/viewer.js"></script></jsp:attribute>
  <jsp:body>
  <%-- Historial de primera instancia: lo que registraron Oficialía (expediente) y Audiencias (audiencias) --%>
  <section class="panel mb-3 history-panel"><div class="panel-head"><h2>Historial de primera instancia</h2></div>
    <c:choose>
    <c:when test="${history.ok}">
      <div class="data-grid cols-3">
        <div><span>Expediente</span><strong><c:out value="${history.caseFileNumber}"/></strong></div>
        <div><span>Juzgado</span><strong><c:out value="${empty history.courtName ? 'Sin dato' : history.courtName}"/></strong></div>
        <div><span>Materia</span><strong><c:out value="${empty history.subjectMatter ? 'Sin dato' : history.subjectMatter}"/></strong></div>
        <div><span>Actor</span><strong><c:out value="${empty history.plaintiff ? 'Sin dato' : history.plaintiff}"/></strong></div>
        <div><span>Demandado</span><strong><c:out value="${empty history.defendant ? 'Sin dato' : history.defendant}"/></strong></div>
        <div><span>Representante legal</span><strong><c:out value="${empty history.legalRepresentative ? 'Sin dato' : history.legalRepresentative}"/></strong></div>
        <div><span>Recibido en Oficialía</span><strong>${empty history.receivedDate ? 'Sin dato' : f:dateNum(history.receivedDate)}</strong></div>
        <div><span>Admitido</span><strong>${empty history.admittedAt ? 'Sin dato' : f:dateTime12(history.admittedAt)}</strong></div>
        <div><span>Mesa de audiencias</span><strong><c:out value="${empty history.hearingDesk ? 'Sin asignar' : history.hearingDesk}"/></strong></div>
        <div><span>Anexos entregados</span><strong>${empty history.annexCount ? 'Sin dato' : history.annexCount}</strong></div>
        <div><span>Resolución de primera instancia</span><strong>${empty history.firstInstanceResolvedAt ? 'Sin dato' : f:dateTime12(history.firstInstanceResolvedAt)}</strong></div>
        <div><span>Pase a segunda instancia</span><strong>${empty history.secondInstanceAt ? 'Sin dato' : f:dateTime12(history.secondInstanceAt)}</strong></div>
      </div>
    </c:when>
    <c:otherwise>
      <div class="p-3"><div class="info-box m-0"><c:choose>
        <c:when test="${history.status == 'NOT_LINKED'}">Esta toca no tiene un número de expediente de Oficialía (DE-AAAA-JJ-NNNNN), por eso no se puede consultar su historial en los otros sistemas.</c:when>
        <c:when test="${history.status == 'NOT_CONFIGURED'}">La conexión con Oficialía de Partes no está configurada (OFICIALIA_API_URL y OFICIALIA_API_KEY). Los documentos enviados con la toca sí están abajo.</c:when>
        <c:when test="${history.status == 'NOT_FOUND'}">Oficialía de Partes no encontró el expediente <c:out value="${history.caseFileNumber}"/>.</c:when>
        <c:otherwise>Oficialía de Partes no respondió. Los documentos enviados con la toca sí están abajo; vuelva a entrar en unos minutos para ver el historial.</c:otherwise>
      </c:choose></div></div>
    </c:otherwise>
    </c:choose>
    <c:if test="${history.status != 'NOT_LINKED'}">
    <div class="history-hearings">
      <h3>Audiencias de primera instancia</h3>
      <c:choose>
        <c:when test="${history.hearingsOk and not empty history.hearings}">
          <table class="grid-table history-table">
            <thead><tr><th>Fecha</th><th>Estado</th><th>Mesa</th><th>Sala</th></tr></thead>
            <tbody>
            <c:forEach var="h" items="${history.hearings}">
              <tr><td>${empty h.scheduledAt ? 'Sin fecha' : f:dateTime12(h.scheduledAt)}</td>
                <td><span class="tag ${h.status == 'COMPLETED' ? 'tag-green' : h.status == 'IN_PROGRESS' ? 'tag-sage' : 'tag-tan'}">${h.statusLabel}</span></td>
                <td><c:out value="${empty h.deskName ? '—' : h.deskName}"/></td><td><c:out value="${empty h.courtroom ? '—' : h.courtroom}"/></td></tr>
            </c:forEach>
            </tbody>
          </table>
        </c:when>
        <c:when test="${history.hearingsOk}"><p class="muted-text m-0">Audiencias no tiene audiencias registradas para este expediente.</p></c:when>
        <c:when test="${history.hearingsStatus == 'NOT_CONFIGURED'}"><p class="muted-text m-0">La conexión con Audiencias no está configurada (AUDIENCIAS_API_URL y AUDIENCIAS_API_KEY).</p></c:when>
        <c:otherwise><p class="muted-text m-0">Audiencias no respondió; vuelva a entrar en unos minutos.</p></c:otherwise>
      </c:choose>
      <p class="small text-muted mt-2 mb-0">Lo escrito en cada audiencia, los anexos y los dictámenes periciales llegan como documentos con la toca y se consultan abajo, en Documentos del expediente.</p>
    </div>
    </c:if>
  </section>
  <c:choose><c:when test="${empty docs}">
  <div class="row g-3">
    <div class="col-lg-6"><section class="panel"><div class="panel-head"><h2>Documentos del expediente</h2></div>
      <div class="empty-state"><t:icon name="doc" size="48"/><h3>El expediente aún no tiene documentos</h3>
        <p>Aparecen aquí cuando Oficialía de Partes los envía con la toca.</p></div></section></div>
    <div class="col-lg-6"><section class="panel"><div class="panel-head"><h2>Actuaciones</h2></div>
      <div class="empty-state"><t:icon name="doc" size="48"/><h3>Aún no hay actuaciones</h3>
        <p>Se agregan conforme se celebran las ponencias (1.ª, 2.ª, 3.ª…), con el acta firmada de cada una.</p></div></section></div>
  </div>
  </c:when><c:otherwise>
  <div class="row g-3">
    <div class="col-lg-4">
      <%-- Lo que llegó con la toca (primera instancia y escritos de la apelación) --%>
      <section class="panel"><div class="panel-head"><h2>Documentos del expediente</h2></div>
        <div class="p-3">
          <c:set var="sentCount" value="0"/><c:forEach var="d" items="${docs}"><c:if test="${!d.signedAct}"><c:set var="sentCount" value="${sentCount + 1}"/></c:if></c:forEach>
          <c:choose><c:when test="${sentCount == 0}"><p class="small text-muted m-0">Oficialía de Partes no envió documentos con la toca.</p></c:when><c:otherwise>
          <p class="small">${sentCount}&nbsp;${sentCount == 1 ? 'documento' : 'documentos'} · ${totalPages}&nbsp;páginas en total</p>
          <c:forEach var="group" items="FIRST,APPEAL"><c:set var="groupCount" value="0"/><c:forEach var="d" items="${docs}"><c:if test="${d.instance == group and !d.signedAct}"><c:set var="groupCount" value="${groupCount + 1}"/></c:if></c:forEach><c:if test="${groupCount > 0}">
            <p class="group-label"><strong><c:choose><c:when test="${group == 'FIRST'}">Primera instancia · <c:out value="${appeal.originCourt}"/></c:when><c:otherwise>Escritos de la apelación</c:otherwise></c:choose></strong></p>
            <c:forEach var="d" items="${docs}"><c:if test="${d.instance == group and !d.signedAct}">
              <a class="act-item ${d.id == selectedDoc.id ? 'selected' : ''}" href="${ctx}/tocas/detail?id=${appeal.id}&tab=expediente&doc=${d.id}${param.modo == 'consulta' ? '&modo=consulta' : ''}">
                <t:icon name="doc" size="18"/><span><strong><c:out value="${d.name}"/></strong><small>PDF · ${d.pages} páginas · ${f:dateNum(d.date)}</small></span></a>
            </c:if></c:forEach>
          </c:if></c:forEach>
          </c:otherwise></c:choose>
        </div>
      </section>
      <%-- Actuaciones de la segunda instancia: se alimentan con cada ponencia (sus actas firmadas) --%>
      <section class="panel mt-3"><div class="panel-head"><h2>Actuaciones</h2></div>
        <div class="p-3">
          <c:set var="actCount" value="0"/>
          <c:forEach var="d" items="${docs}"><c:if test="${d.signedAct}"><c:set var="actCount" value="${actCount + 1}"/>
            <a class="act-item ${d.id == selectedDoc.id ? 'selected' : ''}" href="${ctx}/tocas/detail?id=${appeal.id}&tab=expediente&doc=${d.id}${param.modo == 'consulta' ? '&modo=consulta' : ''}">
              <t:icon name="doc" size="18"/><span><strong><c:out value="${d.name}"/></strong><small>PDF · ${d.pages} ${d.pages == 1 ? 'página' : 'páginas'} · ${f:dateNum(d.date)}</small></span></a>
          </c:if></c:forEach>
          <c:if test="${actCount == 0}"><p class="small text-muted m-0">Aún no hay actuaciones. Se agregan conforme se celebran las ponencias (1.ª, 2.ª, 3.ª…), con el acta firmada de cada una.</p></c:if>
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
