package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.user.UserDao;
import mx.edu.utez.judicial.audiencias.model.user.User;
import mx.edu.utez.judicial.audiencias.security.PasswordHasher;

@WebServlet("/activar-cuenta")
public class ActivateAccountServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ActivateAccountServlet.class.getName());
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
        resp.setHeader("Cache-Control", "no-store");
        req.getRequestDispatcher(VIEW).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");

        String rawEmail = req.getParameter("email");
        String newPassword = req.getParameter("newPassword");
        String confirmPassword = req.getParameter("confirmPassword");

        if (rawEmail == null || rawEmail.isBlank()
            || newPassword == null
            || !STRONG_PASSWORD.matcher(newPassword).matches()
            || !PasswordHasher.isUsable(newPassword)) {
            redirectError(req, resp, rawEmail,
                "Verifica que el correo sea válido y la contraseña cumpla todos los requisitos.");
            return;
        }

        String email = rawEmail.trim().toLowerCase(Locale.ROOT);

        if (!newPassword.equals(confirmPassword)) {
            redirectError(req, resp, email, "Las contraseñas no coinciden.");
            return;
        }

        try {
            UserDao userDao = HearingsDaos.userDao();
            Optional<User> userOpt = userDao.findByEmail(email);

            if (userOpt.isEmpty()) {
                redirectError(req, resp, email,
                    "Este correo aún no ha sido aprobado por un administrador. Solicita tu alta antes de activar tu cuenta.");
                return;
            }

            User user = userOpt.get();
            boolean pendingActivation = user.isMustChangePassword() || !Boolean.TRUE.equals(user.getStatus());

            if (!pendingActivation) {
                redirectError(req, resp, email,
                    "Esta cuenta ya fue activada anteriormente. Inicia sesión o usa '¿Olvidó su contraseña?'.");
                return;
            }

            String hashedPassword = PasswordHasher.hash(newPassword);
            userDao.updatePassword(email, hashedPassword);
            if (!Boolean.TRUE.equals(user.getStatus())) {
                userDao.setStatus(user.getId(), true);
            }

            HttpSession session = req.getSession(true);
            session.setAttribute("activateSuccess", true);
            resp.sendRedirect(req.getContextPath() + "/login?activated=1");

        } catch (DataAccessException | IllegalStateException e) {
            LOG.log(Level.SEVERE, "Error al activar cuenta en MySQL", e);
            redirectError(req, resp, email, "No se pudo completar la activación. Inténtalo más tarde.");
        }
    }

    private void redirectError(HttpServletRequest req, HttpServletResponse resp, String email, String message)
        throws IOException {
        HttpSession session = req.getSession(true);
        session.setAttribute("activateError", message);
        session.setAttribute("activateEmail", email);
        resp.sendRedirect(req.getContextPath() + "/activar-cuenta");
    }
}
