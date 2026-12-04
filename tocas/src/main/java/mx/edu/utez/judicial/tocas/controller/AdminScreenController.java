package mx.edu.utez.judicial.tocas.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /admin: the screen of the administrator of Tocas (ADMIN_TOCAS). The page signs in and works through the
 * /api/v1/auth and /api/v1/admin endpoints, which check the role themselves, so the screen filter lets it through.
 */
@WebServlet("/admin")
public class AdminScreenController extends BaseController {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        render(request, response, "admin");
    }
}
