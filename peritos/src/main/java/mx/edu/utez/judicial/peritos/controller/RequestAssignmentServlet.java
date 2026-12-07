package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.AssignmentForm;
import mx.edu.utez.judicial.peritos.model.RequestRow;
import mx.edu.utez.judicial.peritos.service.AssignmentService;
import mx.edu.utez.judicial.peritos.util.CurrentActor;
import mx.edu.utez.judicial.peritos.service.ExpertRequestService;

@WebServlet("/requests/assignment")
public class RequestAssignmentServlet extends HttpServlet {

    public static final String FLASH_ASSIGNMENT_ERROR = "assignmentError";
    public static final String FLASH_ASSIGNED = "expertAssigned";

    private final ExpertRequestService requestService = new ExpertRequestService();
    private final AssignmentService assignmentService = new AssignmentService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        String folio = request.getParameter("folio");
        RequestRow row;
        try {
            row = requestService.get(folio);
        } catch (NotFoundException e) {
            request.getSession().setAttribute("flashError", e.getMessage());
            response.sendRedirect(request.getContextPath() + "/requests");
            return;
        }
        String expertId = request.getParameter("expertId");
        String reason = request.getParameter("reason");
        Map<String, String> errors = assignmentService.assignManually(row.getRequest().getId(), parseId(expertId),
            reason, CurrentActor.name());
        if (errors.isEmpty()) {
            request.getSession().setAttribute("flashSuccess", "El perito se asignó correctamente.");
            request.getSession().setAttribute(FLASH_ASSIGNED, Boolean.TRUE);
        } else {
            request.getSession().setAttribute(FLASH_ASSIGNMENT_ERROR, new AssignmentForm(expertId, reason, errors));
        }
        response.sendRedirect(detailUrl(request, row.getRequest().getFolio()));
    }

    static String detailUrl(HttpServletRequest request, String folio) {
        return request.getContextPath() + "/requests/detail?folio=" + URLEncoder.encode(folio, StandardCharsets.UTF_8);
    }

    private static Long parseId(String value) {
        try {
            return value == null || value.isBlank() ? null : Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
