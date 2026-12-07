package mx.edu.utez.judicial.tocas.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.tocas.controller.ChangePasswordController;

/**
 * Only logged-in users can reach the screens (except login and static files).
 * The /api/v1 servlets check their own roles / API key (and health and visual-config are public), so they pass through;
 * only the screens' autosave endpoint needs the screen session.
 */
public class AuthFilter implements Filter {
    private static final Pattern AUTOSAVE = Pattern.compile("^/api/v1/appeals/\\d+/resolution/autosave$");

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = request.getRequestURI().substring(request.getContextPath().length());

        boolean isStatic = path.startsWith("/assets/") || path.startsWith("/webjars/");
        if (isStatic) {
            chain.doFilter(req, res);
            return;
        }

        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        response.setHeader("Pragma", "no-cache");

        if (path.startsWith("/api/v1/") && !AUTOSAVE.matcher(path).matches()) {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = request.getSession(false);
        boolean loggedIn = session != null && session.getAttribute("user") != null;
        if (loggedIn && session.getAttribute(ChangePasswordController.SCREEN_FLAG) != null
                && !path.equals("/cambiar-contrasena") && !path.equals("/logout")) {
            response.sendRedirect(request.getContextPath() + "/cambiar-contrasena");
            return;
        }
        if (loggedIn || path.equals("/login") || path.equals("/admin")) {
            chain.doFilter(req, res);
            return;
        }
        if (path.startsWith("/api/")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"ok\":false,\"message\":\"Su sesión expiró. Inicie sesión de nuevo.\"}");
            return;
        }
        response.sendRedirect(request.getContextPath() + "/login");
    }
}
