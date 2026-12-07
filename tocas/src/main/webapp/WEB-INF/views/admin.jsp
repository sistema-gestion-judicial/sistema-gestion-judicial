<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="img" value="${ctx}/assets/img/figma"/>
<%-- Administrador de Tocas. Figma: 09 Salas y magistrados, 10 Formularios, 12 Configuración y bitácora.
     Una sola página: admin.js muestra la sección del enlace (#inicio, #salas, ...) y trabaja con /api/v1/admin. --%>
<t:page title="Inicio" subtitle="Resumen de la carga de trabajo de las salas." variant="admin" crumb="Resumen" headClass="admin-head">
  <jsp:attribute name="actions">
    <div class="admin-actions" data-for="apariencia" hidden>
      <button type="button" class="btn btn-outline-g" id="appearanceReset">Restablecer valores originales</button>
      <button type="submit" class="btn btn-dark-g" form="appearanceForm">Guardar cambios</button>
    </div>
  </jsp:attribute>
  <jsp:attribute name="tabs">
    <div class="tabs-row admin-tabs-row" hidden>
      <nav class="tabs-bar" aria-label="Salas y magistrados">
        <a href="#salas" data-tab="salas">Salas</a>
        <a href="#magistrados" data-tab="magistrados">Magistrados</a>
      </nav>
    </div>
  </jsp:attribute>
  <jsp:attribute name="scripts">
    <script src="${ctx}/assets/js/admin.js?v=${requestScope.assetV}"></script>
    <script src="${ctx}/assets/js/appearance.js?v=${requestScope.assetV}"></script>
  </jsp:attribute>
  <jsp:body>
  <link rel="stylesheet" href="${ctx}/assets/css/admin.css?v=${requestScope.assetV}">
  <div id="notice" class="alert-g d-none" role="status"></div>
  <p class="admin-loading" id="loading">Cargando…</p>

  <%-- ================= Inicio: carga de trabajo ================= --%>
  <section class="admin-view" data-view="inicio" hidden>
    <div class="stat-row" id="totals"></div>
    <section class="panel admin-panel">
      <div class="list-head"><h2>CARGA DE TRABAJO POR SALA</h2><p>Cuántas tocas tiene cada sala y su magistrado. No muestra el contenido de las tocas.</p></div>
      <div class="table-responsive">
        <table class="grid-table admin-grid">
          <thead><tr><th>Sala</th><th>Magistrado</th><th class="num">Nuevas</th><th class="num">Próximas</th><th class="num">Concluidas</th><th class="num">Total</th><th>Carga de trabajo</th></tr></thead>
          <tbody id="workloadRows"></tbody>
        </table>
      </div>
    </section>
    <div class="info-box mt-3">La carga de trabajo es solo informativa: nunca impide recibir tocas. Si una sala está ocupada, solo se agenda una fecha más lejana.</div>
  </section>

  <%-- ================= Tocas sin magistrado (sala sin titular) ================= --%>
  <section class="admin-view" data-view="asignar" hidden>
    <section class="panel admin-panel">
      <div class="list-head"><h2>TOCAS SIN MAGISTRADO</h2><span class="list-count" id="unassignedCount"></span>
        <p>Cada toca se asigna sola a la sala con menos tocas activas del estado. Solo aparece aquí si su sala se quedó sin titular
          (por ejemplo, por la baja del magistrado): en cuanto la sala tenga titular, sus tocas pasan a él. Nadie las redistribuye a mano.</p></div>
      <div class="table-responsive">
        <table class="grid-table admin-grid">
          <thead><tr><th>Toca</th><th>Expediente</th><th>Materia</th><th>Sala</th><th>Recibida</th><th>Situación de la sala</th><th class="text-end">Acciones</th></tr></thead>
          <tbody id="unassignedRows"></tbody>
        </table>
      </div>
    </section>
  </section>

  <%-- ================= Salas (Figma 785:2510) ================= --%>
  <section class="admin-view" data-view="salas" hidden>
    <div class="filter-bar admin-filter">
      <label class="search-box glass-field"><img class="search-ico" src="${img}/icon-buscar.svg" width="20" height="20" alt="">
        <input type="search" id="salaSearch" placeholder="Buscar sala o magistrado" aria-label="Buscar sala o magistrado"></label>
      <div class="dropdown glass-select" data-filter="salaEstado" data-value="">
        <button type="button" class="range-btn select-btn glass-field" data-bs-toggle="dropdown" data-bs-offset="0,8" aria-expanded="false">
          <span class="js-filter-label">Todos los estados</span><img class="field-chevron" src="${img}/icon-flecha-abajo.svg" width="15" height="8" alt=""></button>
        <ul class="dropdown-menu glass-menu option-menu">
          <li><button type="button" class="dropdown-item js-filter-option active" data-value="">Todos los estados</button></li>
          <li><button type="button" class="dropdown-item js-filter-option" data-value="DISPONIBLE">Disponible</button></li>
          <li><button type="button" class="dropdown-item js-filter-option" data-value="OCUPADA">Ocupada</button></li>
        </ul>
      </div>
      <a class="btn btn-dark-g admin-cta" href="#sala-nueva">Registrar sala</a>
    </div>
    <section class="panel admin-panel">
      <div class="list-head list-head-sm"><h2>SALAS REGISTRADAS</h2></div>
      <div class="table-responsive">
        <table class="grid-table admin-grid">
          <thead><tr><th>Sala</th><th>Ubicación</th><th>Magistrado</th><th>Estado</th><th class="num">Tocas activas</th><th>Fecha libre</th><th class="text-end">Acciones</th></tr></thead>
          <tbody id="salaRows"></tbody>
        </table>
      </div>
      <div class="table-foot"><span id="salaCount"></span></div>
    </section>
    <div class="info-box mt-3">La carga de trabajo es solo informativa: nunca impide recibir tocas. Si una sala está ocupada, solo se agenda una fecha más lejana.</div>
  </section>

  <%-- ================= Magistrados (Figma 785:2701) ================= --%>
  <section class="admin-view" data-view="magistrados" hidden>
    <div class="filter-bar admin-filter">
      <label class="search-box glass-field"><img class="search-ico" src="${img}/icon-buscar.svg" width="20" height="20" alt="">
        <input type="search" id="magSearch" placeholder="Buscar magistrado" aria-label="Buscar magistrado"></label>
      <div class="dropdown glass-select" data-filter="magEstado" data-value="">
        <button type="button" class="range-btn select-btn glass-field" data-bs-toggle="dropdown" data-bs-offset="0,8" aria-expanded="false">
          <span class="js-filter-label">Todos los estados</span><img class="field-chevron" src="${img}/icon-flecha-abajo.svg" width="15" height="8" alt=""></button>
        <ul class="dropdown-menu glass-menu option-menu">
          <li><button type="button" class="dropdown-item js-filter-option active" data-value="">Todos los estados</button></li>
          <li><button type="button" class="dropdown-item js-filter-option" data-value="ACTIVO">Activo</button></li>
          <li><button type="button" class="dropdown-item js-filter-option" data-value="BAJA">De baja</button></li>
        </ul>
      </div>
      <a class="btn btn-dark-g admin-cta" href="#magistrado-nuevo">Registrar magistrado</a>
    </div>
    <section class="panel admin-panel">
      <div class="list-head list-head-sm"><h2>MAGISTRADOS REGISTRADOS</h2></div>
      <div class="table-responsive">
        <table class="grid-table admin-grid">
          <thead><tr><th>Nombre</th><th>Sala asignada</th><th>Estado</th><th class="num">Tocas activas</th><th>Carga de trabajo</th><th class="text-end">Acciones</th></tr></thead>
          <tbody id="magRows"></tbody>
        </table>
      </div>
      <div class="table-foot"><span id="magCount"></span></div>
    </section>
    <div class="info-box mt-3">La carga de trabajo es solo informativa: nunca impide recibir tocas. Si una sala está ocupada, solo se agenda una fecha más lejana.</div>
  </section>

  <%-- ================= Registrar / editar sala (Figma 785:3310, 785:3452) ================= --%>
  <section class="admin-view" data-view="sala-form" hidden>
    <div class="admin-form-grid">
      <form class="panel admin-form" id="salaForm" novalidate>
        <div class="panel-head"><h2>DATOS DE LA SALA</h2></div>
        <div class="admin-form-body">
          <label class="mini-label" for="salaNombre">Nombre o número de la sala *</label>
          <input class="field" id="salaNombre" maxlength="100" placeholder="Ej. Quinta Sala Civil">
          <p class="field-error" data-error="salaNombre"></p>
          <span class="mini-label">Ubicación *</span>
          <div class="admin-loc">
            <input class="field" id="salaEdificio" maxlength="50" placeholder="Edificio" aria-label="Edificio">
            <input class="field" id="salaPiso" maxlength="30" placeholder="Piso" aria-label="Piso">
            <input class="field" id="salaReferencia" maxlength="60" placeholder="Referencia" aria-label="Referencia">
          </div>
          <p class="field-error" data-error="salaEdificio"></p>
          <p class="field-hint">Esta ubicación se informa a Oficialía de Partes.</p>
          <div class="admin-two">
            <div><label class="mini-label" for="salaMateria">Materia (dato informativo) *</label>
              <select class="field" id="salaMateria"><option value="CIV">Civil</option><option value="FAM">Familiar</option><option value="MER">Mercantil</option><option value="PEN">Penal</option></select></div>
            <div><label class="mini-label" for="salaDistrito">Distrito judicial *</label>
              <select class="field" id="salaDistrito">
                <option value="CVA">Cuernavaca (CVA)</option><option value="YAU">Yautepec (YAU)</option>
                <option value="JOJ">Jojutla (JOJ)</option><option value="CUA">Cuautla (CUA)</option>
              </select></div>
          </div>
          <label class="mini-label" for="salaTitular">Magistrado asignado</label>
          <select class="field" id="salaTitular" aria-describedby="salaTitularHint"></select>
          <p class="field-hint" id="salaTitularHint"></p>
          <div class="admin-two">
            <fieldset><legend class="mini-label">Estado</legend>
              <div class="admin-radios">
                <label><input type="radio" name="salaEstado" value="DISPONIBLE" checked> Disponible</label>
                <label><input type="radio" name="salaEstado" value="OCUPADA"> Ocupada</label>
              </div></fieldset>
            <div><label class="mini-label" for="salaFechaLibre">Fecha libre para ponencias</label>
              <input class="field" type="date" id="salaFechaLibre"></div>
          </div>
        </div>
        <div class="admin-form-foot">
          <button type="button" class="btn btn-outline-g me-auto" id="salaBaja" hidden>Dar de baja la sala</button>
          <a class="btn btn-outline-g" href="#salas">Cancelar</a>
          <button type="submit" class="btn btn-dark-g">Guardar</button>
        </div>
      </form>
      <aside class="panel admin-side">
        <div class="panel-head"><h2 id="salaSideTitle">IMPORTANTE</h2></div>
        <div class="admin-side-body" id="salaSide">
          <p>Las salas no se relacionan con juzgados. El juzgado solo es el origen de una toca. Los campos con * son obligatorios.</p>
        </div>
      </aside>
    </div>
  </section>

  <%-- ================= Registrar / editar magistrado (Figma 785:3887, 785:3736) ================= --%>
  <section class="admin-view" data-view="mag-form" hidden>
    <div class="admin-form-grid">
      <form class="panel admin-form" id="magForm" novalidate>
        <div class="panel-head"><h2>DATOS DEL MAGISTRADO</h2></div>
        <div class="admin-form-body">
          <label class="mini-label" for="magName">Nombre completo *</label>
          <input class="field" id="magName" maxlength="150" placeholder="Nombre y apellidos">
          <p class="field-error" data-error="magName"></p>
          <label class="mini-label" for="magEmail">Correo electrónico (usuario de acceso) *</label>
          <input class="field" type="email" id="magEmail" maxlength="150" placeholder="nombre@tribunal.gob.mx">
          <p class="field-error" data-error="magEmail"></p>
          <label class="mini-label" for="magSala">Sala asignada</label>
          <select class="field" id="magSala" aria-describedby="magSalaHint"></select>
          <p class="field-hint" id="magSalaHint"></p>
          <fieldset id="magEstadoField" hidden><legend class="mini-label mt-3">Estado</legend>
            <div class="admin-radios">
              <label><input type="radio" name="magEstado" value="ACTIVO" checked> Activo</label>
              <label><input type="radio" name="magEstado" value="BAJA"> Inactivo</label>
            </div></fieldset>
        </div>
        <div class="admin-form-foot">
          <button type="button" class="btn btn-outline-g me-auto" id="magBaja" hidden>Dar de baja al magistrado</button>
          <a class="btn btn-outline-g" href="#magistrados">Cancelar</a>
          <button type="submit" class="btn btn-dark-g">Guardar</button>
        </div>
      </form>
      <aside class="panel admin-side">
        <div class="panel-head"><h2>IMPORTANTE</h2></div>
        <div class="admin-side-body" id="magSide">
          <p>El correo será su usuario de acceso. Al registrarlo se genera una contraseña temporal que se muestra una sola vez; el magistrado la cambia al entrar. Los campos con * son obligatorios.</p>
        </div>
      </aside>
    </div>
  </section>

  <%-- ================= Bitácora general (Figma 785:5275) ================= --%>
  <section class="admin-view" data-view="bitacora" hidden>
    <div class="filter-bar admin-filter">
      <label class="search-box glass-field"><img class="search-ico" src="${img}/icon-buscar.svg" width="20" height="20" alt="">
        <input type="search" id="auditSearch" placeholder="Buscar usuario, toca o detalle" aria-label="Buscar en la bitácora"></label>
      <div class="dropdown glass-select" data-filter="auditAccion" data-value="">
        <button type="button" class="range-btn select-btn glass-field admin-wide-select" data-bs-toggle="dropdown" data-bs-offset="0,8" aria-expanded="false">
          <span class="js-filter-label">Todas las acciones</span><img class="field-chevron" src="${img}/icon-flecha-abajo.svg" width="15" height="8" alt=""></button>
        <ul class="dropdown-menu glass-menu option-menu admin-scroll-menu" id="auditActions"></ul>
      </div>
    </div>
    <section class="panel admin-panel">
      <div class="list-head list-head-sm"><h2>MOVIMIENTOS</h2><span class="tag tag-sage ms-auto">Solo lectura</span></div>
      <div class="table-responsive">
        <table class="grid-table admin-grid">
          <thead><tr><th>Fecha y hora</th><th>Usuario</th><th>Acción</th><th>Toca</th><th>Detalle</th></tr></thead>
          <tbody id="auditRows"></tbody>
        </table>
      </div>
      <div class="table-foot"><span id="auditCount"></span><nav class="pager" id="auditPager" aria-label="Paginación"></nav></div>
    </section>
  </section>

  <%-- ================= Configuración visual (Figma 785:4844) ================= --%>
  <section class="admin-view" data-view="apariencia" hidden>
    <div class="appearance-grid">
      <form class="panel admin-form" id="appearanceForm" novalidate>
        <div class="panel-head"><h2>IDENTIDAD INSTITUCIONAL</h2></div>
        <div class="admin-form-body">
          <div class="color-row"><label for="cPrincipal">Color principal<small>Botones, menú y títulos</small></label>
            <input type="color" id="cPrincipal" data-key="colorPrincipal"><input class="field hex" data-hex="colorPrincipal" maxlength="7" aria-label="Color principal en hexadecimal"></div>
          <div class="color-row"><label for="cSecundario">Color secundario<small>Encabezados de los paneles</small></label>
            <input type="color" id="cSecundario" data-key="colorSecundario"><input class="field hex" data-hex="colorSecundario" maxlength="7" aria-label="Color secundario en hexadecimal"></div>
          <div class="color-row"><label for="cFondo">Color de fondo<small>Fondo de las pantallas</small></label>
            <input type="color" id="cFondo" data-key="colorFondo"><input class="field hex" data-hex="colorFondo" maxlength="7" aria-label="Color de fondo en hexadecimal"></div>
          <div class="color-row"><label for="cNueva">Estado Nueva</label>
            <input type="color" id="cNueva" data-key="colorNueva"><input class="field hex" data-hex="colorNueva" maxlength="7" aria-label="Estado Nueva en hexadecimal"></div>
          <div class="color-row"><label for="cProxima">Estado Próxima</label>
            <input type="color" id="cProxima" data-key="colorProxima"><input class="field hex" data-hex="colorProxima" maxlength="7" aria-label="Estado Próxima en hexadecimal"></div>
          <div class="color-row"><label for="cConcluida">Estado Concluida</label>
            <input type="color" id="cConcluida" data-key="colorConcluida"><input class="field hex" data-hex="colorConcluida" maxlength="7" aria-label="Estado Concluida en hexadecimal"></div>
          <p class="mini-label mt-3 mb-1">Tipografía</p>
          <p class="field-hint mt-0">Merriweather · Roboto (fija)</p>
          <div class="contrast-note" id="contrastNote">Contraste adecuado con el texto.</div>
        </div>
      </form>
      <section class="panel admin-form">
        <div class="panel-head"><h2>VISTA PREVIA</h2><span class="tag tag-tan ms-auto" id="unsavedTag" hidden>Cambios sin guardar</span></div>
        <div class="admin-form-body" id="appearancePreview">
          <div class="pv-screen">
            <div class="pv-nav"><strong>SSCT</strong><span class="on">Inicio</span><span>Mis tocas</span></div>
            <div class="pv-buttons"><span class="btn btn-dark-g pv-btn">Botón principal</span><span class="btn btn-outline-g pv-btn-2">Secundario</span></div>
            <div class="pv-tags"><span class="tag tag-dot pv-tag" data-pv="colorNueva">Nueva</span><span class="tag pv-tag" data-pv="colorProxima">Próxima</span><span class="tag tag-dot pv-tag" data-pv="colorConcluida">Concluida</span></div>
            <table class="pv-table">
              <thead><tr><th>Toca</th><th>Partes</th><th>Estado</th></tr></thead>
              <tbody>
                <tr><td>T-000418/2026</td><td>Paloma vs Alejandro</td><td><span class="tag tag-dot pv-tag" data-pv="colorNueva">Nueva</span></td></tr>
                <tr><td>T-000377/2026</td><td>Alonso vs Arriola</td><td><span class="tag pv-tag" data-pv="colorProxima">Próxima</span></td></tr>
                <tr><td>T-000391/2026</td><td>Canelo vs Mora</td><td><span class="tag tag-dot pv-tag" data-pv="colorConcluida">Concluida</span></td></tr>
              </tbody>
            </table>
          </div>
          <div class="info-box mt-3">El cambio se aplicará a todos los usuarios al guardar. Los colores se aplican mediante variables, sin modificar cada pantalla.</div>
        </div>
      </section>
    </div>
  </section>

  <%-- Dar de baja (Figma 785:5492) --%>
  <div class="modal fade" id="bajaModal" tabindex="-1" aria-labelledby="bajaTitle" aria-hidden="true"><div class="modal-dialog modal-dialog-centered">
    <div class="modal-content app-modal">
      <div class="modal-head"><h2 id="bajaTitle">Dar de baja</h2><button type="button" class="modal-x" data-bs-dismiss="modal" aria-label="Cerrar"><t:icon name="close" size="16"/></button></div>
      <div class="modal-body-g">
        <p id="bajaText"></p>
        <div class="baja-warn" id="bajaWarn" hidden></div>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-outline-g" data-bs-dismiss="modal">Cancelar</button>
        <button type="button" class="btn btn-dark-g" id="bajaConfirm">Dar de baja</button></div>
    </div>
  </div></div>
  </jsp:body>
</t:page>
