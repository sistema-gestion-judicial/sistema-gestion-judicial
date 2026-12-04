package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import mx.edu.utez.judicial.peritos.client.AudienciasClient;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.filter.AuthFilter;
import mx.edu.utez.judicial.peritos.model.CaseFileDocument;
import mx.edu.utez.judicial.peritos.model.ExpertCase;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.CaseFileService;
import mx.edu.utez.judicial.peritos.service.ExpertCaseService;
import mx.edu.utez.judicial.peritos.service.ExpertRequestService;

@WebServlet({"/my-cases/case-file", "/my-cases/hearings", "/my-cases/viewer"})
public class MyCaseFilePageServlet extends HttpServlet {

    private static final String VIEWS = "/WEB-INF/views/my-cases/";

    private final ExpertCaseService caseService = new ExpertCaseService();
    private final ExpertRequestService requestService = new ExpertRequestService();
    private final CaseFileService caseFileService = new CaseFileService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        ExpertCase item;
        try {
            item = caseService.get(user.getExpertId(), request.getParameter("folio"));
        } catch (NotFoundException e) {
            request.getSession().setAttribute("flashError", e.getMessage());
            response.sendRedirect(request.getContextPath() + "/my-cases");
            return;
        }
        String folio = item.request().getFolio();
        String caseFileNumber = item.request().getCaseFileNumber();
        List<CaseFileDocument> documents = caseFileService.documents(caseFileNumber).stream()
            .filter(document -> document.getFolio().equals(folio))
            .toList();
        request.setAttribute("latest", requestService.get(folio));
        request.setAttribute("caseFile", caseFileService.caseFile(caseFileNumber).orElse(null));
        request.setAttribute("documents", documents);
        if (request.getServletPath().endsWith("/hearings")) {
            // Null when Audiencias is not configured or does not answer: the page then says so
            request.setAttribute("hearings",
                AudienciasClient.getInstance().hearings(caseFileNumber).orElse(null));
        }
        String view = request.getServletPath().substring("/my-cases/".length());
        if (view.equals("viewer")) {
            if (documents.isEmpty()) {
                request.getSession().setAttribute("flashError", "El expediente todavía no tiene documentos.");
                response.sendRedirect(request.getContextPath() + "/my-cases/case-file?folio="
                    + URLEncoder.encode(folio, StandardCharsets.UTF_8));
                return;
            }
            request.setAttribute("selected", selected(request, documents));
        }
        request.getRequestDispatcher(VIEWS + view + ".jsp").forward(request, response);
    }

    private static CaseFileDocument selected(HttpServletRequest request, List<CaseFileDocument> documents) {
        String wanted = request.getParameter("document");
        return documents.stream()
            .filter(document -> String.valueOf(document.getAnnex().getId()).equals(wanted))
            .findFirst()
            .orElse(documents.get(0));
    }
}
