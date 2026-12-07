<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Cambiar contraseña · SSCT</title>
  <link href="https://fonts.googleapis.com/css2?family=Merriweather:wght@400;700&family=Roboto:wght@400;500;700&display=swap" rel="stylesheet">
  <link rel="stylesheet" href="${ctx}/webjars/bootstrap/5.3.3/css/bootstrap.min.css">
  <link rel="stylesheet" href="${ctx}/assets/css/styles.css?v=${requestScope.assetV}">
  <c:if test="${not empty themeCss}"><style>${themeCss}</style></c:if>
</head>
<body class="login-body">${themeSvg}
<div class="login-split">
  <aside class="login-left">
    <span class="logo-box logo-lg" role="img" aria-label="Tocas"><img src="${pageContext.request.contextPath}/assets/img/figma/logo-balanza.svg" width="60" height="60" alt=""></span>
    <div class="login-hero">
      <span class="accent-line"></span>
      <h2>Sistema de Seguimiento y Control de Tocas</h2>
      <small>Segunda instancia</small>
    </div>
    <div class="login-foot"><p>Acceso exclusivo para personal autorizado.</p></div>
  </aside>
  <section class="login-right">
    <div class="login-card">
      <h1>Cambie su contraseña</h1>
      <p class="login-intro">Entró con una contraseña temporal. Escriba una propia para continuar: 8 caracteres o más, con letras y números.</p>
      <form method="post" action="${ctx}/cambiar-contrasena" novalidate autocomplete="off">
        <label class="mini-label" for="password">Contraseña nueva</label>
        <input class="field ${not empty error ? 'is-error' : ''}" type="password" id="password" name="password" autocomplete="new-password" autofocus>
        <label class="mini-label mt-3" for="confirmation">Repita la contraseña</label>
        <input class="field ${not empty error ? 'is-error' : ''}" type="password" id="confirmation" name="confirmation" autocomplete="new-password">
        <div class="login-row">
          <c:if test="${not empty error}"><span class="login-error" role="alert"><t:icon name="alert" size="15"/> <c:out value="${error}"/></span></c:if>
        </div>
        <button type="submit" class="btn btn-dark-g w-100 mt-2">Guardar y continuar</button>
      </form>
      <p class="mt-3 text-center"><a class="link-g" href="${ctx}/logout">Cerrar sesión</a></p>
    </div>
  </section>
</div>
</body>
</html>
