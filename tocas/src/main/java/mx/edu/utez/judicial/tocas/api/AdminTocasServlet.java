package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.ReportRow;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.Domain.Toca;
import mx.edu.utez.judicial.tocas.domain.Domain.UserRow;
import mx.edu.utez.judicial.tocas.domain.TocasException;

/**
 * Role ADMIN_TOCAS. GET /api/v1/admin/tocas[?estado=&salaId=] | GET /{id} | PUT /{id}/assignment {salaId, magistradoId}
 * and the Reporte a Oficialía: GET /api/v1/admin/tocas/report (tocas por sala y magistrado).
 */
@WebServlet("/api/v1/admin/tocas/*")
public class AdminTocasServlet extends BaseApiServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.isEmpty()) {
            String estado = param(req, "estado");
            if (estado != null) oneOf(estado, "estado", "NUEVA", "PROXIMA", "CONCLUIDA");
            String sala = param(req, "salaId");
            sendList(resp, TocasDaos.tocas().listAll(estado, sala == null ? null : idOf(sala)));
        } else if ("report".equals(s.get(0))) {
            report(resp);
        } else {
            send(resp, 200, find(idOf(s.get(0))));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.ADMIN_TOCAS);
        List<String> s = segments(req);
        if (s.size() != 2 || !"assignment".equals(s.get(1))) throw notFound();
        Toca t = find(idOf(s.get(0)));
        if ("CONCLUIDA".equals(t.estado())) throw new TocasException(409, "TOCA_CONCLUDED", "La toca ya está concluida.");
        Map<String, Object> b = body(req);
        Integer salaId = b.containsKey("salaId") ? optInt(b, "salaId") : Integer.valueOf(t.salaId());
        if (salaId == null) throw invalid("salaId");
        Sala sala = TocasDaos.salas().findById(salaId).orElseThrow(() -> new TocasException(404, "SALA_NOT_FOUND", "La sala no existe."));
        if (!sala.materia().equals(t.materia())) {
            throw new TocasException(422, "SUBJECT_MATTER_MISMATCH", "La materia de la sala no coincide con la de la toca.");
        }
        Integer magId = b.containsKey("magistradoId") ? optInt(b, "magistradoId") : sala.magistradoTitularId();
        if (magId != null) {
            UserRow m = TocasDaos.users().findById(magId).orElseThrow(() -> new TocasException(404, "USER_NOT_FOUND", "El magistrado no existe."));
            if (!Domain.MAGISTRADO.equals(m.role()) || !m.active()) {
                throw new TocasException(422, "INVALID_MAGISTRATE", "Debe asignar un magistrado activo.");
            }
        }
        TocasDaos.tocas().assign(t.id(), salaId, magId);
        TocasDaos.audit().log(u.id(), "ASIGNAR_TOCA", "tocas", t.folio() + " → sala " + salaId + ", magistrado " + magId);
        send(resp, 200, find(t.id()));
    }

    private void report(HttpServletResponse resp) throws IOException {
        List<ReportRow> rows = TocasDaos.tocas().report();
        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("total", rows.stream().mapToLong(ReportRow::total).sum());
        totals.put("nuevas", rows.stream().mapToLong(ReportRow::nuevas).sum());
        totals.put("proximas", rows.stream().mapToLong(ReportRow::proximas).sum());
        totals.put("concluidas", rows.stream().mapToLong(ReportRow::concluidas).sum());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("generatedAt", LocalDateTime.now().withNano(0));
        out.put("rows", rows);
        out.put("totals", totals);
        send(resp, 200, out);
    }

    private static Toca find(int id) {
        return TocasDaos.tocas().findById(id).orElseThrow(() -> new TocasException(404, "TOCA_NOT_FOUND", "La toca no existe."));
    }
}
