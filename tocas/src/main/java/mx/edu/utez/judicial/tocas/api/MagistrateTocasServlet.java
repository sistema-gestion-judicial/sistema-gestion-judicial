package mx.edu.utez.judicial.tocas.api;

import mx.edu.utez.judicial.tocas.integration.ConclusionReporter;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.Domain.Toca;
import mx.edu.utez.judicial.tocas.domain.Domain.TocaDocument;
import mx.edu.utez.judicial.tocas.domain.Domain.TocaResolution;
import mx.edu.utez.judicial.tocas.domain.TocasException;

/**
 * Role MAGISTRADO. Under /api/v1/magistrate/tocas:
 * GET / | GET /{id} | GET /{id}/documents | GET,POST /{id}/ponencias |
 * GET,PUT /{id}/resolution | POST /{id}/resolution/finalize
 */
@WebServlet("/api/v1/magistrate/tocas/*")
public class MagistrateTocasServlet extends BaseApiServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.MAGISTRADO);
        List<String> s = segments(req);
        if (s.isEmpty()) {
            String estado = param(req, "estado");
            if (estado != null) oneOf(estado, "estado", "NUEVA", "PROXIMA", "CONCLUIDA");
            sendList(resp, TocasDaos.tocas().listByMagistrado(u.id(), estado));
            return;
        }
        Toca t = ownToca(u, idOf(s.get(0)));
        if (s.size() == 1) {
            send(resp, 200, t);
            return;
        }
        switch (s.get(1)) {
            case "documents" -> {
                String instance = param(req, "instance");
                if (instance != null) oneOf(instance, "instance", "PRIMERA_INSTANCIA", "SEGUNDA_INSTANCIA");
                List<TocaDocument> docs = TocasDaos.tocas().documents(t.id(), instance);
                Map<String, Object> grouped = new LinkedHashMap<>();
                grouped.put("primeraInstancia", docs.stream().filter(d -> "PRIMERA_INSTANCIA".equals(d.instancia())).toList());
                grouped.put("segundaInstancia", docs.stream().filter(d -> "SEGUNDA_INSTANCIA".equals(d.instancia())).toList());
                send(resp, 200, grouped);
            }
            case "ponencias" -> sendList(resp, TocasDaos.ponencias().listByToca(t.id()));
            case "resolution" -> send(resp, 200, resolutionView(t.id()));
            default -> throw notFound();
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.MAGISTRADO);
        List<String> s = segments(req);
        if (s.size() < 2) throw notFound();
        Toca t = ownToca(u, idOf(s.get(0)));
        if (s.size() == 2 && "ponencias".equals(s.get(1))) {
            Map<String, Object> b = body(req);
            if (t.estado().equals("CONCLUIDA")) {
                throw new TocasException(409, "TOCA_CONCLUDED", "La toca ya está concluida.");
            }
            send(resp, 201, TocasDaos.ponencias().create(t.id(), u.id(), optDate(b, "fechaPonencia"), reqStr(b, "anotacion")));
        } else if (s.size() == 3 && "resolution".equals(s.get(1)) && "finalize".equals(s.get(2))) {
            send(resp, 200, TocasDaos.resolutions().finalizeResolution(t.id(), u.id()));
            ConclusionReporter.reportSoon();
        } else {
            throw notFound();
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser u = requireRole(req, Domain.MAGISTRADO);
        List<String> s = segments(req);
        if (s.size() != 2 || !"resolution".equals(s.get(1))) throw notFound();
        Toca t = ownToca(u, idOf(s.get(0)));
        Map<String, Object> b = body(req);
        send(resp, 200, TocasDaos.resolutions().saveDraft(t.id(), u.id(), text(b, "resultando"), text(b, "considerando"),
            text(b, "puntosResolutivos")));
    }

    private static Toca ownToca(SessionUser u, int id) {
        Toca t = TocasDaos.tocas().findById(id).orElseThrow(() -> new TocasException(404, "TOCA_NOT_FOUND", "La toca no existe."));
        if (t.magistradoId() == null || t.magistradoId() != u.id()) {
            throw new TocasException(403, "FORBIDDEN", "La toca no está asignada a usted.");
        }
        return t;
    }

    private static Object resolutionView(int tocaId) {
        TocaResolution r = TocasDaos.resolutions().find(tocaId).orElse(null);
        if (r != null) return r;
        Map<String, Object> empty = new LinkedHashMap<>();
        empty.put("tocaId", tocaId);
        empty.put("resultando", "");
        empty.put("considerando", "");
        empty.put("puntosResolutivos", "");
        empty.put("estado", "BORRADOR");
        empty.put("fechaGuardado", null);
        return empty;
    }
}
