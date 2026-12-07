package mx.edu.utez.judicial.peritos.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.AuthService;
import mx.edu.utez.judicial.peritos.util.CurrentActor;
import mx.edu.utez.judicial.peritos.util.SessionCookie;

@WebFilter("/*")
public class AuthFilter extends HttpFilter {

    public static final String SESSION_USER = "currentUser";

    private final AuthService authService = new AuthService();

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        String path = resolvedPath(request);
        if (RouteRules.isPublic(path)) {
            chain.doFilter(request, response);
            return;
        }
        User user = signedInUser(request);
        if (user == null) {
            sendToLogin(request, response);
            return;
        }
        if (!authService.isActive(user.getId())) {
            request.getSession().invalidate();
            SessionCookie.clear(request, response);
            response.sendRedirect(request.getContextPath() + "/login?inactive");
            return;
        }
        response.setHeader("Cache-Control", "no-store");
        if (user.isMustChangePassword() && !RouteRules.isOpenWithTemporaryPassword(path)) {
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }
        if (!RouteRules.canAccess(path, user.getRole())) {
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }
        CurrentActor.set(user.getFullName());
        try {
            chain.doFilter(request, response);
        } finally {
            CurrentActor.clear();
        }
    }

    private static void sendToLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        boolean sessionExpired = request.getRequestedSessionId() != null && !request.isRequestedSessionIdValid();
        if (sessionExpired) {
            SessionCookie.clear(request, response);
        }
        response.sendRedirect(request.getContextPath() + (sessionExpired ? "/login?expired" : "/login"));
    }

    private static User signedInUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (User) session.getAttribute(SESSION_USER);
    }

    private static String resolvedPath(HttpServletRequest request) {
        String pathInfo = request.getPathInfo();
        return pathInfo == null ? request.getServletPath() : request.getServletPath() + pathInfo;
    }
}
