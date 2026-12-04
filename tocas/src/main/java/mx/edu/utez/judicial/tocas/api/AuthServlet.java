package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain.Credentials;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.TocasException;
import mx.edu.utez.judicial.tocas.service.PasswordHasher;

/** POST /login, POST /logout, GET /me, POST /password under /api/v1/auth. */
@WebServlet("/api/v1/auth/*")
public class AuthServlet extends BaseApiServlet {
    private static final String DUMMY_SALT = PasswordHasher.newSalt();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        List<String> s = segments(req);
        String action = s.isEmpty() ? "" : s.get(0);
        switch (action) {
            case "login" -> login(req, resp);
            case "logout" -> {
                SessionUser u = currentUser(req);
                if (u != null) TocasDaos.audit().log(u.id(), "LOGOUT", "users", u.email());
                HttpSession session = req.getSession(false);
                if (session != null) session.invalidate();
                send(resp, 200, Map.of("loggedOut", true));
            }
            case "password" -> changePassword(req, resp);
            default -> throw notFound();
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        List<String> s = segments(req);
        if (s.size() == 1 && "me".equals(s.get(0))) {
            SessionUser u = currentUser(req);
            if (u == null) throw new TocasException(401, "INVALID_CREDENTIALS", "No hay sesión activa.");
            send(resp, 200, u);
            return;
        }
        throw notFound();
    }

    private void login(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, Object> b = body(req);
        String email = reqStr(b, "email").toLowerCase();
        String password = reqStr(b, "password");
        Optional<Credentials> found = TocasDaos.users().findCredentials(email);
        boolean ok = found.isPresent() && found.get().user().active()
            && PasswordHasher.matches(password, found.get().salt(), found.get().passwordHash());
        if (found.isEmpty()) PasswordHasher.hash(password, DUMMY_SALT);
        if (!ok) {
            TocasDaos.audit().log(found.map(c -> c.user().id()).orElse(null), "LOGIN_FALLIDO", "users", email);
            throw new TocasException(401, "INVALID_CREDENTIALS", "Correo o contraseña incorrectos.");
        }
        var user = found.get().user();
        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate();
        HttpSession session = req.getSession(true);
        session.setMaxInactiveInterval(3600);
        SessionUser su = new SessionUser(user.id(), user.email(), user.fullName(), user.role());
        session.setAttribute(SESSION_USER, su);
        boolean mustChange = TocasDaos.users().mustChangePassword(user.id());
        if (mustChange) session.setAttribute(MUST_CHANGE_PASSWORD, Boolean.TRUE);
        if ("MAGISTRADO".equals(user.role())) { // the same login also opens the magistrate screens
            mx.edu.utez.judicial.tocas.model.User screenUser = new mx.edu.utez.judicial.tocas.dao.UserDao().findById(user.id());
            if (screenUser != null) session.setAttribute("user", screenUser);
        }
        TocasDaos.audit().log(su.id(), "LOGIN", "users", su.email());
        Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("id", su.id());
        out.put("email", su.email());
        out.put("fullName", su.fullName());
        out.put("role", su.role());
        out.put("mustChangePassword", mustChange);
        send(resp, 200, out);
    }

    private void changePassword(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = currentUser(req);
        if (u == null) throw new TocasException(401, "INVALID_CREDENTIALS", "Inicie sesión para continuar.");
        Map<String, Object> b = body(req);
        Credentials cr = TocasDaos.users().findCredentials(u.email()).orElseThrow();
        if (!PasswordHasher.matches(reqStr(b, "currentPassword"), cr.salt(), cr.passwordHash())) {
            throw new TocasException(401, "INVALID_CREDENTIALS", "La contraseña actual es incorrecta.");
        }
        String next = reqStr(b, "newPassword");
        checkPassword(next);
        String salt = PasswordHasher.newSalt();
        TocasDaos.users().updatePassword(u.id(), PasswordHasher.hash(next, salt), salt, false);
        req.getSession().removeAttribute(MUST_CHANGE_PASSWORD);
        req.getSession().removeAttribute(mx.edu.utez.judicial.tocas.controller.ChangePasswordController.SCREEN_FLAG);
        TocasDaos.audit().log(u.id(), "CAMBIAR_CONTRASENA", "users", u.email());
        send(resp, 200, Map.of("changed", true));
    }
}
