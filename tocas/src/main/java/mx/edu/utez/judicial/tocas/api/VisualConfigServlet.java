package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.Domain.VisualConfig;

/** GET /api/v1/visual-config (public, so the login can be themed) and PUT (role ADMINISTRADOR). */
@WebServlet("/api/v1/visual-config")
public class VisualConfigServlet extends BaseApiServlet {
    private static final Pattern COLOR = Pattern.compile("^#[0-9a-fA-F]{6}$");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        send(resp, 200, TocasDaos.visualConfig().get());
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMINISTRADOR);
        Map<String, Object> b = body(req);
        VisualConfig cur = TocasDaos.visualConfig().get();
        String logo = b.containsKey("logoUrl") ? optStr(b, "logoUrl") : cur.logoUrl();
        if (logo != null && logo.length() > 500) throw invalid("logoUrl");
        VisualConfig next = new VisualConfig(logo,
            color(b, "colorPrincipal", cur.colorPrincipal()), color(b, "colorSecundario", cur.colorSecundario()),
            color(b, "colorFondo", cur.colorFondo()), color(b, "colorNueva", cur.colorNueva()),
            color(b, "colorProxima", cur.colorProxima()), color(b, "colorConcluida", cur.colorConcluida()));
        TocasDaos.visualConfig().update(next);
        TocasDaos.audit().log(u.id(), "ACTUALIZAR_CONFIG_VISUAL", "visual_config", "Configuración visual institucional actualizada");
        send(resp, 200, TocasDaos.visualConfig().get());
    }

    private static String color(Map<String, Object> b, String key, String current) {
        if (!b.containsKey(key)) return current;
        String v = reqStr(b, key);
        if (!COLOR.matcher(v).matches()) {
            throw new mx.edu.utez.judicial.tocas.domain.TocasException(400, "VALIDATION_ERROR", "El campo '" + key + "' debe ser un color #RRGGBB.");
        }
        return v.toUpperCase();
    }
}
