package mx.edu.utez.judicial.audiencias.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.desk.JdbcDeskDao;
import mx.edu.utez.judicial.audiencias.model.Desk;
import mx.edu.utez.judicial.audiencias.service.DeskService;
import mx.edu.utez.judicial.common.api.ApiJson;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * REST API servlet exposing active judicial desks.
 */
@WebServlet(name = "DeskApiController", urlPatterns = {"/api/v1/desks", "/api/v1/desks/*"})
public class DeskApiController extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(DeskApiController.class.getName());

    /** Null when the database is not configured; requests then answer 503. */
    private DeskService deskService;

    @Override
    public void init() {
        this.deskService = HearingsDaos.database()
            .map(database -> new DeskService(new JdbcDeskDao(database), HearingsDaos.userDao()))
            .orElse(null);
        if (this.deskService == null) {
            LOG.warning("AUDIENCIAS_DB_URL is not set: /api/v1/desks answers 503");
        }
    }

    /**
     * Handles GET requests:
     * - {@code GET /api/v1/desks?courtCode=...&subjectMatter=...} returns active desks matching optional filters.
     * - {@code GET /api/v1/desks/{id}} returns a single desk matching the given ID.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws IOException {
        if (deskService == null) {
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "SERVICE_UNAVAILABLE", "Audiences database is not configured.");
            return;
        }

        String pathInfo = request.getPathInfo();

        try {
            // GET /api/v1/desks -> active desks filtered by optional courtCode and subjectMatter
            if (pathInfo == null || pathInfo.equals("/")) {
                String courtCode = request.getParameter("courtCode");
                String subjectMatter = request.getParameter("subjectMatter");

                var desks = deskService.findActiveByFilters(courtCode, subjectMatter).stream()
                    .map(DeskApiController::toJson)
                    .toList();

                Map<String, Object> body = new LinkedHashMap<>();
                body.put("data", desks);
                body.put("count", desks.size());

                writeJson(response, HttpServletResponse.SC_OK, body);
                return;
            }

            // GET /api/v1/desks/{id} -> single desk lookup
            String idSegment = pathInfo.substring(1);
            int id;
            try {
                id = Integer.parseInt(idSegment);
                if (id < 1) {
                    writeError(response, HttpServletResponse.SC_BAD_REQUEST,
                        "INVALID_PARAMETER", "Desk identifier must be a positive integer.");
                    return;
                }
            } catch (NumberFormatException e) {
                writeError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "INVALID_PARAMETER", "Desk identifier must be numeric.");
                return;
            }

            var desk = deskService.findById(id);
            if (desk.isEmpty()) {
                writeError(response, HttpServletResponse.SC_NOT_FOUND,
                    "DESK_NOT_FOUND", "Desk not found.");
                return;
            }

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("data", toJson(desk.get()));
            writeJson(response, HttpServletResponse.SC_OK, body);

        } catch (DataAccessException e) {
            LOG.log(Level.SEVERE, "Database error in /api/v1/desks", e);
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "DATABASE_UNAVAILABLE", "Could not access the database. Please try again later.");
        }
    }

    private static Map<String, Object> toJson(Desk desk) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", desk.getId());
        json.put("deskName", desk.getDeskName());
        json.put("courtCode", desk.getCourtId());
        json.put("subjectMatter", desk.getMatter());
        json.put("active", desk.isActive());
        return json;
    }

    private static void writeError(HttpServletResponse response, int status, String code, String message)
        throws IOException {
        Map<String, Object> errorDetail = new LinkedHashMap<>();
        errorDetail.put("code", code);
        errorDetail.put("message", message);
        errorDetail.put("details", List.of());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", errorDetail);

        writeJson(response, status, body);
    }

    private static void writeJson(HttpServletResponse response, int status, Object body)
        throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(ApiJson.write(body));
    }
}
