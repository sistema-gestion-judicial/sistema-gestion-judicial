package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import mx.edu.utez.judicial.peritos.filter.AuthFilter;
import mx.edu.utez.judicial.peritos.model.ExpertCase;
import mx.edu.utez.judicial.peritos.model.ExpertNotice;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.AuditLogService;
import mx.edu.utez.judicial.peritos.service.ExpertCaseService;
import mx.edu.utez.judicial.peritos.service.ExpertNoticeService;
import mx.edu.utez.judicial.peritos.service.ExpertRequestService;
import mx.edu.utez.judicial.peritos.service.ExpertService;

@WebServlet({"", "/home"})
public class HomeServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/home/home.jsp";
    private static final int RECENT_NOTICES = 4;
    private static final String EXPERT_VIEW = "/WEB-INF/views/home/expert-home.jsp";
    private static final int RECENT_ACTIVITY = 3;
    private static final int RECENT_REQUESTS = 3;

    private final ExpertService expertService = new ExpertService();
    private final ExpertCaseService expertCaseService = new ExpertCaseService();
    private final ExpertNoticeService expertNoticeService = new ExpertNoticeService();
    private final AuditLogService auditLogService = new AuditLogService();
    private final ExpertRequestService requestService = new ExpertRequestService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        if (user.isExpert()) {
            List<ExpertCase> active = expertCaseService.cases(user.getExpertId()).stream()
                .filter(item -> !item.isDelivered())
                .toList();
            List<ExpertNotice> notices = expertNoticeService.notices(user.getId(), user.getExpertId());
            LocalDateTime now = LocalDateTime.now();
            request.setAttribute("activeCases", active);
            request.setAttribute("nextHearing", active.stream()
                .map(ExpertCase::request)
                .filter(item -> item.getNextHearingAt() != null && item.getNextHearingAt().isAfter(now))
                .min(Comparator.comparing(ExpertRequest::getNextHearingAt))
                .orElse(null));
            request.setAttribute("unreadNotices", expertNoticeService.unreadCount(notices));
            request.setAttribute("recentNotices", notices.stream().limit(RECENT_NOTICES).toList());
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
