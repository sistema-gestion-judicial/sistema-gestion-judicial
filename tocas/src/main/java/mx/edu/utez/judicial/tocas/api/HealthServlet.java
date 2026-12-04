package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.db.TocasDaos;

/**
 * Lets the team, the other systems and the sidebar badge check that this application is deployed and which
 * persistence it is using ("persistence": MYSQL or RAM). With ?probe=1 it always answers 200 (used by the badge).
 */
@WebServlet("/api/v1/health")
public class HealthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        boolean mysql = Persistence.isMySql();
        String database = TocasDaos.configured()
            .map(db -> TocasDaos.isReady() && db.isReachable() ? "UP" : "DOWN")
            .orElse("NOT_CONFIGURED");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("system", "tocas");
        body.put("status", "DOWN".equals(database) ? "DEGRADED" : "UP");
        body.put("database", database);
        body.put("persistence", mysql ? "MYSQL" : "RAM");
        body.put("persistenceLabel", mysql ? "BD: MySQL" : "Modo Respaldo: RAM");

        boolean probe = request.getParameter("probe") != null;
        response.setStatus(!probe && "DOWN".equals(database) ? HttpServletResponse.SC_SERVICE_UNAVAILABLE : HttpServletResponse.SC_OK);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(ApiJson.write(body));
    }
}
