package mx.edu.utez.judicial.oficialia.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.oficialia.client.SystemAdminClient;
import mx.edu.utez.judicial.oficialia.dao.OficialiaDaos;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.filter.AuthFilter;
import mx.edu.utez.judicial.oficialia.model.Court;
import mx.edu.utez.judicial.oficialia.model.SystemAdminForm;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.service.SystemAdminService;

/**
 * The administrator of the judicial body registers the administrator of Oficialía, Audiencias, Tocas or Peritos. The
 * temporary password is shown once on the answer page and is not kept in Oficialía.
 */
@WebServlet("/system-admins")
public class SystemAdminServlet extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/system-admins/new.jsp";

    private final SystemAdminService service = new SystemAdminService(SystemAdminClient.fromEnvironment(System::getenv),
        OficialiaDaos.users(), OficialiaDaos.catalogs());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            service.requireAccess(currentUser(request));
        } catch (AccessDeniedException e) {
            ErrorView.forbidden(request, response, e.getMessage());
            return;
        }
        SystemAdminForm form = new SystemAdminForm();
        form.setSystem(request.getParameter("system"));
        show(request, response, form);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SystemAdminForm form = new SystemAdminForm();
        form.setSystem(request.getParameter("system"));
        form.setFirstName(request.getParameter("firstName"));
        form.setLastName(request.getParameter("lastName"));
        form.setEmail(request.getParameter("email"));
        form.setCourtCode(request.getParameter("courtCode"));
        SystemAdminService.Outcome outcome;
        try {
            outcome = service.register(currentUser(request), form);
        } catch (AccessDeniedException e) {
            ErrorView.forbidden(request, response, e.getMessage());
            return;
        }
        if (outcome.isRegistered()) {
            request.setAttribute("registered", form);
            request.setAttribute("temporaryPassword", outcome.temporaryPassword());
            request.setAttribute("simulated", service.isSimulated(form.getSystem()));
            show(request, response, new SystemAdminForm());
            return;
        }
        request.setAttribute("errors", outcome.errors());
        request.setAttribute("problem", outcome.problem());
        show(request, response, form);
    }

    private static void show(HttpServletRequest request, HttpServletResponse response, SystemAdminForm form)
            throws ServletException, IOException {
        request.setAttribute("form", form);
        request.setAttribute("systems", SystemAdminForm.SYSTEMS);
        request.setAttribute("courts", OficialiaDaos.catalogs().findCourts().stream().filter(Court::isActive).toList());
        request.setAttribute("maxNameLength", SystemAdminForm.MAX_NAME_LENGTH);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    private static User currentUser(HttpServletRequest request) {
        return (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
    }
}
