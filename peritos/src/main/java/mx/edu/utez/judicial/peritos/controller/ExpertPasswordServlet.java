package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.service.ExpertService;

@WebServlet("/experts/password")
public class ExpertPasswordServlet extends HttpServlet {

    public static final String FLASH_ISSUED_PASSWORD = "issuedPassword";

    private final ExpertService expertService = new ExpertService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long id;
        try {
            id = Long.parseLong(request.getParameter("id"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            String password = expertService.issueTemporaryPassword(id);
            request.getSession().setAttribute(FLASH_ISSUED_PASSWORD,
                Map.of("name", expertService.get(id).getFullName(), "password", password));
        } catch (NotFoundException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
            return;
        }
        response.sendRedirect(request.getContextPath() + "/experts/edit?id=" + id);
    }
}
