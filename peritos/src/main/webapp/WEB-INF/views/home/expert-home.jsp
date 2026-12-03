<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Resumen" />
<c:set var="activeNav" value="home" />
<%@ include file="/WEB-INF/views/layout/head.jspf" %>
<%@ include file="/WEB-INF/views/layout/app-start.jspf" %>

<header class="app-topbar">
  <div>
    <h1 class="page-title">Inicio</h1>
    <p class="page-subtitle">Esto es lo que requiere su atención hoy.</p>
  </div>
</header>

<%@ include file="/WEB-INF/views/layout/app-end.jspf" %>
