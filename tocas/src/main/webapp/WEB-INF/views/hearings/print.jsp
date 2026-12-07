<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="typeName" value="${f:hearingType(hearing.type)}"/>
<%-- Registro de la ponencia en hoja oficial: se imprime, se firma y se sella (como la resolución) --%>
<t:page title="Imprimir registro · Toca ${appeal.number}" active="tocas" crumb="Mis tocas › ${appeal.number} › Ponencia › Imprimir"
        subtitle="${appeal.parties} · ${typeName} · ${f:dateNum(hearing.date)}">
  <jsp:attribute name="actions">
    <a class="btn btn-outline-g" href="${ctx}/tocas/hearing?id=${hearing.id}">Volver a la ponencia</a>
    <button class="btn btn-dark-g" type="button" id="printBtn">Imprimir</button>
  </jsp:attribute>
  <jsp:attribute name="scripts"><script src="${ctx}/assets/js/preview.js"></script></jsp:attribute>
  <jsp:body>
  <div class="row g-3" id="previewRoot" data-autoprint="${autoPrint}">
    <div class="col-lg-8">
      <section class="panel"><div class="panel-head"><h2>Vista previa del registro</h2></div>
        <div class="editor-stage"><div class="paper sheet" id="sheet">
          <p class="paper-head">PODER JUDICIAL DEL ESTADO<br><span><c:out value="${hearing.roomName}"/> · Segunda instancia</span></p>
          <h3 class="paper-title">ACTA DE PONENCIA</h3>
          <p class="paper-sub">Toca ${appeal.number} · <c:out value="${appeal.parties}"/><br>
            ${typeName} · ${f:dateNum(hearing.date)} · ${f:time12(hearing.time)} · <c:out value="${location}"/></p>
          <h4>COMPARECIENTES</h4>
          <div class="paper-text"><c:out value="${appeal.plaintiff}"/>, parte apelante.<br><c:out value="${appeal.defendant}"/>, parte apelada.</div>
          <h4>DESARROLLO</h4>
          <c:forEach var="e" items="${entries}">
            <div class="paper-text act-entry"><strong>${f:time24(e.timestamp)} · ${e.typeLabel}.</strong> ${e.html}</div>
          </c:forEach>
          <h4>ESTADO</h4>
          <div class="paper-text">${hearing.done ? 'Ponencia concluida' : 'Ponencia en curso: el registro aún puede recibir anotaciones'}${hearing.done and not empty hearing.finishedAt ? ' el '.concat(f:dateTime12(hearing.finishedAt)) : ''}.</div>
          <div class="signature"><span></span><small><c:out value="${sessionScope.user.fullName}"/> · ${sessionScope.user.roleTitle}</small></div>
        </div></div>
        <div class="table-foot"><span>${hearing.done ? 'Así se imprimirá el acta oficial de la ponencia.' : 'La ponencia sigue abierta: imprima de nuevo al concluirla para tener el acta completa.'}</span></div>
      </section>
    </div>
    <div class="col-lg-4">
      <section class="panel"><div class="panel-head"><h2>Impresión</h2></div>
        <div class="p-3">
          <label class="mini-label" for="paperSize">Tamaño de hoja</label>
          <select class="field mb-2" id="paperSize"><option value="letter">Carta</option><option value="legal">Oficio</option></select>
          <label class="mini-label" for="orientation">Orientación</label>
          <select class="field mb-2" id="orientation"><option value="portrait">Vertical</option><option value="landscape">Horizontal</option></select>
          <label class="mini-label" for="copies">Copias</label>
          <input class="field mb-3" id="copies" type="number" min="1" max="10" value="1">
          <div class="info-box">Imprima el acta, fírmela y séllela. Después súbala escaneada en PDF desde la ponencia, en el apartado <strong>Acta firmada</strong>.</div>
        </div></section>
    </div>
  </div>
  <div id="printArea"></div>
  </jsp:body>
</t:page>
