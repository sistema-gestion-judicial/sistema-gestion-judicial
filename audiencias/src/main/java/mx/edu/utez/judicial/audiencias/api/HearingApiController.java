package mx.edu.utez.judicial.audiencias.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.hearing.HearingDao;
import mx.edu.utez.judicial.audiencias.dao.hearing.JdbcHearingDao;
import mx.edu.utez.judicial.audiencias.model.hearing.HearingSummary;
import mx.edu.utez.judicial.common.api.ApiError;
import mx.edu.utez.judicial.common.api.ApiJson;

/**
 * GET /api/v1/hearings?caseFileNumber=DE-2026-12-00431 (X-Api-Key, see ApiKeyFilter): the hearings of a case file,
 * so Peritos can show them to the expert assigned to it (#191, #195).
 */
@WebServlet("/api/v1/hearings")
public class HearingApiController extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(HearingApiController.class.getName());
    private static final Pattern CASE_FILE_NUMBER = Pattern.compile("^DE-\\d{4}-\\d{2}-\\d{5}$");

    private HearingDao hearings;

    @Override
    public void init() {
        hearings = HearingsDaos.database().<HearingDao>map(JdbcHearingDao::new).orElse(null);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (hearings == null) {
            error(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE",
                "Audiences database is not configured.");
            return;
        }
        String caseFileNumber = request.getParameter("caseFileNumber");
        if (caseFileNumber == null || !CASE_FILE_NUMBER.matcher(caseFileNumber.trim()).matches()) {
            error(response, HttpServletResponse.SC_BAD_REQUEST, "INVALID_CASE_FILE_NUMBER",
                "caseFileNumber must look like DE-2026-12-00431.");
            return;
        }
        try {
            List<Map<String, Object>> data = hearings.findSummariesByCaseNumber(caseFileNumber.trim()).stream()
                .map(HearingApiController::toJson).toList();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("data", data);
            body.put("count", data.size());
            write(response, HttpServletResponse.SC_OK, ApiJson.write(body));
        } catch (DataAccessException e) {
            LOG.log(Level.SEVERE, "Database error in /api/v1/hearings", e);
            error(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "DATABASE_UNAVAILABLE",
                "Could not access the database. Please try again later.");
        }
    }

    static Map<String, Object> toJson(HearingSummary hearing) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", hearing.id());
        json.put("caseFileNumber", hearing.caseNumber());
        json.put("scheduledAt", hearing.scheduledAt() == null ? null : hearing.scheduledAt().withNano(0).toString());
        json.put("status", hearing.status().name());
        json.put("courtroom", hearing.courtroom());
        json.put("deskName", hearing.deskName());
        return json;
    }

    private static void error(HttpServletResponse response, int status, String code, String message)
        throws IOException {
        write(response, status, ApiJson.write(ApiError.of(code, message)));
    }

    private static void write(HttpServletResponse response, int status, String json) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(json);
    }
}
