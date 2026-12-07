package mx.edu.utez.judicial.tocas.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.model.User;
import mx.edu.utez.judicial.tocas.service.AuthService;
import mx.edu.utez.judicial.tocas.service.BusinessException;
import mx.edu.utez.judicial.tocas.service.PasswordHasher;

import java.io.IOException;

/** Login screen (default, error and focus states are handled by the JSP/CSS). */
@WebServlet(urlPatterns = {"/login", "/logout"})
public class LoginController extends BaseController {
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        if (request.getServletPath().equals("/logout")) {
            logout(request, response);
            return;
        }
        if (currentUser(request) != null) {
            redirect(request, response, "/home");
            return;
        }
        if (AdminScreenController.admin(request) != null) {
            redirect(request, response, "/admin");
            return;
        }
        render(request, response, "login");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        if (request.getServletPath().equals("/logout")) {
            logout(request, response);
            return;
        }
        String email = stringParam(request, "email");
        Domain.SessionUser admin = adminLogin(email, request.getParameter("password"));
        if (admin != null) {
            openAdminSession(request, response, admin);
            return;
        }
        try {
            User user = authService.authenticate(email, request.getParameter("password"));
            HttpSession old = request.getSession(false);
            if (old != null) old.invalidate(); // avoid session fixation
            HttpSession session = request.getSession(true);
            session.setAttribute("user", user);
            if (Persistence.isMySql()) { // same session also opens the /api/v1/magistrate endpoints
                session.setAttribute("tocasUser", new Domain.SessionUser(user.getId(), user.getEmail(), user.getFullName(), Domain.MAGISTRADO));
            }
            session.setMaxInactiveInterval(30 * 60);
            if (Persistence.isMySql() && TocasDaos.users().mustChangePassword(user.getId())) {
                session.setAttribute(ChangePasswordController.SCREEN_FLAG, Boolean.TRUE);
                session.setAttribute(mx.edu.utez.judicial.tocas.api.BaseApiServlet.MUST_CHANGE_PASSWORD, Boolean.TRUE);
                redirect(request, response, "/cambiar-contrasena");
                return;
            }
            redirect(request, response, "/home");
        } catch (BusinessException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("email", email);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            render(request, response, "login");
        }
    }

    /**
     * One sign in for everybody: the account of the Tocas administrator (ADMIN_TOCAS) opens the administration
     * screens, a magistrate's account opens the magistrate screens. Null when the email is not an active admin's
     * or the password does not match (then the magistrate check answers, with the same generic message).
     */
    private static Domain.SessionUser adminLogin(String email, String password) {
        if (!Persistence.isMySql() || email == null || email.isBlank() || password == null || password.isEmpty()) return null;
        try {
            var found = TocasDaos.users().findCredentials(email.trim().toLowerCase());
            if (found.isEmpty()) return null;
            var c = found.get();
            if (!Domain.ADMIN_TOCAS.equals(c.user().role()) || !c.user().active()) return null;
            if (!PasswordHasher.matches(password, c.salt(), c.passwordHash())) return null;
            return new Domain.SessionUser(c.user().id(), c.user().email(), c.user().fullName(), c.user().role());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Same session the /api/v1/admin endpoints read (tocasUser); no magistrate "user", so the magistrate screens stay closed. */
    private void openAdminSession(HttpServletRequest request, HttpServletResponse response, Domain.SessionUser admin) throws IOException {
        HttpSession old = request.getSession(false);
        if (old != null) old.invalidate(); // avoid session fixation
        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval(30 * 60);
        session.setAttribute(AdminScreenController.SESSION_USER, admin);
        TocasDaos.audit().log(admin.id(), "LOGIN", "users", admin.email());
        if (TocasDaos.users().mustChangePassword(admin.id())) {
            session.setAttribute(ChangePasswordController.SCREEN_FLAG, Boolean.TRUE);
            session.setAttribute(mx.edu.utez.judicial.tocas.api.BaseApiServlet.MUST_CHANGE_PASSWORD, Boolean.TRUE);
            redirect(request, response, "/cambiar-contrasena");
            return;
        }
        redirect(request, response, "/admin");
    }

    private void logout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        redirect(request, response, "/login");
    }
}
