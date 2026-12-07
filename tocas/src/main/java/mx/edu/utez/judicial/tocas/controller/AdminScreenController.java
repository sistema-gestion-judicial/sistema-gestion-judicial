package mx.edu.utez.judicial.tocas.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.tocas.api.BaseApiServlet;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.service.BusinessException;
import mx.edu.utez.judicial.tocas.service.AuditService;
import mx.edu.utez.judicial.tocas.service.ThemeService;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * /admin: the screens of the administrator of Tocas (ADMIN_TOCAS), opened by the shared /login. The page works
 * through the /api/v1/admin endpoints, which check the role themselves. GET /admin?audit gives the general audit log.
 * <p>
 * Apariencia tab (institutional colors): GET /admin?appearance gives the colors in use, POST /admin (JSON) saves them.
 * Allowed to the Tocas administrator and the system administrator; the change goes to the audit log.
 */
@WebServlet("/admin")
public class AdminScreenController extends BaseController {
    /** Session attribute of the admin screen's sign in (BaseApiServlet.SESSION_USER). */
    static final String SESSION_USER = "tocasUser";

    private final AuditService auditService = new AuditService();

    /** The signed in Tocas administrator, or null. */
    public static SessionUser admin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object u = session == null ? null : session.getAttribute(SESSION_USER);
        return u instanceof SessionUser su && Domain.ADMIN_TOCAS.equals(su.role()) ? su : null;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        if (request.getParameter("appearance") != null) {
            json(response, 200, ThemeService.asMap(ThemeService.current()));
            return;
        }
        SessionUser admin = admin(request);
        if (request.getParameter("audit") != null) { // Bitácora general (read only)
            if (admin == null) {
                json(response, 401, error("Inicie sesión para continuar."));
                return;
            }
            json(response, 200, Map.of("data", auditService.generalLog()));
            return;
        }
        if (admin == null) {
            HttpSession session = request.getSession(false);
            redirect(request, response, session != null && session.getAttribute("user") != null ? "/home" : "/login");
            return;
        }
        request.setAttribute("adminName", admin.fullName()); // JSP EL does not read record accessors
        render(request, response, "admin");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        Object u = session == null ? null : session.getAttribute(SESSION_USER);
        if (!(u instanceof SessionUser admin)) {
            json(response, 401, error("Inicie sesión para continuar."));
            return;
        }
        if (session.getAttribute(BaseApiServlet.MUST_CHANGE_PASSWORD) != null) {
            json(response, 403, error("Su contraseña es temporal. Cámbiela para continuar."));
            return;
        }
        if (!Domain.ADMIN_TOCAS.equals(admin.role()) && !Domain.ADMINISTRADOR.equals(admin.role())) {
            json(response, 403, error("Su rol no tiene permiso para cambiar la apariencia."));
            return;
        }
        String type = request.getContentType();
        if (type == null || !type.toLowerCase().startsWith("application/json")) {
            json(response, 415, error("Envíe los colores en JSON."));
            return;
        }
        try {
            Map<String, String> colors = new LinkedHashMap<>();
            ApiJson.MAPPER.readTree(request.getInputStream()).properties()
                .forEach(e -> colors.put(e.getKey(), e.getValue().isString() ? e.getValue().asString() : null));
            Map<String, String> saved = ThemeService.asMap(ThemeService.save(colors));
            if (Persistence.isMySql()) {
                auditService.log(admin.id(), "ACTUALIZAR_CONFIG_VISUAL", "visual_config", "Colores institucionales: " + saved);
            }
            json(response, 200, saved);
        } catch (BusinessException e) {
            json(response, 400, error(e.getMessage()));
        } catch (RuntimeException e) {
            json(response, 400, error("No se pudieron leer los colores."));
        }
    }

    private static Map<String, Object> error(String message) {
        return Map.of("error", Map.of("message", message));
    }

    private static void json(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(ApiJson.MAPPER.writeValueAsString(body));
    }
}
