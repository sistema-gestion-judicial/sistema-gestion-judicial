package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.regex.Pattern;

@WebServlet("/activar-cuenta")
public class ActivateAccountServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/auth/activar-cuenta.jsp";
    private static final Pattern STRONG_PASSWORD =
        Pattern.compile("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!._\\-*?])(?=\\S+$).{8,}$");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            Object err = session.getAttribute("activateError");
            Object mail = session.getAttribute("activateEmail");
            if (err != null) {
                req.setAttribute("error", err);
                session.removeAttribute("activateError");
            }
            if (mail != null) {
                req.setAttribute("email", mail);
                session.removeAttribute("activateEmail");
            }
        }
        req.getRequestDispatcher(VIEW).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String email = req.getParameter("email");
        String newPassword = req.getParameter("newPassword");
        String confirmPassword = req.getParameter("confirmPassword");

        if (email == null || email.isBlank() || newPassword == null || !STRONG_PASSWORD.matcher(newPassword).matches()) {
            redirectError(req, resp, email, "Verifica que el correo sea válido y la contraseña cumpla los requisitos.");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            redirectError(req, resp, email.trim(), "Las contraseñas no coinciden.");
            return;
        }

        // TODO: Cuando esté listo el DAO de registro de abogados, buscar el correo con status = 0,
        // guardar la contraseña y actualizar status = 1. Por ahora informa que requiere aprobación:
        redirectError(req, resp, email.trim(),
            "Este correo aún no ha sido aprobado por un administrador. Solicita tu alta antes de activar tu cuenta.");
    }

    private void redirectError(HttpServletRequest req, HttpServletResponse resp, String email, String message) throws IOException {
        HttpSession session = req.getSession(true);
        session.setAttribute("activateError", message);
        session.setAttribute("activateEmail", email);
        resp.sendRedirect(req.getContextPath() + "/activar-cuenta");
    }
}
