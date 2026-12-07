package mx.edu.utez.judicial.tocas.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.tocas.api.BaseApiServlet;
import mx.edu.utez.judicial.tocas.model.User;
import mx.edu.utez.judicial.tocas.service.AuthService;
import mx.edu.utez.judicial.tocas.service.BusinessException;

/**
 * /cambiar-contrasena: a magistrate whose account was created or reset with a generated password chooses their
 * own before using the screens. {@link mx.edu.utez.judicial.tocas.filter.AuthFilter} sends every screen here
 * until then.
 */
@WebServlet("/cambiar-contrasena")
public class ChangePasswordController extends BaseController {

    /** Session attribute present while the screen user still has a generated password. */
    public static final String SCREEN_FLAG = "tocasScreenMustChangePassword";

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        render(request, response, "change-password");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        User user = currentUser(request);
        mx.edu.utez.judicial.tocas.domain.Domain.SessionUser admin = user == null ? AdminScreenController.admin(request) : null;
        if (user == null && admin == null) {
            redirect(request, response, "/login");
            return;
        }
        int userId = user != null ? user.getId() : admin.id();
        String userEmail = user != null ? user.getEmail() : admin.email();
        try {
            authService.changePassword(userId, userEmail, request.getParameter("password"), request.getParameter("confirmation"));
        } catch (BusinessException e) {
            request.setAttribute("error", e.getMessage());
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, "change-password");
            return;
        }
        request.getSession().removeAttribute(SCREEN_FLAG);
        request.getSession().removeAttribute(BaseApiServlet.MUST_CHANGE_PASSWORD);
        redirect(request, response, user != null ? "/home" : "/admin");
    }
}
