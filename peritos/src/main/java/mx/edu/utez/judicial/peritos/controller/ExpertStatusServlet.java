package mx.edu.utez.judicial.peritos.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.service.ExpertService;

@WebServlet("/experts/status")
public class ExpertStatusServlet extends HttpServlet {

    public static final String FLASH_STATUS_ERROR = "statusError";
    public static final String FLASH_SUCCESS = "flashSuccess";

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
        boolean active = Boolean.parseBoolean(request.getParameter("active"));
        String reason = request.getParameter("reason");
        String back = listUrl(request);
        try {
            Map<String, String> errors = expertService.changeStatus(id, active, reason);
            if (!errors.isEmpty()) {
                Expert expert = expertService.get(id);
                Map<String, Object> failure = new HashMap<>();
                failure.put("id", id);
                failure.put("active", active);
                failure.put("name", expert.getFullName());
                failure.put("reason", reason == null ? "" : reason);
                failure.put("message", errors.get("reason"));
                request.getSession().setAttribute(FLASH_STATUS_ERROR, failure);
            } else {
                String name = expertService.get(id).getFullName();
                request.getSession().setAttribute(FLASH_SUCCESS,
                    (active ? "Se activó a " : "Se desactivó a ") + name + ".");
            }
        } catch (NotFoundException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
            return;
        }
        response.sendRedirect(back);
    }

    private static String listUrl(HttpServletRequest request) {
        String query = request.getParameter("listQuery");
        String base = request.getContextPath() + "/experts";
        if (query == null || query.isBlank() || !query.matches("[A-Za-z0-9=&%+._-]*")) {
            return base;
        }
        return base + "?" + query;
    }
}
