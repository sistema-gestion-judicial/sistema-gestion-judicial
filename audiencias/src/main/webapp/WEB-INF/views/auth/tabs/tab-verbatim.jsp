<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<section class="tab-panel" id="panel-verbatim" role="tabpanel" aria-labelledby="tab-verbatim" hidden>
  <style>
    #verbatimToolbar .verbatim-tool-btn.is-active {
      background: #2d3b2d;
      color: #ffffff;
      border-color: #2d3b2d;
    }
  </style>
  <div class="summary-layout">
    <div class="primary-column">
      <section class="panel">
        <div class="panel-title documents-heading">
          <span>Editor Verbatim</span>
          <span id="verbatimVersion" style="font-size:13px; color:var(--muted); font-weight:normal;">Sin borrador guardado</span>
        </div>
        <div id="verbatimToolbar" style="padding: 12px 20px; display: flex; flex-wrap: wrap; gap: 8px; border-bottom: 1px solid var(--line); background:#fcfcfc;">
          <button type="button" class="page-button verbatim-tool-btn" data-cmd="bold" aria-pressed="false" style="height:32px; min-width:32px; font-weight:bold;">B</button>
          <button type="button" class="page-button verbatim-tool-btn" data-cmd="italic" aria-pressed="false" style="height:32px; min-width:32px; font-style:italic;">I</button>
          <button type="button" class="page-button verbatim-tool-btn" data-cmd="underline" aria-pressed="false" style="height:32px; min-width:32px; text-decoration:underline;">U</button>
          <button type="button" class="page-button verbatim-tool-btn" data-cmd="insertUnorderedList" aria-pressed="false" style="height:32px; padding:0 12px;">Lista</button>
          <button type="button" class="page-button verbatim-tool-btn" data-cmd="justifyLeft" aria-pressed="false" style="height:32px; padding:0 12px;">Izquierda</button>
          <button type="button" class="page-button verbatim-tool-btn" data-cmd="justifyCenter" aria-pressed="false" style="height:32px; padding:0 12px;">Centrar</button>
          <div style="flex-grow:1;"></div>
          <button type="button" class="page-button" data-cmd="undo" style="height:32px; padding:0 12px;">Deshacer</button>
          <button type="button" class="page-button" data-cmd="redo" style="height:32px; padding:0 12px;">Rehacer</button>
        </div>
        <div style="background: #e9ece6; padding: 30px; min-height: 400px; display: flex; justify-content: center;">
          <div style="background: #fff; width: 100%; max-width: 720px; padding: 40px; box-shadow: 0 4px 15px rgba(0,0,0,0.05); border-radius: 4px;">
            <h2 style="text-align:center; font-family:Georgia, serif; margin-bottom: 5px;">Verbatim de Audiencia</h2>
            <p id="verbatimCaseMeta" style="text-align:center; font-size:12px; color:var(--muted); margin-top:0; margin-bottom:24px;">Cargando datos del expediente…</p>
            <div id="verbatimEditor" contenteditable="true" aria-label="Contenido del verbatim"
                 style="min-height: 300px; outline: none; font-size: 14px; line-height: 1.65; color: var(--ink); border: 1px dashed #d6dbd2; border-radius: 6px; padding: 18px;"></div>
          </div>
        </div>
        <div style="padding: 16px 20px; display:flex; justify-content:space-between; align-items:center; gap: 12px; flex-wrap: wrap; border-top:1px solid var(--line);">
          <div>
            <span id="verbatimUpdatedAt" style="font-size:12px; color:var(--muted); display:block;">Sin cambios guardados todavía.</span>
            <span id="verbatimMessage" role="status" style="font-size:13px; display:block; margin-top:4px;"></span>
          </div>
          <div style="display:flex; gap:12px;">
            <button type="button" class="page-button" id="verbatimSaveBtn" style="font-weight:600; padding:0 20px;">Guardar borrador</button>
            <button type="button" class="btn-save" id="verbatimDownloadBtn">Descargar</button>
          </div>
        </div>
      </section>
    </div>

    <aside class="panel">
      <div class="panel-title">Estado del documento</div>
      <div style="padding: 20px;">
        <p style="font-size: 13px; color: var(--muted); margin-top: 0;">Redacta la transcripción o acuerdo de la sesión y guarda los borradores conforme avanza la audiencia.</p>
        <div style="background:#f9fafb; border:1px solid var(--line); border-radius:6px; padding:12px; margin-bottom:16px;">
          <div style="display:flex; justify-content:space-between; font-size:12px; margin-bottom:8px;">
            <span style="color:var(--muted);">Versión actual:</span>
            <strong id="verbatimVersionBadge">—</strong>
          </div>
          <div style="display:flex; justify-content:space-between; font-size:12px;">
            <span style="color:var(--muted);">Último editor:</span>
            <strong id="verbatimEditorName">—</strong>
          </div>
        </div>
      </div>
    </aside>
  </div>
</section>
