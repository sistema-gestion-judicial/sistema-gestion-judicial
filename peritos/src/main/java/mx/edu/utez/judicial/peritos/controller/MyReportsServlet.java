package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import mx.edu.utez.judicial.peritos.filter.AuthFilter;
import mx.edu.utez.judicial.peritos.model.ResultPage;
import mx.edu.utez.judicial.peritos.model.SentReport;
import mx.edu.utez.judicial.peritos.model.SentReportSummary;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.ExpertCaseService;
import mx.edu.utez.judicial.peritos.service.ExpertReportService;

@WebServlet("/my-cases/reports")
public class MyReportsServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/my-cases/reports.jsp";

    private final ExpertCaseService caseService = new ExpertCaseService();
    private final ExpertReportService reportService = new ExpertReportService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        List<SentReport> sent = reportService.sent(caseService.cases(user.getExpertId()));
        int number;
        try {
            number = Integer.parseInt(request.getParameter("page"));
        } catch (NumberFormatException e) {
            number = 1;
        }
        request.setAttribute("page", ResultPage.of(sent, number, ExpertCaseService.PAGE_SIZE));
        request.setAttribute("summary", SentReportSummary.of(sent, LocalDate.now()));
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
