package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.tocas.db.TocasDaos;

/**
 * GET /api/v1/chambers?subjectMatter=Civil&caseFileNumber=DE-2026-12-00431&districtCode=CUA, with X-Api-Key
 * (TOCAS_API_KEY). districtCode is the judicial district of the court, to put its salas and the nearest first.
 * Oficialía calls it in the pass to second instance to offer the salas; see {@link ChamberOptions}.
 * It answers a single sala: the forewarned one, or the one with the fewest active tocas of the state
 * ({@link ChamberOptions#leastLoaded}); an empty list only when Tocas has no sala at all.
 */
@WebServlet("/api/v1/chambers")
public class ChambersApiServlet extends BaseApiServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ServiceAccess.checkApiKey(req);
        // Automatic assignment: one sala, the one with the fewest active tocas in the state (or the forewarned one),
        // whatever the subject matter or the district; subjectMatter and districtCode are still accepted
        String caseFileNumber = param(req, "caseFileNumber");
        Integer forewarned = caseFileNumber == null ? null
            : TocasDaos.tocas().salaOfExpediente(caseFileNumber).orElse(null);
        sendList(resp, ChamberOptions.leastLoaded(TocasDaos.salas().list(), forewarned, TocasDaos.tocas().activeCountBySala()));
    }
}
