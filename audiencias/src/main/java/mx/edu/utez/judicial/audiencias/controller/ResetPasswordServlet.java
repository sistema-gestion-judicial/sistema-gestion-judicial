package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.security.PasswordHasher;

@WebServlet("/reset-password")
public class ResetPasswordServlet extends HttpServlet {

    private static final Pattern STRONG_PASSWORD =
        Pattern.compile("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!._\\-*?])(?=\\S+$).{8,}$");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !Boolean.TRUE.equals(session.getAttribute("recoveryVerified"))) {
            resp.sendRedirect(req.getContextPath() + "/recover");
            return;
        }
        req.getRequestDispatcher("/WEB-INF/views/auth/new-password.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !Boolean.TRUE.equals(session.getAttribute("recoveryVerified"))
            || session.getAttribute("recoveryEmail") == null) {
            resp.sendRedirect(req.getContextPath() + "/recover");
            return;
        }

        String email = (String) session.getAttribute("recoveryEmail");
        String newPassword = req.getParameter("newPassword");
        String confirmPassword = req.getParameter("confirmPassword");

        if (newPassword == null || !STRONG_PASSWORD.matcher(newPassword).matches()) {
            req.setAttribute("error", "La contraseña no cumple con todos los requisitos de seguridad.");
            req.getRequestDispatcher("/WEB-INF/views/auth/new-password.jsp").forward(req, resp);
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            req.setAttribute("error", "Las contraseñas no coinciden.");
            req.getRequestDispatcher("/WEB-INF/views/auth/new-password.jsp").forward(req, resp);
            return;
        }

        String hashedPassword = PasswordHasher.hash(newPassword);
        HearingsDaos.userDao().updatePassword(email, hashedPassword);

        session.removeAttribute("recoveryEmail");
        session.removeAttribute("recoveryVerified");

        req.setAttribute("passwordUpdated", true);
        req.getRequestDispatcher("/WEB-INF/views/auth/new-password.jsp").forward(req, resp);
    }
}
