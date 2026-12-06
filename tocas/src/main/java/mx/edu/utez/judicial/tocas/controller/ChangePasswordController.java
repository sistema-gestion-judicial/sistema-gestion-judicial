package mx.edu.utez.judicial.tocas.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.tocas.api.BaseApiServlet;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.model.User;
import mx.edu.utez.judicial.tocas.service.PasswordHasher;

/**
 * /cambiar-contrasena: a magistrate whose account was created or reset with a generated password chooses their
 * own before using the screens. {@link mx.edu.utez.judicial.tocas.filter.AuthFilter} sends every screen here
 * until then.
 */
@WebServlet("/cambiar-contrasena")
public class ChangePasswordController extends BaseController {

    /** Session attribute present while the screen user still has a generated password. */
    public static final String SCREEN_FLAG = "tocasScreenMustChangePassword";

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
        String password = request.getParameter("password");
        String problem = problem(password, request.getParameter("confirmation"));
        if (problem != null) {
            request.setAttribute("error", problem);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, "change-password");
            return;
        }
        String salt = PasswordHasher.newSalt();
        TocasDaos.users().updatePassword(userId, PasswordHasher.hash(password, salt), salt, false);
        TocasDaos.audit().log(userId, "CAMBIAR_CONTRASENA", "users", userEmail);
        request.getSession().removeAttribute(SCREEN_FLAG);
        request.getSession().removeAttribute(BaseApiServlet.MUST_CHANGE_PASSWORD);
        redirect(request, response, user != null ? "/home" : "/admin");
    }

    /** What is wrong with the new password, in Spanish; null when it can be used (the same rule as the API). */
    static String problem(String password, String confirmation) {
        if (password == null || password.length() < 8 || password.chars().noneMatch(Character::isLetter)
                || password.chars().noneMatch(Character::isDigit)) {
            return "La contraseña debe tener 8 caracteres o más, con letras y números.";
        }
        if (!password.equals(confirmation)) {
            return "Las dos contraseñas no coinciden.";
        }
        return null;
    }
}
