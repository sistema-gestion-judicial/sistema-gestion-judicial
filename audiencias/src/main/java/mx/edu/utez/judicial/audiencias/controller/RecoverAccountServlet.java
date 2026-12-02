package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.model.user.User;
import mx.edu.utez.judicial.audiencias.service.EmailSender;

@WebServlet("/recover")
public class RecoverAccountServlet extends HttpServlet {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long EXPIRATION_MS = 10 * 60 * 1000L; // 10 minutos

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/auth/recover-account.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = req.getParameter("email");
        boolean isResend = "true".equals(req.getParameter("resend"));

        if (email == null || email.isBlank()) {
            req.setAttribute("error", "Ingresa tu correo electrónico institucional.");
            req.getRequestDispatcher("/WEB-INF/views/auth/recover-account.jsp").forward(req, resp);
            return;
        }

        String normalizedEmail = email.trim();
        Optional<User> userOpt = HearingsDaos.userDao().findByEmail(normalizedEmail);

        if (userOpt.isEmpty() || !Boolean.TRUE.equals(userOpt.get().getStatus())) {
            req.setAttribute("email", normalizedEmail);
            req.setAttribute("error", "No existe una cuenta activa asociada a ese correo.");
            req.getRequestDispatcher("/WEB-INF/views/auth/recover-account.jsp").forward(req, resp);
            return;
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));

        // Envía el correo real con los 6 dígitos al usuario
        try {
            EmailSender.sendRecoveryCode(normalizedEmail, userOpt.get().getFullName(), code);
        } catch (Exception e) {
            e.printStackTrace();
            req.setAttribute("email", normalizedEmail);
            req.setAttribute("error", "No se pudo enviar el correo de verificación. Intenta más tarde.");
            req.getRequestDispatcher("/WEB-INF/views/auth/recover-account.jsp").forward(req, resp);
            return;
        }

        HttpSession session = req.getSession(true);
        session.setAttribute("recoveryEmail", normalizedEmail);
        session.setAttribute("recoveryCode", code);
        session.setAttribute("recoveryExpiresAt", System.currentTimeMillis() + EXPIRATION_MS);
        session.removeAttribute("recoveryVerified");

        if (isResend) {
            req.setAttribute("info", "Se ha enviado un nuevo código de 6 dígitos a tu correo.");
            req.getRequestDispatcher("/WEB-INF/views/auth/verify-code.jsp").forward(req, resp);
        } else {
            resp.sendRedirect(req.getContextPath() + "/verify-code");
        }
    }
}
