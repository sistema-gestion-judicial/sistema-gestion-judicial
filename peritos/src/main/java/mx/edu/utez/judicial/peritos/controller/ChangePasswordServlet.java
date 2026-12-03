package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;
import mx.edu.utez.judicial.peritos.filter.AuthFilter;
import mx.edu.utez.judicial.peritos.model.PasswordChangeForm;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.AuthService;

@WebServlet("/password/change")
public class ChangePasswordServlet extends HttpServlet {

    public static final String FLASH_ERRORS = "passwordErrors";

    private final AuthService authService = new AuthService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute(AuthFilter.SESSION_USER);
        PasswordChangeForm form = new PasswordChangeForm(request.getParameter("currentPassword"),
            request.getParameter("newPassword"), request.getParameter("confirmation"));
        Map<String, String> errors = authService.changePassword(user, form);
        if (errors.isEmpty()) {
            session.setAttribute(AuthFilter.SESSION_USER, user.withPasswordChanged());
            session.setAttribute(ExpertFormServlet.FLASH_SUCCESS, "Su contraseña se actualizó.");
        } else {
            session.setAttribute(FLASH_ERRORS, errors);
        }
        response.sendRedirect(request.getContextPath() + returnPath(request.getParameter("returnTo")));
    }

    static String returnPath(String returnTo) {
        boolean local = returnTo != null && returnTo.startsWith("/") && !returnTo.startsWith("//")
            && !returnTo.contains("\\") && !returnTo.contains("..");
        return local ? returnTo : "/home";
    }
}
