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
import mx.edu.utez.judicial.peritos.model.CaseFileDocument;
import mx.edu.utez.judicial.peritos.model.RequestRow;
import mx.edu.utez.judicial.peritos.service.CaseFileService;

@WebServlet({"/case-files/detail", "/case-files/hearings", "/case-files/viewer"})
public class CaseFilePageServlet extends HttpServlet {

    private static final String VIEWS = "/WEB-INF/views/case-files/";

    private final CaseFileService caseFileService = new CaseFileService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String number = request.getParameter("number");
        RequestRow latest;
        try {
            latest = caseFileService.latestRequest(number);
        } catch (NotFoundException e) {
            request.getSession().setAttribute("flashError", e.getMessage());
            response.sendRedirect(request.getContextPath() + "/case-files");
            return;
        }
        String caseFileNumber = latest.getRequest().getCaseFileNumber();
        List<CaseFileDocument> documents = caseFileService.documents(caseFileNumber);
        request.setAttribute("latest", latest);
        request.setAttribute("caseFile", caseFileService.caseFile(caseFileNumber).orElse(null));
        request.setAttribute("documents", documents);
        if (request.getServletPath().endsWith("/hearings")) {
            // Null when Audiencias is not configured or does not answer: the page then says so
            request.setAttribute("hearings",
                AudienciasClient.getInstance().hearings(caseFileNumber).orElse(null));
        }
        String view = request.getServletPath().substring("/case-files/".length());
        if (view.equals("viewer")) {
            CaseFileDocument selected = selectDocument(request, caseFileNumber, documents);
            if (selected == null) {
                request.getSession().setAttribute("flashError", "El expediente todavía no tiene documentos.");
                response.sendRedirect(request.getContextPath() + "/case-files/detail?number="
                    + URLEncoder.encode(caseFileNumber, StandardCharsets.UTF_8));
                return;
            }
            request.setAttribute("selected", selected);
        }
        request.getRequestDispatcher(VIEWS + view + ".jsp").forward(request, response);
    }

    private CaseFileDocument selectDocument(HttpServletRequest request, String caseFileNumber,
                                            List<CaseFileDocument> documents) {
        if (documents.isEmpty()) {
            return null;
        }
        try {
            return caseFileService.document(caseFileNumber, Long.parseLong(request.getParameter("document")));
        } catch (NumberFormatException | NotFoundException e) {
            return documents.get(0);
        }
    }
}
