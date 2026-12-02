<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
  response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
  response.setHeader("Pragma", "no-cache");
  response.setDateHeader("Expires", 0);

  if (session.getAttribute("recoveryEmail") == null) {
    response.sendRedirect(request.getContextPath() + "/recover");
    return;
  }
%>
<jsp:forward page="/WEB-INF/views/auth/verify-code.jsp" />
