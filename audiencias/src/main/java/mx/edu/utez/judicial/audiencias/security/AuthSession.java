package mx.edu.utez.judicial.audiencias.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.model.user.Role;
import mx.edu.utez.judicial.audiencias.model.user.User;

/** The only place that knows how the logged-in user is stored in the session. */
public final class AuthSession {

    /** Also readable from JSP as ${sessionScope.authUser}. */
    public static final String USER_ATTRIBUTE = "authUser";

    /** Present while the user signed in with a temporary password and has not chosen their own yet. */
    public static final String MUST_CHANGE_PASSWORD = "mustChangePassword";

    /** The page where a user with a temporary password chooses their own. */
    public static final String CHANGE_PASSWORD_PATH = "/cambiar-contrasena";

    private static final int IDLE_TIMEOUT_SECONDS = 30 * 60;

    private AuthSession() {
    }

    /** Call after the old session was invalidated, so the new session gets a new id. */
    public static void start(HttpServletRequest request, User user) {
        HttpSession session = request.getSession(true);
        session.setAttribute(USER_ATTRIBUTE,
            new SessionUser(user.getId(), user.getFullName(), user.getRole()));
        if (user.isMustChangePassword()) {
            session.setAttribute(MUST_CHANGE_PASSWORD, Boolean.TRUE);
        }
        session.setMaxInactiveInterval(IDLE_TIMEOUT_SECONDS);
    }

    public static Optional<SessionUser> current(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(USER_ATTRIBUTE) instanceof SessionUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    public static boolean mustChangePassword(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(MUST_CHANGE_PASSWORD) != null;
    }

    /** Where each role lands after logging in, relative to the context path. */
    public static String homePath(Role role) {
        return role == Role.ADMINISTRATOR ? "/mesas" : "/inicioabogados.jsp";
    }
}
