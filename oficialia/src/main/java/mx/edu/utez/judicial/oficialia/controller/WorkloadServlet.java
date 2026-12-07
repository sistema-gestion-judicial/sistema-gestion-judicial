package mx.edu.utez.judicial.oficialia.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.filter.AuthFilter;
import mx.edu.utez.judicial.oficialia.model.ClerkWorkload;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.service.WorkloadService;

/**
 * Shows the court administrator how much each Oficial de Partes of the court has done, with counts only.
 */
@WebServlet("/workload")
public class WorkloadServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/workload/summary.jsp";

    private final WorkloadService workloadService = new WorkloadService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        List<ClerkWorkload> summary;
        try {
            summary = workloadService.summaryFor(user);
        } catch (AccessDeniedException e) {
            ErrorView.forbidden(request, response, e.getMessage());
            return;
        }
        request.setAttribute("summary", summary);
        request.setAttribute("totalRegistered", summary.stream().mapToInt(ClerkWorkload::registered).sum());
        request.setAttribute("totalRuled", summary.stream().mapToInt(ClerkWorkload::ruled).sum());
        request.setAttribute("totalAdmissible", summary.stream().mapToInt(ClerkWorkload::admissible).sum());
        request.setAttribute("totalPending", summary.stream().mapToInt(ClerkWorkload::pending).sum());
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
