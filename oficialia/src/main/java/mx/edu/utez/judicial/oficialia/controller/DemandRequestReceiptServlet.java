package mx.edu.utez.judicial.oficialia.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.exception.NotFoundException;
import mx.edu.utez.judicial.oficialia.filter.AuthFilter;
import mx.edu.utez.judicial.oficialia.model.DemandRequest;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.service.DemandRequestService;

/**
 * The receipt of a ruled request for the plaintiff: the case file number and its desk, or the reason it was
 * discarded (DFR 3.5). Only the staff of the request's court can open it.
 */
@WebServlet("/demand-requests/receipt")
public class DemandRequestReceiptServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/demand-requests/receipt.jsp";

    private final DemandRequestService demandRequestService = new DemandRequestService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        try {
            DemandRequest demandRequest =
                    demandRequestService.getForCourt(request.getParameter("folio"), user.getCourtName());
            if (demandRequest.isPending()) {
                throw new NotFoundException("La solicitud todavía no está calificada, así que no tiene acuse.");
            }
            request.setAttribute("demandRequest", demandRequest);
        } catch (NotFoundException e) {
            ErrorView.notFound(request, response, e.getMessage());
            return;
        } catch (AccessDeniedException e) {
            ErrorView.forbidden(request, response, e.getMessage());
            return;
        }
        DemandRequestListServlet.moveFlashMessage(request);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
