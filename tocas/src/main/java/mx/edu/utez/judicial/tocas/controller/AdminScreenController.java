package mx.edu.utez.judicial.tocas.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.tocas.api.BaseApiServlet;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.service.BusinessException;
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
            json(response, 200, Map.of("data", generalAudit()));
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
                TocasDaos.audit().log(admin.id(), "ACTUALIZAR_CONFIG_VISUAL", "visual_config", "Colores institucionales: " + saved);
            }
            json(response, 200, saved);
        } catch (BusinessException e) {
            json(response, 400, error(e.getMessage()));
        } catch (RuntimeException e) {
            json(response, 400, error("No se pudieron leer los colores."));
        }
    }

    /**
     * Bitácora general: the system log (accounts, salas, receptions, configuration) together with the trail of
     * every toca (hearings, calendar changes, resolutions, closings), newest first.
     */
    private static java.util.List<Map<String, Object>> generalAudit() {
        java.util.List<Map<String, Object>> all = new java.util.ArrayList<>();
        java.util.regex.Pattern folio = java.util.regex.Pattern.compile("T-\\d{6}/\\d{4}");
        for (Domain.AuditRow a : TocasDaos.audit().list(null, null, null, 1000, 0)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("fechaHora", a.fechaHora() == null ? null : a.fechaHora().toString());
            m.put("userEmail", a.userEmail());
            m.put("accion", a.accion());
            m.put("entidad", a.entidad());
            java.util.regex.Matcher f = folio.matcher(a.detalle() == null ? "" : a.detalle());
            m.put("toca", f.find() ? f.group() : null);
            m.put("detalle", a.detalle());
            all.add(m);
        }
        try {
            all.addAll(mx.edu.utez.judicial.tocas.dao.jdbc.JdbcLegacyStore.appealAuditAll(1000));
        } catch (RuntimeException e) {
            // the toca trail is optional here: the system log is still shown
        }
        all.sort((x, y) -> String.valueOf(y.get("fechaHora")).compareTo(String.valueOf(x.get("fechaHora"))));
        return all.size() > 1500 ? all.subList(0, 1500) : all;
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
