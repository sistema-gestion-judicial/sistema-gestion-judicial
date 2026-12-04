<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<section class="tab-panel" id="panel-peritaje" role="tabpanel" aria-labelledby="tab-peritaje" hidden>
  <div class="summary-layout">
    <div class="primary-column">
      <section class="panel agenda">
        <div class="agenda-heading" style="display:flex; justify-content:space-between; align-items:center;">
          <h2 class="panel-title" style="border:none; padding:0; background:transparent;">Peritaje de la audiencia</h2>
          <button class="btn-save" style="padding: 8px 16px;" onclick="document.getElementById('peritajeModal').showModal()">Solicitar peritaje</button>
        </div>
        <div class="table-scroll">
          <table style="width: 100%; text-align:left;">
            <thead>
            <tr>
              <th>Fecha</th>
              <th>Folio y especialidad</th>
              <th>Materia</th>
              <th>Estado</th>
              <th style="text-align:right;">Acciones</th>
            </tr>
            </thead>
            <tbody id="peritajeRows">
            <tr><td colspan="5" style="color:var(--muted);">Cargando peritajes…</td></tr>
            </tbody>
          </table>
        </div>
        <div id="peritajeCount" style="padding: 20px; font-size:12px; color:var(--muted);"></div>
      </section>
    </div>

    <aside class="panel">
      <h2 class="panel-title">Detalle de audiencia</h2>
      <div style="padding: 24px;">
        <div style="display:flex; gap:16px; align-items:center; margin-bottom: 24px;">
          <div style="background:#e9ece6; padding:12px; border-radius:8px; text-align:center; min-width:60px;">
            <span style="display:block; font-size:24px; font-weight:700; font-family:Georgia, serif; line-height:1;" id="peritajeHearingDay">—</span>
            <span style="display:block; font-size:11px; font-weight:700; text-transform:uppercase; margin-top:4px;" id="peritajeHearingMonth"></span>
          </div>
          <div>
            <strong style="display:block; font-size:14px; margin-bottom:4px;" id="peritajeHearingCase"></strong>
            <span style="font-size:13px; color:var(--muted);" id="peritajeHearingDate">Sin audiencia programada</span>
          </div>
        </div>
        <div style="display:flex; flex-direction:column; gap:16px; margin-bottom: 30px;">
          <div><span style="display:block; font-size:12px; color:var(--muted); margin-bottom:2px;">Hora</span><strong style="font-size:14px;" id="peritajeHearingTime">—</strong></div>
          <div><span style="display:block; font-size:12px; color:var(--muted); margin-bottom:2px;">Materia</span><strong style="font-size:14px;" id="peritajeHearingMatter">—</strong></div>
          <div><span style="display:block; font-size:12px; color:var(--muted); margin-bottom:2px;">Mesa</span><strong style="font-size:14px;" id="peritajeHearingDesk">—</strong></div>
        </div>
        <button type="button" class="page-button" style="width:100%; font-weight:600; padding:10px 0;">Ver agenda</button>
      </div>
    </aside>
  </div>
</section>

<dialog id="peritajeModal" class="custom-modal" aria-labelledby="peritajeModalTitle">
  <div class="modal-header">
    <h2 id="peritajeModalTitle">Solicitar Peritaje</h2>
    <p>Completa la información requerida para realizar la solicitud</p>
  </div>
  <form method="dialog" id="peritajeForm" novalidate>
    <div class="modal-body">
      <div style="display:flex; gap:16px;">
        <div class="form-group" style="flex:1;">
          <label style="display:block; font-size:13px; font-weight:700; margin-bottom:6px;">Número de expediente</label>
          <input type="text" class="search-field" style="width:100%;" id="peritajeExpediente" name="expediente" readonly>
        </div>
        <div class="form-group" style="flex:1;">
          <label style="display:block; font-size:13px; font-weight:700; margin-bottom:6px;">Especialidad requerida</label>
          <select class="search-field" style="width:100%;" id="peritajeSpecialty" name="specialty" required>
            <option value="">Seleccione una especialidad</option>
          </select>
          <span class="peritaje-error" data-error-for="specialty" style="display:block; font-size:12px; color:#b3261e; margin-top:4px;"></span>
        </div>
      </div>
      <div class="form-group">
        <label style="display:block; font-size:13px; font-weight:700; margin-bottom:6px;">Razón o justificación del peritaje</label>
        <textarea rows="4" id="peritajeJustification" name="justification" maxlength="2000" required style="width:100%; border:1px solid var(--line); border-radius:6px; padding:12px; font-family:inherit; font-size:13px;" placeholder="Indica los hechos, documentos o elementos que deberán ser examinados..."></textarea>
        <span style="display:block; font-size:12px; color:var(--muted); margin-top:4px;">Describe con precisión el objeto del análisis pericial</span>
        <span class="peritaje-error" data-error-for="justification" style="display:block; font-size:12px; color:#b3261e; margin-top:4px;"></span>
        <span class="peritaje-error" data-error-for="caseNumber" style="display:block; font-size:12px; color:#b3261e; margin-top:4px;"></span>
      </div>
      <div style="background:#eef4fb; padding:16px; border-radius:6px; font-size:13px; color:#1e3a5f;">
        El perito asignado puede ver toda la documentación creada para la audiencia.
      </div>
    </div>
    <div class="modal-footer">
      <button type="button" class="btn-cancel" onclick="document.getElementById('peritajeModal').close()">Cancelar</button>
      <button type="submit" class="btn-save" id="peritajeSubmit">Solicitar</button>
    </div>
  </form>
</dialog>

<dialog id="peritajeDetail" class="custom-modal" aria-labelledby="peritajeDetailTitle">
  <div class="modal-header">
    <h2 id="peritajeDetailTitle">Peritaje</h2>
    <p id="peritajeDetailSubtitle"></p>
  </div>
  <div class="modal-body" id="peritajeDetailBody" style="font-size:13px; line-height:1.5;"></div>
  <div class="modal-footer">
    <button type="button" class="btn-cancel" onclick="document.getElementById('peritajeDetail').close()">Cerrar</button>
  </div>
</dialog>
