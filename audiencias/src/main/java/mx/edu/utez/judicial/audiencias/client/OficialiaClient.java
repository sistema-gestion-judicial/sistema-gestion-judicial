package mx.edu.utez.judicial.audiencias.client;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.model.ImportedCase;
import tools.jackson.databind.JsonNode;

/**
 * Reads the case files of Oficialía de Partes (contracts/oficialia.yaml): the demands declared admissible, with
 * the desk Oficialía assigned them. Uses OFICIALIA_API_URL and OFICIALIA_API_KEY.
 */
public class OficialiaClient {

    private final ServiceCall oficialia;

    public OficialiaClient(ServiceCall oficialia) {
        this.oficialia = oficialia;
    }

    public static Optional<OficialiaClient> fromEnvironment() {
        return ServiceCall.fromEnvironment("Oficialía", "OFICIALIA", System::getenv).map(OficialiaClient::new);
    }

    /** Every case file, newest first. */
    public List<ImportedCase> caseFiles() {
        JsonNode data = oficialia.get("/api/v1/case-files").path("data");
        if (!data.isArray()) {
            throw new ServiceException(oficialia.system(), 200, "", "Oficialía respondió sin expedientes");
        }
        List<ImportedCase> cases = new ArrayList<>();
        for (JsonNode node : data) {
            cases.add(toCase(node));
        }
        return cases;
    }

    /** One case file by its number DE-AAAA-JJ-NNNNN; empty when Oficialía does not have it. */
    public Optional<ImportedCase> caseFile(String number) {
        try {
            return Optional.of(toCase(oficialia.get("/api/v1/case-files/" + number).path("data")));
        } catch (ServiceException e) {
            if (e.getStatus() == 404 || e.getStatus() == 400) {
                return Optional.empty();
            }
            throw e;
        }
    }

    /** Tells Oficialía the first instance of the case file is resolved (DFR 3.6); repeating it keeps the first date. */
    public void reportFirstInstanceResolution(String number) {
        oficialia.post("/api/v1/case-files/" + number + "/first-instance-resolution", Map.of());
    }

    static ImportedCase toCase(JsonNode node) {
        String received = text(node, "receivedDate");
        return new ImportedCase(node.path("caseFileNumber").asString(""), node.path("court").path("code").asString(""),
            node.path("subjectMatter").asString(""), name(node.path("plaintiff")), name(node.path("defendant")),
            text(node, "hearingDesk"), received == null ? null : LocalDate.parse(received),
            text(node.path("plaintiff"), "contactPhone"));
    }

    /** Null for an anonymous plaintiff or an unknown defendant. */
    private static String name(JsonNode party) {
        return text(party, "name");
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() || value.asString("").isBlank() ? null : value.asString();
    }
}
