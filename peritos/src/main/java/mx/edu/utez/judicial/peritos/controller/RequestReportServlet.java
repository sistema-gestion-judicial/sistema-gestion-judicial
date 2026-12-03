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
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.ExpertReport;
import mx.edu.utez.judicial.peritos.model.ReportEvidence;
import mx.edu.utez.judicial.peritos.model.RequestRow;
import mx.edu.utez.judicial.peritos.service.CaseFileService;
import mx.edu.utez.judicial.peritos.service.ExpertReportService;
import mx.edu.utez.judicial.peritos.service.ExpertRequestService;
import mx.edu.utez.judicial.peritos.service.ExpertService;

@WebServlet({"/requests/report", "/requests/report/evidence"})
public class RequestReportServlet extends HttpServlet {

    static final String NOT_SENT = "El perito todavía no envía el dictamen de esta solicitud.";

    private static final String VIEW = "/WEB-INF/views/requests/report.jsp";

    private final ExpertRequestService requestService = new ExpertRequestService();
    private final ExpertReportService reportService = new ExpertReportService();
    private final ExpertService expertService = new ExpertService();
    private final CaseFileService caseFileService = new CaseFileService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        RequestRow row;
        try {
            row = requestService.get(request.getParameter("folio"));
        } catch (NotFoundException e) {
            request.getSession().setAttribute("flashError", e.getMessage());
            response.sendRedirect(request.getContextPath() + "/requests");
            return;
        }
        long requestId = row.getRequest().getId();
        if (request.getServletPath().endsWith("/evidence")) {
            sendEvidence(request, response, requestId);
            return;
        }
        ExpertReport report = reportService.sentReport(requestId).orElse(null);
        if (report == null) {
            request.getSession().setAttribute("flashError", NOT_SENT);
            response.sendRedirect(request.getContextPath() + "/requests/detail?folio="
                + URLEncoder.encode(row.getRequest().getFolio(), StandardCharsets.UTF_8));
            return;
        }
        List<AssignmentRecord> history = requestService.history(requestId);
        request.setAttribute("row", row);
        request.setAttribute("report", report);
        request.setAttribute("expertName", expertName(report));
        request.setAttribute("lastAssignment", history.isEmpty() ? null : history.get(history.size() - 1));
        request.setAttribute("caseFile", caseFileService.caseFile(row.getRequest().getCaseFileNumber()).orElse(null));
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    private void sendEvidence(HttpServletRequest request, HttpServletResponse response, long requestId)
            throws IOException {
        try {
            ReportEvidence file = reportService.sentEvidence(requestId, Long.parseLong(request.getParameter("id")));
            PdfFiles.send(response, file.getStoredPath(), file.getFileName());
        } catch (NotFoundException | NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private String expertName(ExpertReport report) {
        try {
            return expertService.get(report.getExpertId()).getFullName();
        } catch (NotFoundException e) {
            return "";
        }
    }
}
