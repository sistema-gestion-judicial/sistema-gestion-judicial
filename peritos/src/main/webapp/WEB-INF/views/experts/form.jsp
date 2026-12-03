<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="editing" value="${not empty expertId}" />
<c:set var="pageTitle" value="${editing ? 'Editar perito' : 'Registrar perito'}" />
<c:set var="crumbParent" value="Peritos" />
<c:set var="crumbParentUrl" value="/experts" />
<c:set var="activeNav" value="experts" />
<c:set var="pageScript" value="expert-form.js" />
<c:set var="pageStyle" value="expert-form.css" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="page-head is-form">
  <div class="page-head-main">
    <a class="back-link" href="${ctx}/experts"><i class="bi bi-arrow-left"></i> Volver a Peritos</a>
    <h1 class="page-title"><c:out value="${pageTitle}" /></h1>
    <p class="page-subtitle">
      <c:choose>
        <c:when test="${missingCount > 0}">
          Revise los campos marcados en rojo: faltan ${missingCount}${missingCount == 1 ? ' dato obligatorio' : ' datos obligatorios'}.
        </c:when>
        <c:when test="${not empty errors}">Revise los campos marcados en rojo.</c:when>
        <c:otherwise>Llene los datos del perito. Los campos marcados con * son obligatorios.</c:otherwise>
      </c:choose>
    </p>
  </div>
  <div class="page-head-side">
    <a class="btn btn-secondary" href="${ctx}/experts">Cancelar</a>
    <button type="submit" form="expertForm" class="btn btn-primary">Guardar perito</button>
  </div>
</header>

