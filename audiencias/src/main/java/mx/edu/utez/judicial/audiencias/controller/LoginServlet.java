package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.model.user.Role;
import mx.edu.utez.judicial.audiencias.model.user.User;
import mx.edu.utez.judicial.audiencias.service.ServiceAuth;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/auth/login.jsp";

    private final ServiceAuth serviceAuth;

    public LoginServlet() {
        this(new ServiceAuth(HearingsDaos.userDao()));
    }

    public LoginServlet(ServiceAuth serviceAuth) {
        this.serviceAuth = serviceAuth;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        disableCache(resp);
        HttpSession session = req.getSession(false);

        if (session != null && session.getAttribute("user") instanceof User currentUser) {
            redirectByRole(req, resp, currentUser);
            return;
        }

        if (session != null) {
            Object flashError = session.getAttribute("loginError");
            Object flashEmail = session.getAttribute("loginEmail");
            if (flashError != null) {
                req.setAttribute("error", flashError);
                session.removeAttribute("loginError");
            }
            if (flashEmail != null) {
                req.setAttribute("email", flashEmail);
                session.removeAttribute("loginEmail");
            }
        }

        req.getRequestDispatcher(VIEW).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String email = req.getParameter("email");
        String password = req.getParameter("password");

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            redirectWithError(req, resp, email, "Introduzca su correo electrónico y contraseña.");
            return;
        }

        Optional<User> authenticated = serviceAuth.authenticate(email, password);
        if (authenticated.isEmpty()) {
            redirectWithError(req, resp, email.trim(), "Correo o contraseña incorrectos.");
            return;
        }

        User user = authenticated.get();

        HttpSession oldSession = req.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = req.getSession(true);
        session.setAttribute("user", user);

        redirectByRole(req, resp, user);
    }

    private void redirectByRole(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException {
        String contextPath = req.getContextPath();
        if (user.getRole() == Role.ADMINISTRATOR) {
            resp.sendRedirect(contextPath + "/mesas.jsp");
        } else {
            resp.sendRedirect(contextPath + "/inicioabogados.jsp");
        }
    }

    private void redirectWithError(HttpServletRequest req, HttpServletResponse resp, String email,
                                   String message) throws IOException {
        HttpSession session = req.getSession(true);
        session.setAttribute("loginError", message);
        session.setAttribute("loginEmail", email);
        resp.sendRedirect(req.getContextPath() + "/login");
    }

    private void disableCache(HttpServletResponse resp) {
        resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);
    }
}
