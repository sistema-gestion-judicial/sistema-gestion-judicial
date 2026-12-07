package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.service.MagistrateService;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Role ADMIN_TOCAS. Magistrates under /api/v1/admin/magistrates:
 * GET | GET /{id} | POST (alta) | PUT /{id} (edición, active=false = baja) | DELETE /{id} (baja) | PUT /{id}/assign {salaId}
 */
@WebServlet("/api/v1/admin/magistrates/*")
public class AdminMagistratesServlet extends BaseApiServlet {
    private final MagistrateService magistrateService = new MagistrateService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.isEmpty()) {
            sendList(resp, magistrateService.list());
        } else {
            send(resp, 200, magistrateService.find(idOf(s.get(0))));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        Map<String, Object> b = body(req);
        send(resp, 201, magistrateService.register(u, email(b, "email"), reqStr(b, "fullName"), optStr(b, "password")));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.isEmpty() || s.size() > 2) throw notFound();
        int id = idOf(s.get(0));
        Map<String, Object> b = body(req);
        if (s.size() == 1) {
            String email = b.containsKey("email") ? email(b, "email") : null;
            String name = b.containsKey("fullName") ? reqStr(b, "fullName") : null;
            Boolean active = b.containsKey("active") ? optBool(b, "active", true) : null;
            send(resp, 200, magistrateService.update(u, id, email, name, active));
        } else if ("assign".equals(s.get(1))) {
            Integer salaId = optInt(b, "salaId");
            if (salaId == null) throw invalid("salaId");
            send(resp, 200, magistrateService.assignToSala(u, id, salaId));
        } else {
            throw notFound();
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.size() != 1) throw notFound();
        send(resp, 200, magistrateService.deactivate(u, idOf(s.get(0))));
    }
}
