<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="typeName" value="${f:hearingType(hearing.type)}"/>
<t:page title="${typeName} · Toca ${appeal.number}" active="tocas" crumb="Mis tocas › ${appeal.number} › Ponencia"
        subtitle="${appeal.parties} · ${hearing.roomName} · ${f:dateNum(hearing.date)} · ${f:time12(hearing.time)}">
  <jsp:attribute name="titleExtra">
    <span class="tag ${hearing.done ? 'tag-green tag-dot' : hearing.inProgress ? 'tag-sage' : hearing.overdue ? 'tag-late' : 'tag-tan'} align-middle">${hearing.done ? 'Ponencia concluida' : hearing.inProgress ? 'Ponencia en curso' : hearing.overdue ? 'Ponencia atrasada' : 'Ponencia próxima'}</span>
  </jsp:attribute>
  <jsp:attribute name="actions">
    <c:if test="${not empty entries}"><a class="btn btn-outline-g" href="${ctx}/tocas/hearing/print?id=${hearing.id}">Imprimir registro</a></c:if>
    <c:if test="${hearing.upcoming and empty entries and not appeal.concluded}"><button class="btn btn-outline-g" type="button" data-bs-toggle="modal" data-bs-target="#rescheduleModal">Reprogramar</button></c:if>
    <c:if test="${!hearing.done and !hearing.beforeItsDay}">
      <button class="btn btn-dark-g" type="submit" form="finishForm"
              data-confirm="¿Desea concluir la ${typeName} de la toca ${appeal.number}?"
              data-confirm-title="CONCLUIR PONENCIA"
              data-confirm-rows="Anotaciones|${entries.size()};Duración|${durationText}"
              data-confirm-warning="El registro ya no podrá modificarse."
              data-confirm-ok="Concluir ponencia">Concluir ponencia</button>
    </c:if>
  </jsp:attribute>
  <jsp:attribute name="scripts"><script src="${ctx}/assets/js/ponencia.js"></script><script src="${ctx}/assets/js/richtext.js?v=${requestScope.assetV}"></script><script src="${ctx}/assets/js/upload.js"></script></jsp:attribute>
  <jsp:body>
  <form id="finishForm" method="post" action="${ctx}/tocas/hearing/finish"><input type="hidden" name="id" value="${hearing.id}"></form>
  <c:if test="${hearing.overdue}"><div class="alert-g alert-warn mb-3">La fecha de esta ponencia ya pasó y sigue pendiente. ${empty entries ? 'Regístrela y conclúyala, o reprográmela si no se celebró.' : 'Conclúyala para cerrar su registro.'}</div></c:if>
  <a class="back-link d-inline-flex align-items-center gap-2 mb-3" href="${ctx}/tocas/detail?id=${appeal.id}&tab=ponencias&hearing=${hearing.id}"><t:icon name="arrow-left" size="16"/> Volver a Ponencias de la toca</a>
  <div class="hearing-layout">
    <section class="panel">
      <div class="panel-head d-flex justify-content-between align-items-center"><h2>Registro de lo ocurrido</h2>
        <c:if test="${not empty entries}"><small>Guardado a las ${f:time24(entries.get(entries.size() - 1).timestamp)}</small></c:if></div>
      <div class="log-list" id="logList">
        <c:forEach var="e" items="${entries}">
          <div class="log-item">
            <div class="log-head"><strong class="log-time">${f:timeSec(e.timestamp)}</strong>
              <span class="tag tag-sage">${e.typeLabel}</span>
              <c:if test="${e.edited}"><span class="log-edited">editada</span></c:if></div>
            <div class="log-text">${e.html}</div>
          </div>
        </c:forEach>
        <c:if test="${empty entries}"><p class="text-muted p-4 m-0">${hearing.beforeItsDay ? 'Aún no hay anotaciones.' : 'Aún no hay anotaciones. Agregue la primera para iniciar el registro.'}</p></c:if>
      </div>
      <c:choose>
      <c:when test="${!hearing.done and hearing.beforeItsDay}">
        <div class="info-box m-3">La ponencia está programada para el ${f:dateNum(hearing.date)} a las ${f:time12(hearing.time)}
          El registro de lo ocurrido se habilita ese día. Si necesita celebrarla antes, use «Reprogramar».</div>
      </c:when>
      <c:when test="${!hearing.done}">
        <form class="log-form" id="entryForm" method="post" action="${ctx}/tocas/hearing/entry" data-rich="text">
          <input type="hidden" name="id" value="${hearing.id}">
          <div class="log-form-row">
            <div class="log-type"><label class="mini-label" for="entryType">Tipo de anotación</label>
              <select class="field" id="entryType" name="type">
                <c:forEach var="t" items="${entryTypes}"><option value="${t.key}">${t.value}</option></c:forEach>
              </select></div>
          </div>
          <span class="mini-label mt-3" id="entryTextLabel">Escriba lo que sucede en la ponencia</span>
          <div class="rt-box">
            <t:richToolbar extraClass="rt-toolbar"/>
            <div class="rt-edit" id="entryText" contenteditable="true" role="textbox" aria-multiline="true" aria-labelledby="entryTextLabel"
                 data-placeholder="Escriba lo que sucede en la ponencia…"></div>
          </div>
          <input type="hidden" name="text">
          <p class="field-error rt-error" role="alert"></p>
          <div class="d-flex align-items-center gap-3 mt-3 flex-wrap">
            <button class="btn btn-dark-g" type="submit">Agregar al registro</button>
            <small>Atajo: Ctrl + Enter. Las anotaciones no se pueden eliminar.</small>
          </div>
        </form>
      </c:when>
      <c:otherwise><div class="p-3"><div class="info-box">La ponencia está concluida. El registro ya no puede modificarse.</div></div></c:otherwise>
      </c:choose>
    </section>
    <div class="d-grid gap-3 align-content-start">
      <%-- Acta firmada: el registro se imprime, se firma, se sella y se sube escaneado; queda en el expediente --%>
      <section class="panel act-panel"><div class="panel-head"><h2>Acta firmada</h2></div>
        <c:choose>
        <c:when test="${not empty signedAct}">
          <div class="doc-row"><t:icon name="doc" size="20"/>
            <div><strong><c:out value="${signedAct.name}"/></strong><small>PDF · ${signedAct.pages}&nbsp;${signedAct.pages == 1 ? 'página' : 'páginas'} · cargada el ${f:dateNum(signedAct.date)}</small></div>
            <a class="btn btn-outline-g btn-sm" target="_blank" href="${ctx}/tocas/hearing/act?id=${hearing.id}">Abrir</a></div>
          <div class="px-3 pb-3"><a class="link-g small fw-bold" href="${ctx}/tocas/detail?id=${appeal.id}&tab=expediente&doc=${signedAct.id}">Ver en el expediente completo</a></div>
        </c:when>
        <c:otherwise>
          <div class="p-3">
            <ol class="act-steps">
              <li class="${hearing.done ? 'is-done' : ''}">Concluya la ponencia</li>
              <li>Imprima el acta con «Imprimir registro»</li>
              <li>Fírmela, séllela y súbala escaneada en PDF</li>
            </ol>
            <c:choose>
              <c:when test="${hearing.done and not appeal.concluded}"><button class="btn btn-dark-g w-100" type="button" data-bs-toggle="modal" data-bs-target="#uploadModal">Subir acta firmada</button></c:when>
              <c:otherwise><button class="btn btn-dark-g w-100 is-disabled" type="button" disabled>Subir acta firmada</button>
                <c:if test="${!hearing.done}"><p class="small text-muted mt-2 mb-0">Se habilita al concluir la ponencia.</p></c:if></c:otherwise>
            </c:choose>
          </div>
        </c:otherwise>
        </c:choose>
      </section>
      <section class="panel"><div class="panel-head"><h2>Datos de la ponencia</h2></div>
        <div class="p-3">
          <div class="kv-row"><span>Toca</span><strong>${appeal.number}</strong></div>
          <div class="kv-row"><span>Tipo</span><strong>${typeName}</strong></div>
          <div class="kv-row"><span>Sala</span><strong><c:out value="${hearing.roomName}"/></strong></div>
          <div class="kv-row"><span>Ubicación</span><strong>${location}</strong></div>
          <div class="kv-row"><span>Hora programada</span><strong>${f:time12(hearing.time)}</strong></div>
          <div class="kv-row"><span>Inicio real</span><strong><c:choose><c:when test="${not empty hearing.startedAt}">${f:time12(hearing.startedAt.toLocalTime())}</c:when><c:otherwise>Sin iniciar</c:otherwise></c:choose></strong></div>
          <c:if test="${hearing.done}"><div class="kv-row"><span>Conclusión</span><strong>${f:time12(hearing.finishedAt.toLocalTime())}</strong></div></c:if>
        </div></section>
      <section class="panel"><div class="panel-head"><h2>Asistentes</h2></div>
        <div class="p-3">
          <c:forEach var="a" items="${attendees}"><div class="kv-row"><strong><c:out value="${a[0]}"/></strong><span><c:out value="${a[1]}"/></span></div></c:forEach>
        </div></section>
      <section class="panel"><div class="panel-head"><h2>Consulta rápida</h2></div>
        <div class="p-3 d-grid gap-2">
          <a class="btn btn-outline-g" href="${ctx}/tocas/detail?id=${appeal.id}&tab=expediente">Ver expediente completo</a>
          <a class="btn btn-outline-g" href="${ctx}/tocas/detail?id=${appeal.id}&tab=ponencias">Ponencias anteriores</a>
        </div></section>
    </div>
  </div>
  <c:if test="${hearing.upcoming and empty entries and not appeal.concluded}">
  <div class="modal fade" id="rescheduleModal" tabindex="-1" aria-hidden="true"><div class="modal-dialog modal-dialog-centered">
    <form class="modal-content app-modal" method="post" action="${ctx}/tocas/hearing/reschedule">
      <input type="hidden" name="id" value="${hearing.id}">
      <div class="modal-head"><h2>Reprogramar ponencia</h2><button type="button" class="modal-x" data-bs-dismiss="modal" aria-label="Cerrar"><t:icon name="close" size="16"/></button></div>
      <div class="modal-body-g">
        <p class="small">${typeName} de la toca ${appeal.number}, agendada para el ${f:dateNum(hearing.date)} a las ${f:time12(hearing.time)}</p>
        <div class="row g-3">
          <div class="col-6"><label class="mini-label" for="rDate">Nueva fecha</label>
            <input class="field" type="date" id="rDate" name="date" value="${hearing.date}" min="${minDate}" required></div>
          <div class="col-6"><label class="mini-label" for="rTime">Nueva hora</label>
            <input class="field" type="time" id="rTime" name="time" value="${hearing.time}" required></div>
        </div>
        <div class="info-box mt-3">El cambio queda registrado en el historial de la toca.</div>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-outline-g" data-bs-dismiss="modal">Cancelar</button>
        <button type="submit" class="btn btn-dark-g">Reprogramar</button></div>
    </form></div></div>
  </c:if>
  <c:if test="${hearing.done and not appeal.concluded and empty signedAct}">
  <div class="modal fade" id="uploadModal" tabindex="-1" aria-hidden="true"><div class="modal-dialog modal-dialog-centered">
    <form class="modal-content app-modal" method="post" enctype="multipart/form-data" action="${ctx}/tocas/hearing/upload" id="uploadForm">
      <input type="hidden" name="id" value="${hearing.id}">
      <div class="modal-head"><h2>Subir acta firmada</h2><button type="button" class="modal-x" data-bs-dismiss="modal" aria-label="Cerrar"><t:icon name="close" size="16"/></button></div>
      <div class="modal-body-g">
        <p class="small">Seleccione el PDF del acta de la ${typeName} impresa, firmada y sellada.</p>
        <div class="dropzone" id="dropzone"><t:icon name="upload" size="28"/>
          <div><strong class="small">Arrastre el archivo aquí o use el botón</strong><br><small>Solo PDF · máximo 20 MB</small><br>
            <button type="button" class="btn btn-outline-g btn-sm mt-2" id="pickFile">Seleccionar archivo</button></div>
          <input type="file" name="file" id="fileInput" accept="application/pdf,.pdf" hidden></div>
        <div class="file-chip" id="fileChip" hidden><div><strong id="fileName"></strong><br><small id="fileMeta"></small></div><button type="button" class="link-g small fw-bold border-0 bg-transparent" id="removeFile">Quitar</button></div>
        <div class="alert-g alert-error mt-2" id="fileError" hidden></div>
        <div class="info-box mt-3">El acta firmada se agrega al expediente completo de la toca, en Actuaciones.</div>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-outline-g" data-bs-dismiss="modal">Cancelar</button>
        <button type="submit" class="btn btn-dark-g" id="uploadBtn" disabled>Subir archivo</button></div>
    </form></div></div>
  </c:if>
  </jsp:body>
</t:page>
