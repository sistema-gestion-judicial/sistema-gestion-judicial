package mx.edu.utez.judicial.audiencias.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.filter.ApiKeyFilter;
import mx.edu.utez.judicial.audiencias.service.AdminProvisioningService;
import mx.edu.utez.judicial.common.api.ApiJson;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

/**
 * POST /api/v1/admins {fullName, email, courtCode}: the administrator of the judicial body, from Oficialía,
 * registers the administrator of Audiencias of a court. Only the key named oficialia in AUDIENCIAS_API_KEYS may
 * call it. Answers 201 with the temporary password, which is not stored anywhere readable.
 */
@WebServlet("/api/v1/admins")
public class AdminApiController extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!"oficialia".equals(request.getAttribute(ApiKeyFilter.API_CLIENT))) {
            error(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN",
                "Only Oficialía (the key named oficialia in AUDIENCIAS_API_KEYS) registers administrators.", List.of());
            return;
        }
        if (HearingsDaos.database().isEmpty()) {
            error(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE",
                "AUDIENCIAS_DB_URL is not configured.", List.of());
            return;
        }
        JsonNode body;
        try {
            request.setCharacterEncoding("UTF-8");
            body = ApiJson.MAPPER.readTree(request.getReader());
        } catch (JacksonException e) {
            error(response, HttpServletResponse.SC_BAD_REQUEST, "INVALID_JSON", "The body must be JSON.", List.of());
            return;
        }
        AdminProvisioningService.Outcome outcome = new AdminProvisioningService(HearingsDaos.userDao())
            .create(text(body, "fullName"), text(body, "email"), text(body, "courtCode"));
        if (outcome.emailTaken()) {
            error(response, HttpServletResponse.SC_CONFLICT, "EMAIL_TAKEN", "An account already has that email.",
                List.of(Map.of("field", "email", "message", outcome.errors().get("email"))));
            return;
        }
        if (!outcome.isCreated()) {
            error(response, 422, "VALIDATION_ERROR", "Some fields are not valid.", outcome.errors().entrySet().stream()
                .map(entry -> Map.of("field", entry.getKey(), "message", entry.getValue())).toList());
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("email", outcome.email());
        data.put("role", "ADMINISTRATOR");
        data.put("courtCode", text(body, "courtCode").trim());
        data.put("temporaryPassword", outcome.temporaryPassword());
        write(response, HttpServletResponse.SC_CREATED, Map.of("data", data));
    }

    private static String text(JsonNode body, String field) {
        JsonNode value = body == null ? null : body.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }

    private static void error(HttpServletResponse response, int status, String code, String message, List<?> details)
            throws IOException {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code", code);
        error.put("message", message);
        error.put("details", details);
        write(response, status, Map.of("error", error));
    }

    private static void write(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(ApiJson.write(body));
    }
}
