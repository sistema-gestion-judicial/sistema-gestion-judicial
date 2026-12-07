package mx.edu.utez.judicial.audiencias.client;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.model.expert.ExpertRequest;
import tools.jackson.databind.JsonNode;

/**
 * Talks to Peritos (contracts/peritos.yaml): sends expert requests, reads their status and the issued report,
 * and confirms the report arrived. Uses PERITOS_API_URL and PERITOS_API_KEY.
 */
public class PeritosClient {

    private final ServiceCall peritos;

    public PeritosClient(ServiceCall peritos) {
        this.peritos = peritos;
    }

    public static Optional<PeritosClient> fromEnvironment() {
        return ServiceCall.fromEnvironment("Peritos", "PERITOS", System::getenv).map(PeritosClient::new);
    }

    /** What Peritos says about a request. The report is null until the expert issues it. */
    public record Status(String folio, String status, String statusLabel, ExpertRequest.ExpertReport report) {
    }

    /** A branch of the specialty catalog with its specialties. */
    public record Branch(String name, List<String> specialties) {
    }

    /** Sends the request; a repeat with the same idempotency key answers the request Peritos already has. */
    public Status send(ExpertRequest request) {
        return send(request, null);
    }

    /** Sends the request with the next hearing of the case file, when it is already scheduled. */
    public Status send(ExpertRequest request, java.time.LocalDateTime nextHearingAt) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("idempotencyKey", request.idempotencyKey());
        body.put("sourceRequestId", request.id() == null ? null : String.valueOf(request.id()));
        body.put("caseFileNumber", request.caseNumber());
        body.put("subjectMatter", matterCode(request.matter()));
        body.put("specialty", request.specialty());
        body.put("justification", request.justification());
        if (nextHearingAt != null) {
            body.put("nextHearingAt", nextHearingAt.withNano(0)
                .format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        }
        return toStatus(peritos.post("/api/v1/expert-requests", body).path("data"));
    }

    public Status status(String folio) {
        return toStatus(peritos.get("/api/v1/expert-requests/" + folio).path("data"));
    }

    /** Tells Peritos the report is stored here, so it marks the delivery as done. */
    public void confirmReport(String folio) {
        peritos.post("/api/v1/expert-requests/" + folio + "/report-receipt", Map.of());
    }

    public List<Branch> specialties() {
        List<Branch> branches = new ArrayList<>();
        for (JsonNode node : peritos.get("/api/v1/specialties").path("data")) {
            List<String> names = new ArrayList<>();
            node.path("specialties").forEach(name -> names.add(name.asString()));
            branches.add(new Branch(node.path("branch").asString(""), names));
        }
        return branches;
    }

    /** Peritos uses the stable codes of Oficialía (CIV, FAM, MER, PEN); Audiencias keeps the names. */
    static String matterCode(String matter) {
        if (matter == null) {
            return null;
        }
        return switch (matter.trim().toUpperCase()) {
            case "CIVIL", "CIV" -> "CIV";
            case "FAMILIAR", "FAM" -> "FAM";
            case "MERCANTIL", "MER" -> "MER";
            case "PENAL", "PEN" -> "PEN";
            default -> matter.trim().toUpperCase();
        };
    }

    private static Status toStatus(JsonNode data) {
        JsonNode report = data.path("report");
        ExpertRequest.ExpertReport issued = report.isObject()
            ? new ExpertRequest.ExpertReport(LocalDateTime.parse(report.path("issuedAt").asString()),
                text(report, "methodology"), text(report, "answers"), text(report, "conclusion"))
            : null;
        return new Status(data.path("folio").asString(""), data.path("status").asString(""),
            data.path("statusLabel").asString(""), issued);
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asString();
    }
}
