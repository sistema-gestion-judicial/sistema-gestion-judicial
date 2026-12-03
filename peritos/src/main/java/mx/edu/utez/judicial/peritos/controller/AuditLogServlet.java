package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.service.AuditLogService;

@WebServlet("/audit-log")
public class AuditLogServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/audit-log/list.jsp";

    private final AuditLogService auditLogService = new AuditLogService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String query = trimmed(request.getParameter("q"));
        String actor = trimmed(request.getParameter("actor"));
        String action = trimmed(request.getParameter("action"));
        String period = trimmed(request.getParameter("period"));
        if (!AuditLogService.PERIOD_TODAY.equals(period) && !AuditLogService.PERIOD_WEEK.equals(period)) {
            period = "";
        }
        request.setAttribute("page", auditLogService.search(query, actor, action, period, parsePage(request)));
        request.setAttribute("total", auditLogService.total());
        request.setAttribute("today", auditLogService.count(AuditLogService.PERIOD_TODAY));
        request.setAttribute("week", auditLogService.count(AuditLogService.PERIOD_WEEK));
        request.setAttribute("actors", auditLogService.actors());
        request.setAttribute("actionOptions", AuditAction.values());
        request.setAttribute("query", query);
        request.setAttribute("selectedActor", actor);
        request.setAttribute("selectedAction", action);
        request.setAttribute("selectedPeriod", period);
        request.setAttribute("filtered", !query.isEmpty() || !actor.isEmpty() || !action.isEmpty() || !period.isEmpty());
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
