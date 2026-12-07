package mx.edu.utez.judicial.oficialia.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.edu.utez.judicial.oficialia.filter.AuthFilter;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.model.UserRole;

/**
 * Starting point after signing in: each role lands on its own work. The judicial body administrator on the
 * districts catalog, the court administrator on the users of its court, the Oficial de Partes on the requests.
 */
@WebServlet(HomeServlet.PATH)
public class HomeServlet extends HttpServlet {

    public static final String PATH = "/home";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(AuthFilter.SESSION_USER);
        response.sendRedirect(request.getContextPath() + startPage(user.getRole()));
    }

    static String startPage(UserRole role) {
        return switch (role) {
            case JUDICIAL_BODY_ADMIN -> "/judicial-districts";
            case COURT_ADMIN -> "/users";
            default -> "/demand-requests";
        };
    }
}
