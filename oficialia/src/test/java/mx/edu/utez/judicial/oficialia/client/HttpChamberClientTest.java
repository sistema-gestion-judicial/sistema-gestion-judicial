package mx.edu.utez.judicial.oficialia.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.oficialia.dao.InMemoryDemandRequestDao;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;
import mx.edu.utez.judicial.oficialia.model.CaseFile;
import mx.edu.utez.judicial.oficialia.model.Chamber;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class HttpChamberClientTest {

    private static final String CHAMBERS = "{\"data\":["
        + "{\"code\":\"SCU\",\"name\":\"Sala Regional de Cuautla\",\"seat\":\"Cuautla\",\"distanceKm\":0},"
        + "{\"code\":\"SC1\",\"name\":\"Primera Sala Civil\",\"seat\":\"Cuernavaca\",\"distanceKm\":45}]}";

    private final CaseFile caseFile = new CaseFile(InMemoryDemandRequestDao.sampleRequests().stream()
        .filter(request -> "DE-2026-12-00431".equals(request.getCaseFileNumber())).findFirst().orElseThrow(), null);

    private static HttpChamberClient client(FakeService tocas) {
        return new HttpChamberClient(new ServiceConnection("Tocas", tocas.url(), "clave-tocas"),
            court -> "12".equals(court) ? "CUA" : null);
    }

    @Test
    void getsTheChambersOfTheCaseFileInTheOrderTocasGives() throws Exception {
        try (FakeService tocas = new FakeService().answering(200, CHAMBERS)) {
            List<Chamber> chambers = client(tocas).chambersFor(caseFile);

            assertEquals(List.of("SCU", "SC1"), chambers.stream().map(Chamber::getCode).toList());
            assertEquals("Sala Regional de Cuautla", chambers.get(0).getName());
            assertEquals("Cuautla", chambers.get(0).getSeat());
            assertFalse(chambers.get(0).isForewarned());
            FakeService.Received request = tocas.last();
            assertEquals("GET", request.method());
            assertEquals("/api/v1/chambers?subjectMatter=" + java.net.URLEncoder.encode(caseFile.getMatter(),
                java.nio.charset.StandardCharsets.UTF_8) + "&caseFileNumber=DE-2026-12-00431&districtCode=CUA", request.pathAndQuery());
            assertEquals("clave-tocas", request.header("X-Api-Key"));
        }
    }

    @Test
    void offersOnlyTheForewarnedChamberWhenTheCaseFileAlreadyHadASecondInstance() throws Exception {
        try (FakeService tocas = new FakeService().answering(200, "{\"data\":["
                + "{\"code\":\"SCU\",\"name\":\"Sala Regional de Cuautla\",\"seat\":\"Cuautla\"},"
                + "{\"code\":\"SC2\",\"name\":\"Segunda Sala Civil\",\"seat\":\"Cuernavaca\",\"forewarned\":true}]}")) {
            List<Chamber> chambers = client(tocas).chambersFor(caseFile);

            assertEquals(1, chambers.size());
            assertEquals("SC2", chambers.get(0).getCode());
            assertTrue(chambers.get(0).isForewarned());
        }
    }

    @Test
    void deliversTheCaseFileAsTocasReceivesIt() throws Exception {
        try (FakeService tocas = new FakeService().answering(201, "{\"data\":{\"folio\":\"T-000506/2026\"}}")) {
            client(tocas).deliver(caseFile, new Chamber("3", "Tercera Sala Civil", "Edificio A"),
                "second-instance:DE-2026-12-00431");

            FakeService.Received request = tocas.last();
            assertEquals("POST", request.method());
            assertEquals("/api/v1/appeals", request.pathAndQuery());
            assertEquals("second-instance:DE-2026-12-00431", request.header("Idempotency-Key"));
            JsonNode body = ApiJson.MAPPER.readTree(request.body());
            assertEquals("DE-2026-12-00431", body.path("caseFileNumber").asString());
            assertEquals(caseFile.getMatter(), body.path("subjectMatter").asString());
            assertEquals("12", body.path("court").path("code").asString());
            assertEquals(caseFile.getCourtName(), body.path("court").path("name").asString());
            assertEquals(caseFile.getRequest().getReceivedDate().toString(), body.path("receivedDate").asString());
            assertEquals("3", body.path("chamberCode").asString());
            // Only the names of the parties travel, never their contact data
            assertEquals(1, body.path("plaintiff").size());
            assertEquals(1, body.path("defendant").size());
        }
    }

    @Test
    void takesARepeatedDeliveryAsDoneBecauseTocasAlreadyOpenedTheAppeal() throws Exception {
        try (FakeService tocas = new FakeService().answering(409,
                "{\"error\":{\"code\":\"TOCA_ALREADY_RECEIVED\",\"message\":\"x\",\"details\":[]}}")) {
            client(tocas).deliver(caseFile, new Chamber("3", "Tercera Sala Civil", "Edificio A"),
                "second-instance:DE-2026-12-00431");
        }
        try (FakeService tocas = new FakeService().answering(409,
                "{\"error\":{\"code\":\"CONSTRAINT_VIOLATION\",\"message\":\"x\",\"details\":[]}}")) {
            assertThrows(ServiceUnavailableException.class, () -> client(tocas).deliver(caseFile,
                new Chamber("3", "Tercera Sala Civil", "Edificio A"), "second-instance:DE-2026-12-00431"));
        }
    }

    @Test
    void leavesTheChamberPendingWhenTocasRefusesFailsOrAnswersWithoutChambers() throws Exception {
        for (int status : new int[] {401, 422, 500}) {
            try (FakeService tocas = new FakeService().answering(status,
                    "{\"error\":{\"code\":\"CHAMBER_NOT_ALLOWED\",\"message\":\"x\",\"details\":[]}}")) {
                assertThrows(ServiceUnavailableException.class, () -> client(tocas).chambersFor(caseFile));
                assertThrows(ServiceUnavailableException.class, () -> client(tocas).deliver(caseFile,
                    new Chamber("SCU", "Sala Regional de Cuautla", "Cuautla"), "second-instance:DE-2026-12-00431"));
            }
        }
        try (FakeService tocas = new FakeService().answering(200, "{}")) {
            assertThrows(ServiceUnavailableException.class, () -> client(tocas).chambersFor(caseFile));
        }
    }

    @Test
    void usesTheRealClientOnlyWhenTheUrlIsSet() {
        assertInstanceOf(SampleChamberClient.class, ChamberClients.fromEnvironment(name -> null));
        assertInstanceOf(HttpChamberClient.class, ChamberClients.fromEnvironment(Map.of(
            "OFICIALIA_TOCAS_URL", "https://tocas.example", "OFICIALIA_TOCAS_API_KEY", "k")::get));
    }
}
