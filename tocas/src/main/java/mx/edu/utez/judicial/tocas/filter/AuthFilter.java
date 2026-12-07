package mx.edu.utez.judicial.tocas.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.tocas.controller.ChangePasswordController;
import mx.edu.utez.judicial.tocas.model.Notification;
import mx.edu.utez.judicial.tocas.model.User;
import mx.edu.utez.judicial.tocas.service.NotificationService;

/**
 * Only logged-in users can reach the screens (except login and static files).
 * The /api/v1 servlets check their own roles / API key (and health and visual-config are public), so they pass through;
 * only the screens' autosave endpoint needs the screen session.
 */
public class AuthFilter implements Filter {
    /** Changes on every deploy so browsers fetch the new CSS/JS instead of a cached copy. */
    private static final String ASSET_VERSION = Long.toString(System.currentTimeMillis(), 36);
    private static final NotificationService NOTIFICATIONS = new NotificationService();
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

        request.setAttribute("assetV", ASSET_VERSION);
        request.setAttribute("themeCss", mx.edu.utez.judicial.tocas.service.ThemeService.css(request.getContextPath()));
        request.setAttribute("themeSvg", mx.edu.utez.judicial.tocas.service.ThemeService.svg());
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        response.setHeader("Pragma", "no-cache");

        if (path.startsWith("/api/v1/") && !AUTOSAVE.matcher(path).matches()) {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = request.getSession(false);
        boolean loggedIn = session != null && session.getAttribute("user") != null;
        if (!loggedIn && mx.edu.utez.judicial.tocas.controller.AdminScreenController.admin(request) != null) {
            // The Tocas administrator only has the administration screens (and a temporary password goes first)
            boolean mustChange = session.getAttribute(ChangePasswordController.SCREEN_FLAG) != null;
            boolean allowed = path.equals("/logout") || path.equals("/cambiar-contrasena")
                || (!mustChange && (path.equals("/admin") || path.equals("/login")));
            if (allowed) {
                chain.doFilter(req, res);
            } else {
                response.sendRedirect(request.getContextPath() + (mustChange ? "/cambiar-contrasena" : "/admin"));
            }
            return;
        }
        if (loggedIn && session.getAttribute(ChangePasswordController.SCREEN_FLAG) != null
                && !path.equals("/cambiar-contrasena") && !path.equals("/logout")) {
            response.sendRedirect(request.getContextPath() + "/cambiar-contrasena");
            return;
        }
        if (loggedIn && session.getAttribute("user") instanceof User user) {
            // Unread count for the top bar pill on every screen; never blocks the page
            try {
                List<Notification> all = NOTIFICATIONS.list(user, "all");
                long unread = all.stream().filter(n -> !n.isRead()).count();
                request.setAttribute("topbarUnread", (int) unread);
                request.setAttribute("topbarAll", all.size());
                request.setAttribute("topbarNotices", all.subList(0, Math.min(20, all.size())));
                String query = request.getQueryString();
                request.setAttribute("currentPath", query == null ? path : path + "?" + query);
            } catch (RuntimeException ignored) {
                // the pill falls back to "Sin nuevas"
            }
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
