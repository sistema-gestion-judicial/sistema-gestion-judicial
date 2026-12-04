package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.security.AuthSession;
import mx.edu.utez.judicial.audiencias.security.PasswordHasher;
import mx.edu.utez.judicial.audiencias.security.SessionUser;

/**
 * GET/POST /cambiar-contrasena: a user who signed in with a temporary password chooses their own. Until then
 * {@link mx.edu.utez.judicial.audiencias.filter.AuthFilter} sends every page here.
 */
@WebServlet(AuthSession.CHANGE_PASSWORD_PATH)
public class ChangePasswordServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/auth/change-password.jsp";
    static final int MIN_LENGTH = 10;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher(VIEW).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        Optional<SessionUser> user = AuthSession.current(req);
        if (user.isEmpty()) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        String password = req.getParameter("password");
        String problem = problem(password, req.getParameter("confirmation"));
        if (problem != null) {
            req.setAttribute("errorMessage", problem);
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.getRequestDispatcher(VIEW).forward(req, resp);
            return;
        }
        HearingsDaos.userDao().updatePassword(user.get().getId(), PasswordHasher.hash(password), false);
        req.getSession().removeAttribute(AuthSession.MUST_CHANGE_PASSWORD);
        resp.sendRedirect(req.getContextPath() + AuthSession.homePath(user.get().getRole()));
    }

    /** What is wrong with the new password, in Spanish; null when it can be used. */
    static String problem(String password, String confirmation) {
        if (password == null || password.length() < MIN_LENGTH || !password.matches(".*[A-Za-z].*")
                || !password.matches(".*\\d.*") || !PasswordHasher.isUsable(password)) {
            return "La contraseña debe tener al menos " + MIN_LENGTH + " caracteres, con letras y números.";
        }
        if (!password.equals(confirmation)) {
            return "Las dos contraseñas no coinciden.";
        }
        return null;
    }
}
