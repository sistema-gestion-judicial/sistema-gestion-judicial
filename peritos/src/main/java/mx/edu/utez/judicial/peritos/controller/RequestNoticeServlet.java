package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.RequestRow;
import mx.edu.utez.judicial.peritos.service.AssignmentService;
import mx.edu.utez.judicial.peritos.util.CurrentActor;
import mx.edu.utez.judicial.peritos.service.ExpertRequestService;

@WebServlet("/requests/notify")
public class RequestNoticeServlet extends HttpServlet {

    private final ExpertRequestService requestService = new ExpertRequestService();
    private final AssignmentService assignmentService = new AssignmentService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        RequestRow row;
        try {
            row = requestService.get(request.getParameter("folio"));
        } catch (NotFoundException e) {
            request.getSession().setAttribute("flashError", e.getMessage());
            response.sendRedirect(request.getContextPath() + "/requests");
            return;
        }
        String problem = assignmentService.notifyExpert(row.getRequest().getId(), CurrentActor.name());
        if (problem == null) {
            request.getSession().setAttribute("flashSuccess", "Se notificó a " + row.getExpertName() + ".");
        } else {
            request.getSession().setAttribute("flashError", problem);
        }
        response.sendRedirect(RequestAssignmentServlet.detailUrl(request, row.getRequest().getFolio()));
    }
}
