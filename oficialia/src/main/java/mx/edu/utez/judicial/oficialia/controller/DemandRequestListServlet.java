package mx.edu.utez.judicial.oficialia.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import mx.edu.utez.judicial.oficialia.filter.AuthFilter;
import mx.edu.utez.judicial.oficialia.model.DemandRequestFilter;
import mx.edu.utez.judicial.oficialia.model.RequestStatus;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.service.DemandRequestService;

/**
 * Lists the demand requests of the user's court, filtered and one page at a time (DFR 3.2).
 */
@WebServlet("/demand-requests")
public class DemandRequestListServlet extends HttpServlet {

    public static final String FLASH_MESSAGE = "flashMessage";
    public static final String FLASH_WARNING = "flashWarning";

    private final DemandRequestService demandRequestService = new DemandRequestService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setFolio(request.getParameter("folio"));
        filter.setPlaintiff(request.getParameter("plaintiff"));
        filter.setDefendant(request.getParameter("defendant"));
        filter.setMatter(request.getParameter("matter"));
        filter.setStatus(request.getParameter("status"));
        filter.setReceivedFrom(request.getParameter("receivedFrom"));
        filter.setReceivedTo(request.getParameter("receivedTo"));
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);

        request.setAttribute("filter", filter);
        // A date that cannot be read is marked and left out of the search, the other filters still apply
        request.setAttribute("errors", filter.validate());
        request.setAttribute("page", demandRequestService.search(user.getCourtName(), filter, parsePage(request)));
        request.setAttribute("matters", demandRequestService.subjectMatterNames());
        request.setAttribute("statuses", RequestStatus.values());
        moveFlashMessage(request);

        request.getRequestDispatcher("/WEB-INF/views/demand-requests/list.jsp").forward(request, response);
    }

    /** A missing or invalid page number shows the first page. */
    private static int parsePage(HttpServletRequest request) {
        try {
            return Integer.parseInt(request.getParameter("page"));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    /** Messages saved before a redirect are shown once and then removed. */
    static void moveFlashMessage(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        for (String key : new String[] {FLASH_MESSAGE, FLASH_WARNING}) {
            if (session.getAttribute(key) != null) {
                request.setAttribute(key, session.getAttribute(key));
                session.removeAttribute(key);
            }
        }
    }
}
