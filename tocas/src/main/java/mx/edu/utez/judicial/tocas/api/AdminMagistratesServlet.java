package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.Domain.UserRow;
import mx.edu.utez.judicial.tocas.domain.TocasException;

/**
 * Role ADMIN_TOCAS. Magistrates under /api/v1/admin/magistrates:
 * GET | GET /{id} | POST (alta) | PUT /{id} (edición, active=false = baja) | DELETE /{id} (baja) | PUT /{id}/assign {salaId}
 */
@WebServlet("/api/v1/admin/magistrates/*")
public class AdminMagistratesServlet extends BaseApiServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.isEmpty()) {
            sendList(resp, TocasDaos.users().list(Domain.MAGISTRADO));
        } else {
            send(resp, 200, find(idOf(s.get(0))));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        send(resp, 201, createUser(body(req), Domain.MAGISTRADO, u));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.isEmpty() || s.size() > 2) throw notFound();
        int id = idOf(s.get(0));
        if (s.size() == 1) {
            send(resp, 200, updateUser(body(req), id, Domain.MAGISTRADO, u));
        } else if ("assign".equals(s.get(1))) {
            UserRow m = find(id);
            if (!m.active()) throw new TocasException(422, "INVALID_MAGISTRATE", "El magistrado está dado de baja.");
            Integer salaId = optInt(body(req), "salaId");
            if (salaId == null) throw invalid("salaId");
            TocasDaos.salas().findById(salaId).orElseThrow(() -> new TocasException(404, "SALA_NOT_FOUND", "La sala no existe."));
            TocasDaos.salas().setTitular(salaId, id);
            TocasDaos.audit().log(u.id(), "ASIGNAR_MAGISTRADO", "salas", "magistrado " + id + " → sala " + salaId);
            send(resp, 200, TocasDaos.salas().findById(salaId).orElseThrow());
        } else {
            throw notFound();
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.size() != 1) throw notFound();
        send(resp, 200, updateUser(Map.of("active", false), idOf(s.get(0)), Domain.MAGISTRADO, u));
    }

    private static UserRow find(int id) {
        UserRow m = TocasDaos.users().findById(id).orElseThrow(() -> new TocasException(404, "USER_NOT_FOUND", "Magistrado no encontrado."));
        if (!Domain.MAGISTRADO.equals(m.role())) throw new TocasException(404, "USER_NOT_FOUND", "Magistrado no encontrado.");
        return m;
    }
}
