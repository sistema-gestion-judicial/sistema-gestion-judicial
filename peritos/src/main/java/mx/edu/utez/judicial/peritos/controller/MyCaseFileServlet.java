package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.filter.AuthFilter;
import mx.edu.utez.judicial.peritos.model.ExpertCase;
import mx.edu.utez.judicial.peritos.model.RequestAnnex;
import mx.edu.utez.judicial.peritos.model.ReportEvidence;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.ExpertCaseService;
import mx.edu.utez.judicial.peritos.service.ExpertReportService;

@WebServlet({"/my-cases/annex", "/my-cases/report/evidence"})
public class MyCaseFileServlet extends HttpServlet {

    private final ExpertCaseService caseService = new ExpertCaseService();
    private final ExpertReportService reportService = new ExpertReportService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        try {
            ExpertCase item = caseService.get(user.getExpertId(), request.getParameter("folio"));
            long id = Long.parseLong(request.getParameter("id"));
            if (request.getServletPath().endsWith("/annex")) {
                RequestAnnex annex = item.request().getAnnexes().stream()
                    .filter(candidate -> candidate.getId() == id)
                    .findFirst()
                    .orElseThrow(() -> new NotFoundException("El anexo que busca no existe."));
                PdfFiles.send(response, annex.getStoredPath(), annex.getFileName());
            } else {
                ReportEvidence file = reportService.evidence(item, id);
                PdfFiles.send(response, file.getStoredPath(), file.getFileName());
            }
        } catch (NotFoundException | NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }
}
