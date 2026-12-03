package mx.edu.utez.judicial.oficialia.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;
import org.junit.jupiter.api.Test;

class HttpHearingDeskClientTest {

    // As #176 answers today: every active desk, with courtId and matter
    private static final String EVERY_DESK = "{\"count\":4,\"data\":["
        + "{\"id\":1,\"deskName\":\"Mesa 1\",\"matter\":\"Familiar\",\"active\":true,\"courtId\":\"05\"},"
        + "{\"id\":2,\"deskName\":\"Mesa 2\",\"matter\":\"Familiar\",\"active\":true,\"courtId\":\"12\"},"
        + "{\"id\":3,\"deskName\":\"Mesa 3\",\"matter\":\"Civil\",\"active\":true,\"courtId\":\"12\"},"
        + "{\"id\":4,\"deskName\":\"Mesa 4\",\"matter\":\"familiar\",\"active\":true,\"courtId\":\"12\"}]}";

    private static HttpHearingDeskClient client(FakeService audiencias, String key) {
        return new HttpHearingDeskClient(new ServiceConnection("Audiencias", audiencias.url() + "/", key));
    }

    @Test
    void asksForTheDesksOfTheCourtAndSubjectMatterWithTheKey() throws Exception {
        try (FakeService audiencias = new FakeService().answering(200, EVERY_DESK)) {
            assertEquals(List.of("Mesa 2", "Mesa 4"), client(audiencias, "clave-1").desksFor("12", "Familiar"));

            FakeService.Received request = audiencias.last();
            assertEquals("GET", request.method());
            assertEquals("/api/v1/desks?courtCode=12&subjectMatter=Familiar", request.pathAndQuery());
            assertEquals("clave-1", request.header("X-Api-Key"));
        }
    }

    @Test
    void readsTheFieldsWithTheNamesTheOtherContractsUse() throws Exception {
        try (FakeService audiencias = new FakeService().answering(200, "{\"data\":["
                + "{\"deskName\":\"Mesa 2\",\"subjectMatter\":\"Civil\",\"courtCode\":\"12\"},"
                + "{\"deskName\":\"Mesa 5\",\"subjectMatter\":\"Civil\",\"courtCode\":\"12\",\"active\":false}]}")) {
            assertEquals(List.of("Mesa 2"), client(audiencias, "k").desksFor("12", "Civil"));
        }
    }

    @Test
    void givesNoDeskWhenTheCourtHasNoneForTheSubjectMatter() throws Exception {
        try (FakeService audiencias = new FakeService().answering(200, EVERY_DESK)) {
            assertTrue(client(audiencias, "k").desksFor("12", "Penal").isEmpty());
        }
    }

    @Test
    void failsWhenAudienciasRefusesFailsOrAnswersWithoutDesks() throws Exception {
        for (int status : new int[] {401, 500, 503}) {
            try (FakeService audiencias = new FakeService().answering(status,
                    "{\"error\":{\"code\":\"DATABASE_UNAVAILABLE\",\"message\":\"x\",\"details\":[]}}")) {
                ServiceUnavailableException e = assertThrows(ServiceUnavailableException.class,
                    () -> client(audiencias, "k").desksFor("12", "Familiar"));
                assertTrue(e.getMessage().contains(String.valueOf(status)), e.getMessage());
            }
        }
        for (String body : new String[] {"{}", "<html>proxy</html>"}) {
            try (FakeService audiencias = new FakeService().answering(200, body)) {
                assertThrows(ServiceUnavailableException.class, () -> client(audiencias, null).desksFor("12", "Civil"));
                assertNull(audiencias.last().header("X-Api-Key"));
            }
        }
    }

    @Test
    void failsWhenAudienciasIsDownOrTooSlow() throws Exception {
        String url;
        try (FakeService audiencias = new FakeService()) {
            url = audiencias.url();
        }
        HttpHearingDeskClient down = new HttpHearingDeskClient(new ServiceConnection("Audiencias", url, "k"));
        assertThrows(ServiceUnavailableException.class, () -> down.desksFor("12", "Civil"));

        try (FakeService audiencias = new FakeService().slowerThan(ServiceConnection.TIMEOUT.toMillis() + 1_000)) {
            assertThrows(ServiceUnavailableException.class, () -> client(audiencias, "k").desksFor("12", "Civil"));
        }
    }

    @Test
    void usesTheRealClientOnlyWhenTheUrlIsSet() {
        assertInstanceOf(SampleHearingDeskClient.class, HearingDeskClients.fromEnvironment(name -> null));
        assertInstanceOf(SampleHearingDeskClient.class,
            HearingDeskClients.fromEnvironment(Map.of("OFICIALIA_AUDIENCIAS_URL", " ")::get));
        assertInstanceOf(HttpHearingDeskClient.class, HearingDeskClients.fromEnvironment(Map.of(
            "OFICIALIA_AUDIENCIAS_URL", "https://audiencias.example", "OFICIALIA_AUDIENCIAS_API_KEY", "k")::get));
    }
}
