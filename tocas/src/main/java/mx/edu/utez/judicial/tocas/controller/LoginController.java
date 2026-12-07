package mx.edu.utez.judicial.tocas.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.model.User;
import mx.edu.utez.judicial.tocas.service.AuthService;
import mx.edu.utez.judicial.tocas.service.BusinessException;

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
        Domain.SessionUser admin = authService.authenticateAdmin(email, request.getParameter("password"));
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
            if (authService.mustChangePassword(user.getId())) {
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

    /** Same session the /api/v1/admin endpoints read (tocasUser); no magistrate "user", so the magistrate screens stay closed. */
    private void openAdminSession(HttpServletRequest request, HttpServletResponse response, Domain.SessionUser admin) throws IOException {
        HttpSession old = request.getSession(false);
        if (old != null) old.invalidate(); // avoid session fixation
        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval(30 * 60);
        session.setAttribute(AdminScreenController.SESSION_USER, admin);
        if (authService.mustChangePassword(admin.id())) {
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
