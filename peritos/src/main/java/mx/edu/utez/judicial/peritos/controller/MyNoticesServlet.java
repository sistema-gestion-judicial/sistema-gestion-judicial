package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.peritos.filter.AuthFilter;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.ExpertNoticeService;

@WebServlet("/my-cases/notifications")
public class MyNoticesServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/my-cases/notifications.jsp";

    private final ExpertNoticeService noticeService = new ExpertNoticeService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        request.setAttribute("notices", noticeService.notices(user.getId(), user.getExpertId()));
        noticeService.markSeen(user.getId());
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
