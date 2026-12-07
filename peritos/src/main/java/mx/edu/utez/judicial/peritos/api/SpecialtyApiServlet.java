package mx.edu.utez.judicial.peritos.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.peritos.dao.SpecialtyCatalog;

/**
 * GET /api/v1/specialties: the specialty catalog by branch, so Audiencias offers only names that
 * POST /api/v1/expert-requests accepts.
 */
@WebServlet("/api/v1/specialties")
public class SpecialtyApiServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        List<Map<String, Object>> branches = SpecialtyCatalog.getInstance().findAll().stream()
            .map(branch -> {
                Map<String, Object> json = new LinkedHashMap<>();
                json.put("branch", branch.getName());
                json.put("specialties", branch.getSpecialties());
                return json;
            })
            .toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("data", branches);
        body.put("count", branches.size());
        ApiResponses.write(response, HttpServletResponse.SC_OK, body);
    }
}