<form id="expertForm" method="post" enctype="multipart/form-data" novalidate
      action="${ctx}${editing ? '/experts/edit?id='.concat(expertId) : '/experts/new'}"
      data-leave-title="¿Salir sin guardar?" data-leave-text="Los datos que escribió en el formulario se perderán."
      data-leave-cancel="Seguir editando" data-leave-accept="Salir sin guardar">
  <section class="section-card">
    <div class="section-card-body">
      <div class="section-card-head">
        <h2 class="section-card-title">Datos generales</h2>
        <c:if test="${editing}">
          <button type="submit" form="passwordForm" class="btn btn-secondary btn-sm access-button"
                  title="Para un perito sin contraseña o que la olvidó. La anterior dejará de funcionar.">
            <i class="bi bi-key" aria-hidden="true"></i> Generar contraseña temporal
          </button>
        </c:if>
      </div>
      <div class="row g-3">
        <div class="col-lg-4">
          <label for="firstName" class="form-label ${not empty errors.firstName ? 'is-invalid' : ''}">Nombre(s) *</label>
          <input id="firstName" name="firstName" class="form-control ${not empty errors.firstName ? 'is-invalid' : ''}"
                 value="<c:out value='${form.firstName}' />" placeholder="Ej. Ana" maxlength="50"
                 data-only="letters" data-message="Use solo letras.">
          <div class="invalid-feedback"><c:out value="${errors.firstName}" /></div>
        </div>
        <div class="col-lg-4">
          <label for="lastName" class="form-label ${not empty errors.lastName ? 'is-invalid' : ''}">Apellidos *</label>
          <input id="lastName" name="lastName" class="form-control ${not empty errors.lastName ? 'is-invalid' : ''}"
                 value="<c:out value='${form.lastName}' />" placeholder="Ej. López Ruiz" maxlength="50"
                 data-only="letters" data-message="Use solo letras.">
          <div class="invalid-feedback"><c:out value="${errors.lastName}" /></div>
        </div>
        <div class="col-lg-4">
          <label for="email" class="form-label ${not empty errors.email ? 'is-invalid' : ''}">Correo electrónico *</label>
          <div class="suggest">
            <input id="email" name="email" type="email" class="form-control ${not empty errors.email ? 'is-invalid' : ''}"
                   value="<c:out value='${form.email}' />" placeholder="correo@ejemplo.com" maxlength="50" autocomplete="off"
                   role="combobox" aria-expanded="false" aria-controls="emailOptions" aria-autocomplete="list"
                   data-domains="gmail.com,outlook.com,hotmail.com,yahoo.com,yahoo.com.mx,icloud.com,live.com,live.com.mx,outlook.es,hotmail.es,prodigy.net.mx,utez.edu.mx">
            <ul id="emailOptions" class="suggest-list" role="listbox" hidden></ul>
          </div>
          <div class="invalid-feedback ${not empty errors.email ? 'd-block' : ''}"><c:out value="${errors.email}" /></div>
        </div>
        <div class="col-lg-4">
          <label for="phone" class="form-label ${not empty errors.phone ? 'is-invalid' : ''}">Teléfono</label>
          <div class="input-group phone-group ${not empty errors.phone ? 'has-validation' : ''}">
            <select id="phoneCountry" name="phoneCountry" class="form-select phone-country" aria-label="Lada del país">
              <c:forEach var="country" items="${phoneCountries}">
                <option value="${country.dialCode}" title="<c:out value='${country.label}' />"
                        ${country.dialCode == form.phoneCountry ? 'selected' : ''}><c:out value="${country.dialCode.concat(' ').concat(country.label)}" /></option>
              </c:forEach>
            </select>
            <input id="phone" name="phone" type="tel" class="form-control ${not empty errors.phone ? 'is-invalid' : ''}"
                   value="<c:out value='${form.phone}' />" placeholder="777-000-0000" maxlength="12" inputmode="numeric"
                   data-only="phone" data-message="Use solo números.">
          </div>
          <div class="invalid-feedback ${not empty errors.phone ? 'd-block' : ''}"><c:out value="${errors.phone}" /></div>
        </div>
        <div class="col-lg-4">
          <label for="professionalLicense" class="form-label ${not empty errors.professionalLicense ? 'is-invalid' : ''}">Cédula profesional *</label>
          <input id="professionalLicense" name="professionalLicense"
                 class="form-control ${not empty errors.professionalLicense ? 'is-invalid' : ''}"
                 value="<c:out value='${form.professionalLicense}' />" placeholder="Número de cédula" maxlength="10" inputmode="numeric"
                 data-only="digits" data-message="Use solo números.">
          <div class="invalid-feedback"><c:out value="${errors.professionalLicense}" /></div>
        </div>
        <div class="col-lg-4">
          <label for="specialty" class="form-label ${not empty errors.specialty ? 'is-invalid' : ''}">Especialidad *</label>
          <div class="suggest">
            <input id="specialty" name="specialty" class="form-select ${not empty errors.specialty ? 'is-invalid' : ''}"
                   value="<c:out value='${form.specialty}' />" placeholder="Ej. Contabilidad" autocomplete="off"
                   role="combobox" aria-expanded="false" aria-controls="specialtyOptions" aria-autocomplete="list"
                   data-options="<c:out value='${specialtyNames}' />" data-empty="No hay especialidades parecidas.">
            <ul id="specialtyOptions" class="suggest-list" role="listbox" hidden></ul>
          </div>
          <div class="invalid-feedback ${not empty errors.specialty ? 'd-block' : ''}"><c:out value="${errors.specialty}" /></div>
        </div>
      </div>

      <h2 class="section-card-title mt-4">Materias y certificación</h2>
      <div class="row g-3">
        <div class="col-lg-6">
          <span id="subjectsLabel" class="form-label d-block ${not empty errors.subjects ? 'is-invalid' : ''}">Materias que atiende *</span>
          <div class="dropdown subject-picker">
            <button id="subjectsButton" type="button" aria-labelledby="subjectsLabel"
                    class="form-select text-start ${not empty errors.subjects ? 'is-invalid' : ''}"
                    data-bs-toggle="dropdown" data-bs-auto-close="outside" aria-expanded="false"
                    data-placeholder="Selecciona una o varias">Selecciona una o varias</button>
            <ul class="dropdown-menu w-100">
              <c:forEach var="subject" items="${subjectOptions}">
                <c:set var="checked" value="false" />
                <c:forEach var="code" items="${form.subjects}">
                  <c:if test="${code == subject.code}"><c:set var="checked" value="true" /></c:if>
                </c:forEach>
                <li>
                  <label class="dropdown-item d-flex align-items-center gap-2">
                    <input class="form-check-input mt-0" type="checkbox" name="subjects" value="${subject.code}"
                           data-label="${subject.label}" ${checked ? 'checked' : ''}>
                    <c:out value="${subject.label}" />
                  </label>
                </li>
              </c:forEach>
            </ul>
          </div>
          <div class="invalid-feedback ${not empty errors.subjects ? 'd-block' : ''}"><c:out value="${errors.subjects}" /></div>
        </div>
        <div class="col-lg-6">
          <label for="certificationExpiry" class="form-label ${not empty errors.certificationExpiry ? 'is-invalid' : ''}">Vigencia de certificación</label>
          <input id="certificationExpiry" name="certificationExpiry" type="date"
                 class="form-control ${not empty errors.certificationExpiry ? 'is-invalid' : ''}"
                 value="<c:out value='${form.certificationExpiry}' />" aria-describedby="expiryState">
          <div class="invalid-feedback"><c:out value="${errors.certificationExpiry}" /></div>
          <p id="expiryState" class="expiry-state" aria-live="polite" hidden
             data-valid="Vigente hasta el {date}." data-expired="Vencida desde el {date}."></p>
        </div>
      </div>
    </div>
  </section>

  <section class="section-card">
    <div class="section-card-body">
      <h2 class="section-card-title">Documentos</h2>
      <p class="section-card-text">
        Adjunte la cédula profesional y la certificación en PDF<c:if test="${editing}">; si sube un archivo nuevo, reemplaza al actual</c:if>.
      </p>
      <div class="document-slots">
        <c:forEach var="kind" items="${documentKinds}">
          <c:set var="current" value="${currentDocuments[kind]}" />
          <c:set var="slotError" value="${errors[kind.field]}" />
          <div class="document-slot">
            <p class="form-label mb-2 ${not empty slotError ? 'is-invalid' : ''}">
              <c:out value="${kind.label}" /><c:if test="${not editing}"> *</c:if>
            </p>
            <c:if test="${not empty current}">
              <c:url var="currentUrl" value="/experts/document">
                <c:param name="expert" value="${expertId}" />
                <c:param name="id" value="${current.id}" />
              </c:url>
              <p class="document-current">
                <i class="bi bi-file-earmark-pdf" aria-hidden="true"></i>
                <a href="${currentUrl}" target="_blank" rel="noopener"><c:out value="${current.fileName}" /></a>
                <small><c:out value="${current.sizeText}" /> &middot; <c:out value="${current.uploadedDateText}" /></small>
              </p>
            </c:if>
            <label class="upload-zone is-compact ${not empty slotError ? 'is-invalid' : ''}" for="${kind.field}">
              <i class="bi bi-upload" aria-hidden="true"></i>
              <strong>${not empty current ? 'Reemplazar archivo' : 'Arrastre o seleccione el archivo'}</strong>
              <span>PDF &middot; máximo 10 MB</span>
              <input id="${kind.field}" name="${kind.field}" type="file" accept=".pdf,application/pdf"
                     class="visually-hidden" data-file-list="${kind.field}Selected">
            </label>
            <ul id="${kind.field}Selected" class="upload-list"></ul>
            <div class="invalid-feedback ${not empty slotError ? 'd-block' : ''}"><c:out value="${slotError}" /></div>
          </div>
        </c:forEach>
      </div>
      <c:if test="${not empty otherDocuments}">
        <p class="form-label mt-3 mb-2">Otros documentos</p>
        <ul class="document-others">
          <c:forEach var="other" items="${otherDocuments}">
            <c:url var="otherUrl" value="/experts/document">
              <c:param name="expert" value="${expertId}" />
              <c:param name="id" value="${other.id}" />
            </c:url>
            <li>
              <i class="bi bi-file-earmark-pdf" aria-hidden="true"></i>
              <a href="${otherUrl}" target="_blank" rel="noopener"><c:out value="${other.fileName}" /></a>
              <small><c:out value="${other.sizeText}" /> &middot; <c:out value="${other.uploadedDateText}" /></small>
            </li>
          </c:forEach>
        </ul>
      </c:if>
      <div class="invalid-feedback ${not empty errors.documents ? 'd-block' : ''}"><c:out value="${errors.documents}" /></div>
    </div>
  </section>
