<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="f" uri="http://utez.edu.mx/tocas/format" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Agenda de ponencias" subtitle="Consulte sus próximas sesiones y fechas asignadas" active="agenda" crumb="Agenda">
  <c:set var="img" value="${ctx}/assets/img/figma"/>
  <%-- Figma: Agenda de ponencias (763:1899) --%>
  <div class="agenda-grid">
    <div>
      <section class="cal-panel"><div class="cal-top"><h2>${f:monthYear(monthStart)}</h2>
          <div class="cal-nav"><a class="cal-arrow cal-prev" href="?month=${prevMonth}" aria-label="Mes anterior"><img src="${img}/cal-anterior.svg" width="24" height="24" alt=""></a>
            <a class="cal-today-btn" href="?month=${todayMonth}">Hoy</a>
            <a class="cal-arrow cal-next" href="?month=${nextMonth}" aria-label="Mes siguiente"><img src="${img}/cal-siguiente.svg" width="24" height="24" alt=""></a></div></div>
        <div class="cal-body">
          <div class="cal-grid cal-head"><span>Lun</span><span>Mar</span><span>Mié</span><span>Jue</span><span>Vie</span><span>Sáb</span><span>Dom</span></div>
          <div class="cal-grid">
            <c:forEach var="d" items="${days}">
              <c:choose>
                <c:when test="${d.inMonth and d.state == 'CONCLUDED'}">
                  <span class="cal-day done locked${d.today ? ' today' : ''}" aria-label="${d.date.dayOfMonth}: ${d.count == 1 ? 'ponencia concluida' : 'ponencias concluidas'}" title="Ponencia concluida"><span>${d.date.dayOfMonth}</span></span>
                </c:when>
                <c:when test="${d.inMonth}">
                  <a class="cal-day ${d.state == 'UPCOMING' ? 'up' : ''}${d.selected ? ' sel' : ''}${d.today ? ' today' : ''}" href="?month=${f:isoMonth(monthStart)}&date=${d.date}"><span>${d.date.dayOfMonth}</span></a>
                </c:when>
                <c:otherwise><span class="cal-day muted"><span>${d.date.dayOfMonth}</span></span></c:otherwise>
              </c:choose>
            </c:forEach>
          </div>
          <c:if test="${not empty nextMonthCount}">
            <div class="cal-note"><span>${nextMonthCount} ponencias más en ${nextMonthLabel} (${nextMonthDays})</span><a class="link-g" href="?month=${nextMonth}">Ver ${nextMonthLabel}</a></div>
          </c:if>
          <div class="legend cal-legend"><span><i class="lg up"></i>Próxima</span><span><i class="lg done"></i>Concluida</span><span><i class="lg today"></i>Hoy</span><span><i class="lg sel"></i>Seleccionado</span></div>
        </div>
      </section>
    </div>
    <div>
      <c:choose>
      <c:when test="${not empty selectedDate}">
        <section class="up-panel is-day"><div class="up-head"><h2>${f:longDay(selectedDate)}</h2></div>
          <div class="up-body">
            <p class="up-count">${dayHearings.size()}${dayHearings.size() == 1 ? ' ponencia' : ' ponencias'}</p>
            <c:forEach var="h" items="${dayHearings}">
              <c:choose>
                <c:when test="${h.done or h.appeal.concluded}">
                  <%-- ponencia concluida o toca concluida: se muestra, pero ya no se abre --%>
                  <div class="hearing-card is-locked">
                    <span class="hc-date"><strong>${f:dayNum(h.date)}</strong><small>${f:monthAbbr(h.date)}</small></span>
                    <span class="hc-body"><strong>${h.appeal.number}</strong><span>${h.appeal.originCourt}</span><span class="hc-parties">${h.appeal.parties}</span></span>
                    <span class="tag hc-tag tag-green">Concluida</span>
                  </div>
                </c:when>
                <c:otherwise>
                  <t:hearingCard hearing="${h}" href="${ctx}/tocas/detail?id=${h.appealId}&tab=ponencias&hearing=${h.id}"/>
                  <a class="btn btn-outline-g" href="${ctx}/tocas/detail?id=${h.appealId}">Abrir toca</a>
                </c:otherwise>
              </c:choose>
            </c:forEach>
            <c:if test="${empty dayHearings}"><p class="up-empty">No hay ponencias este día.</p></c:if>
            <a class="up-all" href="?month=${f:isoMonth(monthStart)}"><img class="flip-x" src="${img}/icon-flecha-derecha.svg" width="14" height="14" alt=""> Volver a próximas ponencias</a>
          </div></section>
      </c:when>
      <c:otherwise>
        <section class="up-panel"><div class="up-head"><h2>Próximas ponencias</h2></div>
          <div class="up-body">
            <p class="up-count">${upcomingCount} en los próximos 15 días</p>
            <c:forEach var="h" items="${upcoming}"><t:hearingCard hearing="${h}" href="${ctx}/tocas/detail?id=${h.appealId}&tab=ponencias&hearing=${h.id}"/></c:forEach>
            <c:if test="${empty upcoming}"><p class="up-empty">No tiene ponencias próximas.</p></c:if>
            <a class="up-all" href="${ctx}/tocas">Ver todas mis tocas <img src="${img}/icon-flecha-derecha.svg" width="14" height="14" alt=""></a>
          </div></section>
      </c:otherwise></c:choose>
    </div>
  </div>
</t:page>
