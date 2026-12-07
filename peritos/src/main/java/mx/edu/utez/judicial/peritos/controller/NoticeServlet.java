package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.peritos.service.NoticeService;

@WebServlet("/notifications")
public class NoticeServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/notifications/list.jsp";

    private final NoticeService noticeService = new NoticeService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("notices", noticeService.adminNotices());
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
