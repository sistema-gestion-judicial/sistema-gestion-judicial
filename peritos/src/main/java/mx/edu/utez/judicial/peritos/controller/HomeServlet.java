package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import mx.edu.utez.judicial.peritos.filter.AuthFilter;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.AuditLogService;
import mx.edu.utez.judicial.peritos.service.ExpertRequestService;
import mx.edu.utez.judicial.peritos.service.ExpertService;

@WebServlet({"", "/home"})
public class HomeServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/home/home.jsp";
    private static final String EXPERT_VIEW = "/WEB-INF/views/home/expert-home.jsp";
    private static final int RECENT_ACTIVITY = 3;
    private static final int RECENT_REQUESTS = 3;

    private final ExpertService expertService = new ExpertService();
    private final AuditLogService auditLogService = new AuditLogService();
    private final ExpertRequestService requestService = new ExpertRequestService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        if (user.isExpert()) {
            request.getRequestDispatcher(EXPERT_VIEW).forward(request, response);
            return;
        }
        request.setAttribute("summary", expertService.summary());
        request.setAttribute("recentActivity", auditLogService.recent(RECENT_ACTIVITY));
        request.setAttribute("requestSummary", requestService.summary());
        request.setAttribute("recentRequests", requestService.recent(RECENT_REQUESTS));
        request.setAttribute("nextHearing", requestService.nextHearing(LocalDateTime.now()).orElse(null));
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
