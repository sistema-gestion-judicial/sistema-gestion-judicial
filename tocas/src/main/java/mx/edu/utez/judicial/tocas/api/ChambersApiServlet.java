package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.judicial.tocas.service.AppealReceptionService;

import java.io.IOException;

/**
 * GET /api/v1/chambers?subjectMatter=Civil&caseFileNumber=DE-2026-12-00431&districtCode=CUA, with X-Api-Key
 * (TOCAS_API_KEY). Oficialía calls it in the pass to second instance. It answers a single sala: the forewarned one,
 * or the one with the fewest active tocas of the state (see AppealReceptionService); an empty list only when Tocas
 * has no sala at all. subjectMatter and districtCode are still accepted.
 */
@WebServlet("/api/v1/chambers")
public class ChambersApiServlet extends BaseApiServlet {
    private final AppealReceptionService receptionService = new AppealReceptionService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ServiceAccess.checkApiKey(req);
        sendList(resp, receptionService.chamberOffer(param(req, "caseFileNumber")));
    }
}
