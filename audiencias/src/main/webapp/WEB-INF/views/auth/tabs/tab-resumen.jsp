<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<section class="tab-panel" id="panel-resumen" role="tabpanel" aria-labelledby="tab-resumen">
  <div class="summary-layout">
    <div class="primary-column">
      <section class="panel" aria-labelledby="general-title">
        <h2 class="panel-title" id="general-title">Datos generales</h2>
        <div class="general-content">
          <dl class="data-grid">
            <div class="data-item"><dt>Expediente</dt><dd id="detailExpediente"><c:out value="${param.expediente}"/></dd></div>
            <div class="data-item"><dt>Materia</dt><dd id="detailMateria">—</dd></div>
            <div class="data-item"><dt>Fecha de recepción</dt><dd id="detailRecepcion">—</dd></div>
            <div class="data-item"><dt>Juzgado de origen</dt><dd id="detailJuzgado">—</dd></div>
            <div class="data-item"><dt>Mesa</dt><dd id="detailMesa">—</dd></div>
            <div class="data-item"><dt>Fecha de audiencia</dt><dd id="detailFecha">—</dd></div>
            <div class="data-item"><dt>Sala</dt><dd id="detailSala">—</dd></div>
            <div class="data-item"><dt>Actor / Promovente</dt><dd id="detailActor">—</dd></div>
            <div class="data-item"><dt>Demandado</dt><dd id="detailDemandado">—</dd></div>
          </dl>
        </div>
      </section>

      <section class="panel" aria-labelledby="documents-title">
        <div class="panel-title documents-heading">
          <span id="documents-title">Documentos del expediente</span>
          <button class="all-files-link" id="viewAllFiles" type="button">
            Ver expediente completo
            <svg viewBox="0 0 16 16" fill="none" aria-hidden="true"><path d="M2 8h12m-4-4 4 4-4 4" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>
          </button>
        </div>
        <div class="document-list" id="documentList">
          <p style="padding: 18px 24px; margin: 0; font-size: 13px; color: var(--muted);">Cargando documentos del expediente…</p>
        </div>
        <div class="documents-note" id="documentsNote">Los documentos cargados en Acta, Resolución o Expediente completo aparecen aquí.</div>
      </section>
    </div>

    <aside class="panel timeline-panel" aria-labelledby="timeline-title">
      <h2 class="panel-title" id="timeline-title">Seguimiento</h2>
      <ol class="timeline" id="caseTimeline">
        <li class="timeline-item">
          <span class="timeline-marker" aria-hidden="true"></span>
          <div class="timeline-title">Cargando seguimiento…</div>
          <div class="timeline-date">—</div>
        </li>
      </ol>
    </aside>
  </div>
</section>
