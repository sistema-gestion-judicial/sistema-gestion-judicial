<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<section class="tab-panel" id="panel-expediente" role="tabpanel" aria-labelledby="tab-expediente" hidden>
  <div class="summary-layout" style="grid-template-columns: minmax(300px, 1fr) minmax(0, 2fr);">
    <aside class="panel">
      <div class="panel-title documents-heading">
        <span>Actuaciones</span>
        <label class="page-button" style="cursor:pointer; display:inline-flex; align-items:center; height:32px; padding:0 12px; font-size:12px; font-weight:600;">
          Subir PDF
          <input type="file" id="actuacionFileInput" accept=".pdf" hidden>
        </label>
      </div>
      <div id="expedienteDocCount" style="padding: 16px 20px; font-size:13px; color:var(--muted); border-bottom:1px solid var(--line);">
        Cargando actuaciones…
      </div>
      <p id="actuacionUploadMsg" role="status" style="margin:0; padding: 0 20px; font-size:12px;"></p>
      <div id="expedienteDocList" style="padding: 8px 0;"></div>
    </aside>

    <div class="primary-column">
      <section class="panel">
        <h2 class="panel-title" id="viewerDocTitle">Visor de documento</h2>
        <div style="padding: 14px 24px; border-bottom: 1px solid var(--line); font-size:13px; color:var(--muted); display:flex; justify-content:space-between; align-items:center; gap:12px; flex-wrap:wrap;">
          <span id="viewerDocMeta">Selecciona un documento de la lista para visualizarlo.</span>
          <a id="viewerDownloadLink" href="#" class="page-button" style="display:none; text-decoration:none; height:34px; padding:0 14px; align-items:center; font-weight:600;">Descargar PDF</a>
        </div>
        <div id="viewerContainer" style="background: #e9ece6; padding: 24px; min-height: 600px; display:flex; justify-content:center; align-items:center;">
          <p id="viewerEmptyState" style="color: var(--muted); font-size: 14px; margin: 0;">No hay ningún PDF seleccionado.</p>
          <iframe id="pdfViewerFrame" title="Visor PDF del expediente" style="display:none; width:100%; height:620px; border:none; border-radius:6px; background:#fff;"></iframe>
        </div>
      </section>
    </div>
  </div>
</section>
