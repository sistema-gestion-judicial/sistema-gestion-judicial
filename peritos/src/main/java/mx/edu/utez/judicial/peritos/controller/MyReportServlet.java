package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.peritos.client.AudienciasClient;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.exception.ReportLockedException;
import mx.edu.utez.judicial.peritos.filter.AuthFilter;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.ExpertCase;
import mx.edu.utez.judicial.peritos.model.ExpertReport;
import mx.edu.utez.judicial.peritos.model.ReportForm;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.CaseFileService;
import mx.edu.utez.judicial.peritos.service.ExpertCaseService;
import mx.edu.utez.judicial.peritos.service.ExpertDocumentService;
import mx.edu.utez.judicial.peritos.service.ExpertReportService;
import mx.edu.utez.judicial.peritos.service.ExpertRequestService;

@WebServlet("/my-cases/report")
@MultipartConfig(maxFileSize = 60L * 1024 * 1024, maxRequestSize = 60L * 1024 * 1024)
public class MyReportServlet extends HttpServlet {

    public static final String FLASH_DRAFT_SAVED = "reportDraftSaved";

    private static final String VIEW = "/WEB-INF/views/my-cases/report.jsp";
    private static final String SENT_VIEW = "/WEB-INF/views/my-cases/report-sent.jsp";
    private static final String LIST = "/my-cases";

    private final ExpertCaseService caseService = new ExpertCaseService();
    private final ExpertReportService reportService = new ExpertReportService();
    private final CaseFileService caseFileService = new CaseFileService();
    private final ExpertRequestService requestService = new ExpertRequestService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ExpertCase item = caseOrRedirect(request, response);
        if (item == null) {
            return;
        }
        ExpertReport report = reportService.report(item).orElse(null);
        if (report != null && report.isLocked()) {
            User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
            List<AssignmentRecord> history = requestService.history(item.request().getId());
            request.setAttribute("item", item);
            request.setAttribute("report", report);
            request.setAttribute("expertName", user.getFullName());
            request.setAttribute("lastAssignment", history.isEmpty() ? null : history.get(history.size() - 1));
            request.setAttribute("caseFile",
                caseFileService.caseFile(item.request().getCaseFileNumber()).orElse(null));
            request.getRequestDispatcher(SENT_VIEW).forward(request, response);
            return;
        }
        if (item.isDelivered()) {
            response.sendRedirect(request.getContextPath() + LIST);
            return;
        }
        if (request.getSession().getAttribute(FLASH_DRAFT_SAVED) != null) {
            request.getSession().removeAttribute(FLASH_DRAFT_SAVED);
            request.setAttribute(FLASH_DRAFT_SAVED, true);
        }
        show(request, response, item, report, report == null ? new ReportForm() : ReportForm.of(report), Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ExpertCase item = caseOrRedirect(request, response);
        if (item == null) {
            return;
        }
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        boolean issue = "send".equals(request.getParameter("action"));
        ReportForm form = new ReportForm();
        form.setMethodology(request.getParameter("methodology"));
        form.setAnswers(request.getParameter("answers"));
        form.setConclusion(request.getParameter("conclusion"));

        List<ExpertReportService.Upload> uploads = List.of();
        Map<String, String> errors = new LinkedHashMap<>();
        try {
            uploads = readUploads(request);
        } catch (IllegalStateException e) {
            errors.put("evidence", ExpertDocumentService.TOO_LARGE);
        }
        errors.putAll(reportService.validate(form, uploads, issue));
        ExpertReport current = reportService.report(item).orElse(null);
        if (!errors.isEmpty()) {
            show(request, response, item, current, form, errors);
            return;
        }
        ExpertReport saved;
        try {
            saved = reportService.save(item, user.getExpertId(), form, uploads, issue, user.getFullName());
        } catch (ReportLockedException e) {
            request.getSession().setAttribute("flashError", e.getMessage());
            response.sendRedirect(request.getContextPath() + LIST);
            return;
        }
        if (issue && AudienciasClient.getInstance().sendReport(item.request(), saved)) {
            PeritosDaos.reports().markDelivered(item.request().getId(), "Recibido por audiencias", "audiencias");
        }
        String folio = URLEncoder.encode(item.request().getFolio(), StandardCharsets.UTF_8);
        if (issue) {
            request.getSession().setAttribute(ExpertFormServlet.FLASH_SUCCESS,
                "Se envió el dictamen de " + item.request().getFolio() + ".");
            response.sendRedirect(request.getContextPath() + "/my-cases/report?folio=" + folio);
        } else {
            request.getSession().setAttribute(FLASH_DRAFT_SAVED, true);
            response.sendRedirect(request.getContextPath() + "/my-cases/report?folio=" + folio);
        }
    }

    private ExpertCase caseOrRedirect(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        try {
            return caseService.get(user.getExpertId(), request.getParameter("folio"));
        } catch (NotFoundException e) {
            request.getSession().setAttribute("flashError", e.getMessage());
            response.sendRedirect(request.getContextPath() + LIST);
            return null;
        }
    }

    private static List<ExpertReportService.Upload> readUploads(HttpServletRequest request)
            throws IOException, ServletException {
        List<ExpertReportService.Upload> uploads = new ArrayList<>();
        for (Part part : request.getParts()) {
            if ("evidence".equals(part.getName()) && part.getSize() > 0) {
                try (InputStream content = part.getInputStream()) {
                    uploads.add(new ExpertReportService.Upload(part.getSubmittedFileName(),
                        content.readNBytes((int) ExpertDocumentService.MAX_BYTES + 1)));
                }
            }
        }
        return uploads;
    }

    private void show(HttpServletRequest request, HttpServletResponse response, ExpertCase item, ExpertReport report,
                      ReportForm form, Map<String, String> errors) throws ServletException, IOException {
        request.setAttribute("item", item);
        request.setAttribute("report", report);
        request.setAttribute("form", form);
        request.setAttribute("errors", errors);
        request.setAttribute("missingCount", ExpertReportService.missingCount(errors));
        request.setAttribute("maxText", ExpertReportService.MAX_TEXT);
        request.setAttribute("caseFile", caseFileService.caseFile(item.request().getCaseFileNumber()).orElse(null));
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
