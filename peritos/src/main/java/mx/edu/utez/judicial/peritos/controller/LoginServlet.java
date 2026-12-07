package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Duration;
import mx.edu.utez.judicial.peritos.config.AuthSettings;
import mx.edu.utez.judicial.peritos.filter.AuthFilter;
import mx.edu.utez.judicial.peritos.model.SignInResult;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.AuthService;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/auth/login.jsp";
    private static final String INACTIVE_MESSAGE = "Su cuenta está inactiva. Contacte al administrador del sistema.";

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(AuthFilter.SESSION_USER) != null) {
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }
        if (request.getParameter("logout") != null) {
            request.setAttribute("infoMessage", "Cerró sesión correctamente.");
        }
        if (request.getParameter("expired") != null) {
            request.setAttribute("infoMessage", "Su sesión se cerró por inactividad. Vuelva a iniciar sesión.");
        }
        if (request.getParameter("inactive") != null) {
            request.setAttribute("errorMessage", INACTIVE_MESSAGE);
        }
        show(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            showError(request, response, email, "Escriba su correo electrónico y su contraseña.");
            return;
        }
        SignInResult result = authService.signIn(email.trim(), password);
        switch (result.status()) {
            case SIGNED_IN -> startSession(request, response, result.user());
            case INVALID_CREDENTIALS ->
                showError(request, response, email, "El correo o la contraseña no son correctos.");
            case INACTIVE_ACCOUNT -> showError(request, response, email, INACTIVE_MESSAGE);
            case LOCKED -> showError(request, response, email, "Demasiados intentos fallidos. Intente de nuevo en "
                + result.lockedMinutes() + (result.lockedMinutes() == 1 ? " minuto." : " minutos."));
        }
    }

    private static void startSession(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException {
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval((int) Duration.ofMinutes(AuthSettings.SESSION_TIMEOUT_MINUTES).toSeconds());
        session.setAttribute(AuthFilter.SESSION_USER, user);
        response.sendRedirect(request.getContextPath() + "/home");
    }

    private static void showError(HttpServletRequest request, HttpServletResponse response, String email,
                                  String message) throws ServletException, IOException {
        request.setAttribute("errorMessage", message);
        request.setAttribute("email", email);
        show(request, response);
    }

    private static void show(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
