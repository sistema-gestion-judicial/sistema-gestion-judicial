package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.peritos.filter.AuthFilter;
import mx.edu.utez.judicial.peritos.model.CaseStage;
import mx.edu.utez.judicial.peritos.model.Subject;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.service.ExpertCaseService;

@WebServlet("/my-cases")
public class MyCasesServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/my-cases/list.jsp";

    private final ExpertCaseService caseService = new ExpertCaseService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        String query = trimmed(request.getParameter("q"));
        String subject = trimmed(request.getParameter("subject"));
        String stage = trimmed(request.getParameter("stage"));

        request.setAttribute("page", caseService.search(user.getExpertId(), query, subject, stage,
            parsePage(request)));
        request.setAttribute("summary", caseService.summary(user.getExpertId()));
        request.setAttribute("subjectOptions", Subject.values());
        request.setAttribute("stageOptions", CaseStage.values());
        request.setAttribute("query", query);
        request.setAttribute("selectedSubject", subject);
        request.setAttribute("selectedStage", stage);
        request.setAttribute("filtered", !query.isEmpty() || !subject.isEmpty() || !stage.isEmpty());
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
