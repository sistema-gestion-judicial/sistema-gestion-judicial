package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/verify-code")
public class VerifyCodeServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("recoveryEmail") == null) {
            resp.sendRedirect(req.getContextPath() + "/recover");
            return;
        }
        req.getRequestDispatcher("/WEB-INF/views/auth/verify-code.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("recoveryEmail") == null) {
            resp.sendRedirect(req.getContextPath() + "/recover");
            return;
        }

        String submittedCode = req.getParameter("code");
        String expectedCode = (String) session.getAttribute("recoveryCode");
        Long expiresAt = (Long) session.getAttribute("recoveryExpiresAt");

        if (expectedCode == null || expiresAt == null || System.currentTimeMillis() > expiresAt) {
            req.setAttribute("error", "El código ha expirado. Solicita uno nuevo.");
            req.getRequestDispatcher("/WEB-INF/views/auth/verify-code.jsp").forward(req, resp);
            return;
        }

        if (submittedCode == null || !expectedCode.equals(submittedCode.trim())) {
            req.setAttribute("error", "El código ingresado es incorrecto.");
            req.getRequestDispatcher("/WEB-INF/views/auth/verify-code.jsp").forward(req, resp);
            return;
        }

        session.removeAttribute("recoveryCode");
        session.removeAttribute("recoveryExpiresAt");
        session.setAttribute("recoveryVerified", Boolean.TRUE);

        resp.sendRedirect(req.getContextPath() + "/reset-password");
    }
}
