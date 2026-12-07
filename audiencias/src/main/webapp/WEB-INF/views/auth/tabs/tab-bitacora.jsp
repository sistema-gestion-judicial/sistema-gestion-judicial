<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<section class="tab-panel" id="panel-bitacora" role="tabpanel" aria-labelledby="tab-bitacora" hidden>
  <div class="panel agenda">
    <div class="agenda-heading" style="display:flex; justify-content:space-between; align-items:center; background: #e2e6de; padding: 10px 20px; min-height: 52px; border-bottom:1px solid var(--line);">
      <h2 style="font-family: Georgia, serif; font-size: 20px; font-weight: 600; color: #2e3b2c; margin:0;">Historial del expediente</h2>
      <span style="font-size:13px; color:var(--muted);">Solo lectura</span>
    </div>
    <div class="table-scroll">
      <table style="width:100%;">
        <thead>
        <tr>
          <th style="padding-left: 24px;">Fecha y hora</th>
          <th>Usuario</th>
          <th>Acción</th>
          <th>Detalle</th>
        </tr>
        </thead>
        <tbody id="auditLogRows">
        <tr><td colspan="4" style="padding:20px 24px; color:var(--muted);">Cargando bitácora…</td></tr>
        </tbody>
      </table>
    </div>
    <div id="auditLogCount" style="padding: 20px 24px; font-size:12px; color:var(--muted);"></div>
  </div>
</section>
