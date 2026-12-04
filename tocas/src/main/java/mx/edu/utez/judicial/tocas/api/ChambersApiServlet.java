package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.tocas.db.TocasDaos;

/**
 * GET /api/v1/chambers?subjectMatter=Civil&caseFileNumber=DE-2026-12-00431&districtCode=CUA, with X-Api-Key
 * (TOCAS_API_KEY). districtCode is the judicial district of the court, to put its salas and the nearest first.
 * Oficialía calls it in the pass to second instance to offer the salas; see {@link ChamberOptions}.
 * A subject matter that second instance does not hear answers an empty list.
 */
@WebServlet("/api/v1/chambers")
public class ChambersApiServlet extends BaseApiServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ServiceAccess.checkApiKey(req);
        String materia = ServiceAccess.materiaOrNull(param(req, "subjectMatter"));
        String caseFileNumber = param(req, "caseFileNumber");
        Integer forewarned = caseFileNumber == null ? null
            : TocasDaos.tocas().salaOfExpediente(caseFileNumber).orElse(null);
        if (materia == null && forewarned == null) {
            sendList(resp, List.of());
            return;
        }
        String distrito = param(req, "districtCode");
        distrito = distrito == null || distrito.isBlank() ? null : distrito.trim().toUpperCase();
        sendList(resp, ChamberOptions.of(TocasDaos.salas().list(), materia, forewarned, distrito,
            distrito == null ? Map.of() : TocasDaos.salas().distancesFrom(distrito)));
    }
}
