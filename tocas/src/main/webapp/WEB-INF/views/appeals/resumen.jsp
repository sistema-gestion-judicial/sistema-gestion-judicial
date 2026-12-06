<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="img" value="${ctx}/assets/img/figma"/>
<%-- Ponencia a mostrar: la pendiente o, si ya no hay, la última celebrada --%>
<c:set var="shownHearing" value="${not empty nextHearing ? nextHearing : (empty hearings ? null : hearings[hearings.size() - 1])}"/>
<t:appealPage appeal="${appeal}" tab="resumen">
  <jsp:attribute name="actions"><t:writeResolutionButton appeal="${appeal}" resolution="${resolution}"/></jsp:attribute>
  <jsp:attribute name="scripts"></jsp:attribute>
  <jsp:body>
  <%-- Figma 05 · Detalle de toca | Datos generales (763:2278): columnas de 748 y 372 px --%>
  <div class="detail-grid">
    <div class="detail-col">
      <section class="panel panel-strong"><div class="panel-head"><h2>Datos generales</h2></div>
        <div class="data-grid">
          <div><span>Número de toca</span><strong>${appeal.number}</strong></div>
          <div><span>Partes</span><strong><c:out value="${appeal.parties}"/></strong></div>
          <div><span>Fecha de recepción</span><strong>${f:dateNum(appeal.receivedDate)}</strong></div>
          <div><span>Juzgado de origen</span><strong><c:out value="${appeal.originCourt}"/></strong></div>
          <div><span>Tipo de recurso</span><strong>${appeal.appealType}</strong></div>
          <div><span>Fecha de ponencia</span><strong><c:choose><c:when test="${not empty shownHearing}">${f:dateNum(shownHearing.date)}</c:when><c:otherwise>Sin agendar</c:otherwise></c:choose></strong></div>
          <div><span>Expediente de origen</span><strong>${appeal.originFile}</strong></div>
          <div><span>Sala</span><strong>${appeal.roomName}</strong></div>
        </div>
      </section>
      <section class="panel panel-strong panel-grow"><div class="panel-head"><h2>Documentos del expediente</h2>
          <a class="head-link" href="${ctx}/tocas/detail?id=${appeal.id}&tab=expediente${param.modo == 'consulta' ? '&modo=consulta' : ''}">Ver expediente completo <img src="${img}/icon-flecha-link.svg" width="22" height="22" alt=""></a></div>
        <c:if test="${empty recentDocs}"><p class="side-text p-4">El expediente aún no tiene documentos. Aparecen aquí cuando Oficialía de Partes los envía con la toca.</p></c:if>
        <c:if test="${not empty recentDocs}"><div class="doc-list">
        <c:forEach var="d" items="${recentDocs}">
          <div class="doc-row"><img class="doc-ico" src="${img}/icon-documento.svg" width="28" height="28" alt=""><div><strong>${d.name}</strong><small>PDF · ${d.pages} páginas · ${f:dateNum(d.date)}</small></div>
            <a class="btn btn-outline-g doc-open" href="${ctx}/tocas/detail?id=${appeal.id}&tab=expediente&doc=${d.id}${param.modo == 'consulta' ? '&modo=consulta' : ''}" aria-label="Abrir ${d.name}">Abrir</a></div>
        </c:forEach>
        </div>
        <p class="panel-note">Mostrando ${recentDocs.size()} de ${totalDocs} actuaciones. El expediente completo incluye todas, desde la primera instancia.</p></c:if>
      </section>
    </div>
    <div class="detail-col">
      <section class="panel"><div class="panel-head"><h2>Seguimiento</h2></div>
        <ol class="timeline steps">
          <c:forEach var="s" items="${timeline}" varStatus="vs">
            <c:set var="st" value="${terminada ? 'DONE' : s.state}"/>
            <c:set var="nextDone" value="${terminada or (!vs.last and timeline[vs.index + 1].state == 'DONE')}"/>
            <li class="tl-${st}${st == 'DONE' and nextDone ? ' line-done' : ''}"><span class="tl-mark" aria-hidden="true"></span>
              <div><strong>${s.label}</strong><small>${terminada and s.state != 'DONE' ? 'Cumplido' : s.dateText}</small><c:if test="${not empty s.badge and !terminada}"><span class="tag tag-tan">${s.badge}</span></c:if></div></li>
          </c:forEach>
        </ol>
      </section>
      <section class="panel panel-grow"><div class="panel-head"><h2>Ponencias</h2></div>
        <div class="side-body">
          <c:choose><c:when test="${not empty shownHearing}">
            <div class="next-hearing"><span class="date-tile"><strong>${f:dayNum(shownHearing.date)}</strong><small>${f:monthAbbr(shownHearing.date)}</small></span>
              <div><strong>${f:hearingType(shownHearing.type)}</strong><span>${f:dateNum(shownHearing.date)} · ${terminada ? 'Finalizada' : shownHearing.statusLabel}</span><c:choose><c:when test="${empty nextHearing and !terminada and !schedulingLocked}"><small>La ponencia ya se celebró. Ahora puede finalizar la resolución.</small></c:when><c:when test="${shownHearing.autoAssigned and not empty nextHearing}"><small>Fecha asignada automáticamente.</small></c:when></c:choose></div></div>
          </c:when><c:otherwise><p class="side-text">${empty hearings ? 'La toca aún no tiene ponencia agendada.' : terminada or schedulingLocked ? 'No hay ponencias pendientes.' : 'La ponencia ya se celebró. Ahora puede finalizar la resolución o, si hace falta, agendar otra ponencia.'}</p></c:otherwise></c:choose>
          <div class="side-actions">
            <c:if test="${not empty shownHearing}"><a class="btn ${not empty nextHearing and !terminada ? 'btn-dark-g' : 'btn-outline-g'} w-100" href="${ctx}/tocas/hearing?id=${shownHearing.id}">${not empty nextHearing and !terminada ? 'Abrir registro de la ponencia' : 'Ver registro de la ponencia'}</a></c:if>
            <c:if test="${canSchedule and param.modo != 'consulta'}"><button class="btn btn-outline-g w-100" type="button" data-bs-toggle="modal" data-bs-target="#scheduleModal">${empty hearings ? 'Agendar ponencia' : 'Agendar otra ponencia'}</button></c:if>
          </div>
        </div>
      </section>
    </div>
  </div>
  <c:if test="${canSchedule}"><t:scheduleModal appeal="${appeal}" proposal="${proposal}" returnTab="resumen" minDate="${minDate}"/></c:if>
  </jsp:body>
</t:appealPage>
