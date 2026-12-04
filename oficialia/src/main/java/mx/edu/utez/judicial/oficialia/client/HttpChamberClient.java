package mx.edu.utez.judicial.oficialia.client;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;
import mx.edu.utez.judicial.oficialia.model.CaseFile;
import mx.edu.utez.judicial.oficialia.model.Chamber;
import tools.jackson.databind.JsonNode;

/**
 * Talks to the Tocas system as contracts/tocas.yaml says (DFR 3.7, #124): the chambers for a case file, the
 * forewarned one first, and the delivery of the case file. Tocas opens one appeal per case file and answers
 * 409 TOCA_ALREADY_RECEIVED to a repeat, so a retry never opens two appeals.
 */
public class HttpChamberClient implements ChamberClient {

    private static final String ALREADY_RECEIVED = "TOCA_ALREADY_RECEIVED";

    private final ServiceConnection tocas;
    /** Judicial district of a court by its code, so Tocas offers the salas of that district and the nearest first. */
    private final Function<String, String> districtOfCourt;

    public HttpChamberClient(ServiceConnection tocas) {
        this(tocas, courtCode -> null);
    }

    public HttpChamberClient(ServiceConnection tocas, Function<String, String> districtOfCourt) {
        this.tocas = tocas;
        this.districtOfCourt = districtOfCourt;
    }

    @Override
    public List<Chamber> chambersFor(CaseFile caseFile) {
        String district = districtOfCourt.apply(caseFile.getCourtCode());
        JsonNode data = tocas.get("/api/v1/chambers?subjectMatter=" + encode(caseFile.getMatter())
            + "&caseFileNumber=" + encode(caseFile.getNumber())
            + (district == null ? "" : "&districtCode=" + encode(district))).path("data");
        if (!data.isArray()) {
            throw new ServiceUnavailableException("The Tocas system answered without the chambers");
        }
        List<Chamber> chambers = new ArrayList<>();
        for (JsonNode node : data) {
            chambers.add(new Chamber(node.path("code").asString(""), node.path("name").asString(""),
                node.path("seat").asString(""), node.path("forewarned").asBoolean(false)));
        }
        // The forewarned chamber must hear the case file again, so no other is offered even if Tocas sent more
        List<Chamber> forewarned = chambers.stream().filter(Chamber::isForewarned).toList();
        return forewarned.isEmpty() ? chambers : forewarned;
    }

    @Override
    public void deliver(CaseFile caseFile, Chamber chamber, String operationKey) {
        Map<String, Object> court = new LinkedHashMap<>();
        court.put("code", caseFile.getCourtCode());
        court.put("name", caseFile.getCourtName());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("caseFileNumber", caseFile.getNumber());
        body.put("subjectMatter", caseFile.getMatter());
        body.put("court", court);
        body.put("plaintiff", party(caseFile.getPlaintiffName()));
        body.put("defendant", party(caseFile.getDefendantName()));
        LocalDate received = caseFile.getRequest().getReceivedDate();
        body.put("receivedDate", received == null ? null : received.toString());
        body.put("chamberCode", chamber.getCode());
        try {
            tocas.post("/api/v1/appeals", body, Map.of("Idempotency-Key", operationKey));
        } catch (ServiceRefusedException e) {
            // A retry of a delivery Tocas already took: the appeal exists, so it counts as delivered
            if (e.getStatus() != 409 || !ALREADY_RECEIVED.equals(e.getErrorCode())) {
                throw e;
            }
        }
    }

    /** Only the name: phones, emails and RFC or CURP never leave Oficialía. Null when anonymous or unknown. */
    private static Map<String, Object> party(String name) {
        Map<String, Object> party = new LinkedHashMap<>();
        party.put("name", name);
        return party;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
