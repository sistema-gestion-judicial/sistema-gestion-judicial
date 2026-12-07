<%@ tag language="java" pageEncoding="UTF-8" body-content="empty" description="Hearing card (Figma: Ponencia | Tarjeta, 763:804)" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<%@ attribute name="hearing" required="true" type="mx.edu.utez.judicial.tocas.model.Hearing" %>
<%@ attribute name="href" required="true" %>
<a class="hearing-card" href="${href}">
  <span class="hc-date"><strong>${f:dayNum(hearing.date)}</strong><small>${f:monthAbbr(hearing.date)}</small></span>
  <span class="hc-body">
    <strong>${hearing.appeal.number}</strong>
    <span>${hearing.appeal.originCourt}</span>
    <span class="hc-parties">${hearing.appeal.parties}</span>
  </span>
  <span class="tag hc-tag ${hearing.done ? 'tag-green' : hearing.inProgress ? 'tag-sage' : 'tag-tan'}">${hearing.statusLabel}</span>
  <img class="hc-chevron" src="${pageContext.request.contextPath}/assets/img/figma/icon-chevron-derecha.svg" width="24" height="24" alt="">
</a>
