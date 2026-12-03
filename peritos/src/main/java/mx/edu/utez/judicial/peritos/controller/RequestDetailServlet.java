package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.RequestRow;
import mx.edu.utez.judicial.peritos.service.AssignmentService;
import mx.edu.utez.judicial.peritos.service.CaseFileService;
import mx.edu.utez.judicial.peritos.service.ExpertReportService;
import mx.edu.utez.judicial.peritos.service.ExpertRequestService;

@WebServlet("/requests/detail")
public class RequestDetailServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/requests/detail.jsp";

    private final ExpertRequestService requestService = new ExpertRequestService();
    private final AssignmentService assignmentService = new AssignmentService();
    private final CaseFileService caseFileService = new CaseFileService();
    private final ExpertReportService reportService = new ExpertReportService();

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
        long id = row.getRequest().getId();
        request.setAttribute("row", row);
        request.setAttribute("history", requestService.history(id));
        request.setAttribute("caseFile", caseFileService.caseFile(row.getRequest().getCaseFileNumber()).orElse(null));
        request.setAttribute("expertCases", row.getExpert() == null ? 0
            : assignmentService.activeCasesOf(row.getExpert().getId()));
        request.setAttribute("reportSent", reportService.sentReport(id).isPresent());
        request.setAttribute("candidates", assignmentService.candidateOptions(row.getRequest()));
        moveFlash(request, RequestAssignmentServlet.FLASH_ASSIGNMENT_ERROR);
        moveFlash(request, RequestAssignmentServlet.FLASH_ASSIGNED);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    private static void moveFlash(HttpServletRequest request, String name) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(name) != null) {
            request.setAttribute(name, session.getAttribute(name));
            session.removeAttribute(name);
        }
    }
}
