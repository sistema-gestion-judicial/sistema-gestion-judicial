package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;
import mx.edu.utez.judicial.peritos.model.Subject;
import mx.edu.utez.judicial.peritos.service.AssignmentService;
import mx.edu.utez.judicial.peritos.service.ExpertService;

@WebServlet("/experts")
public class ExpertListServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/experts/list.jsp";

    private final ExpertService expertService = new ExpertService();
    private final AssignmentService assignmentService = new AssignmentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String query = trimmed(request.getParameter("q"));
        String subject = trimmed(request.getParameter("subject"));
        String status = trimmed(request.getParameter("status"));
        Boolean active = "active".equals(status) ? Boolean.TRUE : "inactive".equals(status) ? Boolean.FALSE : null;

        request.setAttribute("page", expertService.search(query, subject, active, parsePage(request)));
        request.setAttribute("summary", expertService.summary());
        Map<Long, Integer> activeCases = assignmentService.activeCases();
        request.setAttribute("activeCases", activeCases);
        request.setAttribute("totalActiveCases", activeCases.values().stream().mapToInt(Integer::intValue).sum());
        request.setAttribute("subjectOptions", Subject.values());
        request.setAttribute("query", query);
        request.setAttribute("selectedSubject", subject);
        request.setAttribute("selectedStatus", active == null ? "" : status);
        request.setAttribute("filtered", !query.isEmpty() || !subject.isEmpty() || active != null);
        moveFlash(request, ExpertFormServlet.FLASH_REGISTERED);
        moveFlash(request, ExpertFormServlet.FLASH_TEMPORARY_PASSWORD);
        moveFlash(request, ExpertFormServlet.FLASH_UPDATED);
        moveFlash(request, ExpertStatusServlet.FLASH_STATUS_ERROR);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    private static void moveFlash(HttpServletRequest request, String name) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(name) != null) {
            request.setAttribute(name, session.getAttribute(name));
            session.removeAttribute(name);
        }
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
