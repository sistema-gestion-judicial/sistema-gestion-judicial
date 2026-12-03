<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Dictámenes" />
<c:set var="activeNav" value="reports" />
<c:set var="pageStyle" value="my-report.css" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Dictámenes</h1>
    <p class="page-subtitle">Consulte los dictámenes que ya envió. Una vez enviados no se pueden modificar.</p>
  </div>
</header>

<section class="summary-cards" aria-label="Resumen">
  <div class="summary-card"><strong><c:out value="${summary.total}" /></strong><span>Dictámenes enviados</span></div>
  <div class="summary-card"><strong><c:out value="${summary.inYear}" /></strong><span>En <c:out value="${summary.year}" /></span></div>
  <c:forEach var="subjectCount" items="${summary.subjects}">
    <div class="summary-card"><strong><c:out value="${subjectCount.count}" /></strong><span><c:out value="${subjectCount.subject.label}" /></span></div>
  </c:forEach>
</section>

<section class="list-card">
  <div class="list-band">
    <div>
      <h2 class="list-band-title">DICTÁMENES ENVIADOS</h2>
      <p class="list-band-text">Dictámenes que ya entregó al juzgado.</p>
    </div>
    <p class="list-band-count"><c:out value="${page.totalItems}" /> registros</p>
  </div>

  <c:choose>
    <c:when test="${empty page.items}">
      <div class="empty-state">
        <span class="empty-state-icon" aria-hidden="true"></span>
        <p class="empty-state-title">Todavía no ha enviado dictámenes</p>
      </div>
    </c:when>
    <c:otherwise>
      <div class="table-responsive">
        <table class="table table-mor list-table is-cases is-reports">
          <thead>
            <tr>
              <th>FOLIO</th>
              <th>EXPEDIENTE</th>
              <th>MATERIA</th>
              <th>ENVIADO EL</th>
              <th>AUDIENCIA</th>
              <th>ESTADO</th>
              <th>ACCIONES</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="row" items="${page.items}">
              <tr>
                <td class="cell-strong"><c:out value="${row.request.folio}" /></td>
                <td><c:out value="${row.request.caseFileNumber}" /></td>
                <td><c:out value="${row.request.subject.label}" /></td>
                <td><c:out value="${row.report.issuedDateText}" /></td>
                <td>
                  <c:choose>
                    <c:when test="${empty row.request.nextHearingAt}">&mdash;</c:when>
                    <c:otherwise><c:out value="${row.request.nextHearingDateText}" /></c:otherwise>
                  </c:choose>
                </td>
                <td>
                  <span class="badge-mor request-status ${row.report.delivery.status == 'DELIVERED' ? 'is-resolved' : 'is-assigned'}"><c:out value="${row.report.delivery.status.label}" /></span>
                </td>
                <td>
                  <div class="list-actions">
                    <c:url var="caseFileUrl" value="/my-cases/case-file">
                      <c:param name="folio" value="${row.request.folio}" />
                    </c:url>
                    <c:url var="reportUrl" value="/my-cases/report">
                      <c:param name="folio" value="${row.request.folio}" />
                    </c:url>
                    <a class="list-action" href="${caseFileUrl}"><i class="bi bi-eye"></i> Ver expediente</a>
                    <a class="list-action" href="${reportUrl}"><i class="bi bi-eye"></i> Ver dictamen</a>
                  </div>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>

  <div class="list-footer">
    <c:choose>
      <c:when test="${empty page.items}"><span>Mostrando 0 de ${summary.total} dictámenes</span></c:when>
      <c:otherwise><span>Mostrando ${page.firstItem}&ndash;${page.lastItem} de ${page.totalItems} dictámenes</span></c:otherwise>
    </c:choose>
    <c:if test="${page.totalPages > 1}">
      <nav aria-label="Páginas de dictámenes">
        <ul class="pagination mb-0">
          <c:url var="previousUrl" value="/my-cases/reports">
            <c:param name="page" value="${page.number - 1}" />
          </c:url>
          <li class="page-item ${page.first ? 'disabled' : ''}">
            <a class="page-link" href="${page.first ? '#' : previousUrl}" aria-label="Anterior"><i class="bi bi-chevron-left"></i></a>
          </li>
          <c:forEach var="number" begin="1" end="${page.totalPages}">
            <c:choose>
              <c:when test="${number == 1 or number == page.totalPages or (number >= page.number - 1 and number <= page.number + 1)}">
                <c:url var="numberUrl" value="/my-cases/reports">
                  <c:param name="page" value="${number}" />
                </c:url>
                <li class="page-item ${number == page.number ? 'active' : ''}">
                  <a class="page-link" href="${numberUrl}" ${number == page.number ? 'aria-current="page"' : ''}>${number}</a>
                </li>
              </c:when>
              <c:when test="${number == page.number - 2 or number == page.number + 2}">
                <li class="page-item disabled"><span class="page-link page-gap">&hellip;</span></li>
              </c:when>
            </c:choose>
          </c:forEach>
          <c:url var="nextUrl" value="/my-cases/reports">
            <c:param name="page" value="${page.number + 1}" />
          </c:url>
          <li class="page-item ${page.last ? 'disabled' : ''}">
            <a class="page-link" href="${page.last ? '#' : nextUrl}" aria-label="Siguiente"><i class="bi bi-chevron-right"></i></a>
          </li>
        </ul>
      </nav>
    </c:if>
  </div>
</section>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