</form>

<c:if test="${editing}">
  <form id="passwordForm" method="post" action="${ctx}/experts/password" data-confirm
        data-confirm-title="Generar contraseña temporal"
        data-confirm-text="Se generará una contraseña nueva para <c:out value='${form.firstName} ${form.lastName}' />. Si ya tenía una, dejará de funcionar."
        data-confirm-cancel="Cancelar" data-confirm-accept="Generar contraseña">
    <input type="hidden" name="id" value="${expertId}">
  </form>
</c:if>

<c:if test="${not empty issuedPassword}">
  <div class="modal fade modal-mor" id="issuedPasswordModal" tabindex="-1" aria-labelledby="issuedPasswordTitle"
       aria-hidden="true" data-open-on-load>
    <div class="modal-dialog modal-dialog-centered">
      <div class="modal-content">
        <div class="modal-header">
          <h2 class="modal-title" id="issuedPasswordTitle">Contraseña temporal generada</h2>
        </div>
        <div class="modal-body">
          <p class="mb-0">Se generó una contraseña temporal para <c:out value="${issuedPassword.name}" />.</p>
          <div class="temporary-password">
            <span>Contraseña temporal para su próximo acceso</span>
            <strong><c:out value="${issuedPassword.password}" /></strong>
            <small>Entréguela al perito. Solo se muestra esta vez y deberá cambiarla al entrar.</small>
          </div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-primary" data-bs-dismiss="modal">Aceptar</button>
        </div>
      </div>
    </div>
  </div>
</c:if>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
