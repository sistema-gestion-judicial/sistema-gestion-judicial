package mx.edu.utez.judicial.oficialia.client;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;
import tools.jackson.databind.JsonNode;

/**
 * Reads the desks of the Audiencias system from GET /api/v1/desks, as contracts/audiencias.yaml says
 * (DFR 3.5, #123). Audiencias learns which desk each case file got from hearingDesk in Oficialia's
 * GET /api/v1/case-files.
 */
public class HttpHearingDeskClient implements HearingDeskClient {

    private final ServiceConnection audiencias;

    public HttpHearingDeskClient(ServiceConnection audiencias) {
        this.audiencias = audiencias;
    }

    @Override
    public List<String> desksFor(String courtCode, String matter) {
        JsonNode data = audiencias.get("/api/v1/desks?courtCode=" + encode(courtCode) + "&subjectMatter="
            + encode(matter)).path("data");
        if (!data.isArray()) {
            throw new ServiceUnavailableException("The Audiencias system answered without the desks");
        }
        // Filtered here too, so it works whether Audiencias filters by those parameters or answers every desk
        List<String> desks = new ArrayList<>();
        for (JsonNode desk : data) {
            String name = desk.path("deskName").asString("");
            if (!name.isBlank() && desk.path("active").asBoolean(true)
                    && courtCode.equals(either(desk, "courtCode", "courtId"))
                    && matter.toLowerCase(Locale.ROOT).equals(
                        either(desk, "subjectMatter", "matter").toLowerCase(Locale.ROOT))) {
                desks.add(name);
            }
        }
        return desks;
    }

    /** The first field that comes; Audiencias may still rename courtId and matter (#176). */
    private static String either(JsonNode desk, String field, String formerField) {
        JsonNode value = desk.path(field);
        return (value.isMissingNode() || value.isNull() ? desk.path(formerField) : value).asString("");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
