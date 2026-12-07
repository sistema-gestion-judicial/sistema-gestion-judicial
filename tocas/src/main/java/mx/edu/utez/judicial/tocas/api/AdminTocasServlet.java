package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.service.TocaAdminService;

import java.io.IOException;
import java.util.List;

/**
 * Role ADMIN_TOCAS. GET /api/v1/admin/tocas[?estado=&salaId=] | GET /{id}
 * and the workload per sala: GET /api/v1/admin/tocas/report (tocas por sala y magistrado).
 */
@WebServlet("/api/v1/admin/tocas/*")
public class AdminTocasServlet extends BaseApiServlet {
    private final TocaAdminService tocaAdminService = new TocaAdminService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.isEmpty()) {
            String estado = param(req, "estado");
            if (estado != null) oneOf(estado, "estado", "NUEVA", "PROXIMA", "CONCLUIDA");
            String sala = param(req, "salaId");
            sendList(resp, tocaAdminService.list(estado, sala == null ? null : idOf(sala)));
        } else if ("report".equals(s.get(0))) {
            send(resp, 200, tocaAdminService.workloadReport());
        } else {
            send(resp, 200, tocaAdminService.find(idOf(s.get(0))));
        }
    }
}
