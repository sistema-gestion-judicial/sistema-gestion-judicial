<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<section class="tab-panel" id="panel-acta" role="tabpanel" aria-labelledby="tab-acta" hidden>
  <div class="summary-layout">
    <div class="primary-column">
      <section class="panel" style="margin-bottom: 24px;">
        <div class="panel-title" style="flex-direction:column; align-items:flex-start; justify-content:center; padding: 14px 20px;">
          <span style="display:block;">Acta firmada</span>
          <span style="font-size:13px; color:var(--muted); font-family:Inter, sans-serif; font-weight:normal; margin-top:4px;">Adjunta la digitalización íntegra del documento firmado</span>
        </div>
        <div style="padding: 24px;">
          <div id="actaCurrentInfo" style="margin-bottom: 14px; font-size: 13px; color: var(--muted);"></div>
          <div class="dropzone" id="actaDropzone" style="margin-bottom: 12px;">
            <input type="file" id="actaFileInput" class="file-input" accept=".pdf">
            <div class="dropzone-content">
              <svg viewBox="0 0 24 24" width="24" height="24" stroke="#728bae" stroke-width="2" fill="none"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"></path><polyline points="17 8 12 3 7 8"></polyline><line x1="12" y1="3" x2="12" y2="15"></line></svg>
              <div class="dropzone-text" style="font-size:13px;">
                <strong id="actaFileName">Arrastra tu PDF aquí</strong><br>
                <span style="font-size:11px;">o selecciona desde tu equipo PDF</span>
              </div>
            </div>
          </div>
          <p style="font-size:12px; color:var(--muted); margin:0 0 12px 0;">Solo se admite formato PDF. Tamaño máximo permitido 20MB.</p>
          <p id="actaUploadMessage" role="status" style="font-size:13px; margin:0 0 16px 0;"></p>
          <div style="display:flex; justify-content:flex-end; gap:12px;">
            <button type="button" class="page-button" id="actaSaveDraftBtn" style="font-weight:600; padding:0 20px;">Guardar borrador</button>
            <button type="button" class="btn-save" id="actaLinkBtn">Vincular acta</button>
          </div>
        </div>
      </section>

      <section class="panel">
        <div class="panel-title" style="flex-direction:column; align-items:flex-start; justify-content:center; padding: 14px 20px;">
          <span style="display:block;">Resultado y término de la audiencia</span>
          <span style="font-size:13px; color:var(--muted); font-family:Inter, sans-serif; font-weight:normal; margin-top:4px;">Registre cómo terminó la sesión para definir el siguiente paso del expediente</span>
        </div>
        <div style="padding: 24px;">
          <div class="radio-cards-container" style="display:grid; grid-template-columns: 1fr 1fr; gap:16px; margin-bottom: 24px;">
            <label class="radio-card">
              <input type="radio" name="resultadoAudiencia" value="total">
              <span class="radio-content">
                <span class="radio-title">Acuerdo total</span>
                <span class="radio-desc">El asunto queda listo para concluir</span>
              </span>
            </label>
            <label class="radio-card">
              <input type="radio" name="resultadoAudiencia" value="parcial">
              <span class="radio-content">
                <span class="radio-title">Acuerdo parcial</span>
                <span class="radio-desc">Quedan puntos pendientes</span>
              </span>
            </label>
            <label class="radio-card">
              <input type="radio" name="resultadoAudiencia" value="sin_acuerdo">
              <span class="radio-content">
                <span class="radio-title">Sin acuerdo</span>
                <span class="radio-desc">Las partes no alcanzaron convenio</span>
              </span>
            </label>
            <label class="radio-card">
              <input type="radio" name="resultadoAudiencia" value="inconclusa">
              <span class="radio-content">
                <span class="radio-title">Audiencia inconclusa</span>
                <span class="radio-desc">Se requiere continuar la sesión</span>
              </span>
            </label>
          </div>
          <div class="form-group" style="margin-bottom: 16px;">
            <label for="outcomeDescription" style="display:block; font-size:14px; font-weight:700; margin-bottom:8px;">Descripción del término</label>
            <textarea id="outcomeDescription" rows="4" style="width:100%; border:1px solid var(--line); border-radius:6px; padding:12px; font-family:inherit; font-size:13px;" placeholder="Describe las circunstancias y los puntos que quedaron resueltos o pendientes."></textarea>
          </div>
          <p id="outcomeMessage" role="status" style="font-size:13px; margin:0 0 16px 0;"></p>
          <div style="display:flex; justify-content:flex-end;">
            <button type="button" class="btn-save" id="outcomeSaveBtn">Guardar</button>
          </div>
        </div>
      </section>
    </div>

    <aside class="panel">
      <div class="panel-title" style="flex-direction:column; align-items:flex-start; justify-content:center; padding: 14px 20px;">
        <span style="display:block;">Solicitud de nueva audiencia</span>
        <span style="font-size:12px; color:var(--muted); font-family:Inter, sans-serif; font-weight:normal; margin-top:4px;">Propón una fecha, la asignación final dependerá de la disponibilidad de la mesa</span>
      </div>
      <div style="padding: 20px;">
        <div id="reschedulePendingBanner" style="display:none; background:#fff4e5; color:#8a5300; padding:12px; border-radius:6px; margin-bottom:16px; font-size:12px;"></div>
        <div class="form-group" style="margin-bottom: 14px;">
          <label for="rescheduleExpediente" style="display:block; font-size:13px; font-weight:700; margin-bottom:6px;">Expediente</label>
          <input type="text" id="rescheduleExpediente" class="form-control" style="width:100%; max-width:210px; box-sizing:border-box; height:38px; padding:0 12px;" value="" readonly>
        </div>
        <div class="form-group" style="margin-bottom: 14px;">
          <label for="rescheduleType" style="display:block; font-size:13px; font-weight:700; margin-bottom:6px;">Tipo de audiencia</label>
          <select id="rescheduleType" class="form-control" style="width:100%; max-width:290px; box-sizing:border-box; height:38px; padding:0 12px;">
            <option value="Continuación de audiencia inicial">Continuación de audiencia inicial</option>
            <option value="Audiencia intermedia">Audiencia intermedia</option>
            <option value="Audiencia de pruebas y alegatos">Audiencia de pruebas y alegatos</option>
            <option value="Audiencia de conciliación">Audiencia de conciliación</option>
          </select>
        </div>
        <div style="display:flex; gap:12px; flex-wrap:wrap; margin-bottom: 20px;">
          <div class="form-group" style="margin-bottom: 0;">
            <label for="rescheduleDate" style="display:block; font-size:13px; font-weight:700; margin-bottom:6px;">Fecha</label>
            <input type="date" id="rescheduleDate" class="form-control" style="width:160px; box-sizing:border-box; height:38px; padding:0 10px;">
          </div>
          <div class="form-group" style="margin-bottom: 0;">
            <label for="rescheduleTime" style="display:block; font-size:13px; font-weight:700; margin-bottom:6px;">Hora</label>
            <input type="time" id="rescheduleTime" class="form-control" style="width:125px; box-sizing:border-box; height:38px; padding:0 10px;">
          </div>
        </div>
        <div style="background:#eef4fb; padding:16px; border-radius:6px; margin-bottom:16px; font-size:12px; color:#1e3a5f;">
          Al enviar, la solicitud aparecerá en <strong>Agendamiento - Por reagendar</strong> con la referencia al expediente.
        </div>
        <p id="rescheduleMessage" role="status" style="font-size:13px; margin:0 0 16px 0;"></p>
        <div style="display:flex; justify-content:space-between; align-items:center;">
          <button type="button" class="btn-cancel" id="rescheduleCancelBtn">Cancelar</button>
          <button type="button" class="btn-save" id="rescheduleSubmitBtn">Reagendar</button>
        </div>
      </div>
    </aside>
  </div>
</section>
