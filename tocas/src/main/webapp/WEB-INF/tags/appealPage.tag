<%@ tag language="java" pageEncoding="UTF-8" body-content="scriptless" description="Layout of the appeal detail screens (title, badge, tabs)" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<%@ attribute name="appeal" required="true" type="mx.edu.utez.judicial.tocas.model.Appeal" %>
<%@ attribute name="tab" required="true" %>
<%@ attribute name="actions" fragment="true" required="false" %>
<%@ attribute name="scripts" fragment="true" required="false" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- Modo consulta (?modo=consulta): se entra desde una ponencia finalizada; solo lectura, sin redactar ni concluir --%>
<c:set var="consulta" value="${param.modo == 'consulta'}" scope="request"/>
<%-- Toca terminada (concluida o abierta en modo consulta): todo se muestra cumplido, nada pendiente.
     Finalizar una ponencia NO termina la toca: después se finaliza la resolución, se sube la firmada y se concluye. --%>
<c:set var="terminada" value="${consulta or appeal.concluded}" scope="request"/>
<c:set var="mq" value="${consulta ? '&modo=consulta' : ''}"/>
<c:set var="tabLabel" value="${tab == 'expediente' ? 'Expediente completo' : tab == 'ponencias' ? 'Ponencias' : tab == 'resolucion' ? 'Resolución' : tab == 'bitacora' ? 'Bitácora' : 'Resumen'}"/>
<t:page title="Toca ${appeal.number}" subtitle="${appeal.parties} · ${appeal.originCourt}" active="tocas" crumb="Mis tocas › ${appeal.number} › ${tabLabel}">
  <jsp:attribute name="titleExtra">
    <%-- Etapa: Nueva → Próxima (ponencia agendada) → Finalizada (ponencia celebrada) → Concluida --%>
    <span class="tag ${appeal.stage == 'CONCLUDED' ? 'tag-green' : appeal.stage == 'UPCOMING' ? 'tag-tan' : 'tag-blue'} tag-dot align-middle">${f:appealStage(appeal.stage)}</span>
  </jsp:attribute>
  <jsp:attribute name="actions"><c:if test="${not empty actions and !consulta}"><jsp:invoke fragment="actions"/></c:if></jsp:attribute>
  <jsp:attribute name="tabs">
    <div class="tabs-row">
      <nav class="tabs-bar" aria-label="Secciones de la toca">
        <a class="${tab == 'resumen' ? 'active' : ''}" href="${ctx}/tocas/detail?id=${appeal.id}&tab=resumen${mq}">Resumen</a>
        <a class="${tab == 'expediente' ? 'active' : ''}" href="${ctx}/tocas/detail?id=${appeal.id}&tab=expediente${mq}">Expediente completo</a>
        <a class="${tab == 'ponencias' ? 'active' : ''}" href="${ctx}/tocas/detail?id=${appeal.id}&tab=ponencias${mq}">Ponencias</a>
        <a class="${tab == 'resolucion' ? 'active' : ''}" href="${ctx}/tocas/detail?id=${appeal.id}&tab=resolucion${mq}">Resolución</a>
        <a class="${tab == 'bitacora' ? 'active' : ''}" href="${ctx}/tocas/detail?id=${appeal.id}&tab=bitacora${mq}">Bitácora</a>
      </nav>
      <a class="back-link" href="${ctx}/tocas"><t:icon name="arrow-left" size="16"/> Volver a Mis tocas</a>
    </div>
  </jsp:attribute>
  <jsp:attribute name="scripts"><c:if test="${not empty scripts}"><jsp:invoke fragment="scripts"/></c:if></jsp:attribute>
  <jsp:body><c:if test="${consulta}"><div class="consult-note" role="status">Consulta de una ponencia finalizada: la toca se muestra solo para lectura. <a class="link-g" href="${ctx}/tocas/detail?id=${appeal.id}">Salir de la consulta</a></div></c:if><jsp:doBody/></jsp:body>
</t:page>
