package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.Subject;
import mx.edu.utez.judicial.peritos.service.CaseFileService;

@WebServlet("/case-files")
public class CaseFileListServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/case-files/list.jsp";

    private final CaseFileService caseFileService = new CaseFileService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String query = trimmed(request.getParameter("q"));
        String subject = trimmed(request.getParameter("subject"));
        String status = trimmed(request.getParameter("status"));
        request.setAttribute("page", caseFileService.search(query, subject, status, parsePage(request)));
        request.setAttribute("summary", caseFileService.summary());
        request.setAttribute("subjectOptions", Subject.values());
        request.setAttribute("statusOptions", RequestStatus.values());
        request.setAttribute("query", query);
        request.setAttribute("selectedSubject", subject);
        request.setAttribute("selectedStatus", status);
        request.setAttribute("filtered", !query.isEmpty() || !subject.isEmpty() || !status.isEmpty());
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    private static String trimmed(String value) {
        return value == null ? "" : value.trim();
    }

    private static int parsePage(HttpServletRequest request) {
        try {
            return Integer.parseInt(request.getParameter("page"));
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
