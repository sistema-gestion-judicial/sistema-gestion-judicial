package mx.edu.utez.judicial.peritos.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class AudienciasClientTest {

    @Test
    void withoutUrlOrKeyItDoesNotCallAudiencias() {
        AudienciasClient client = new AudienciasClient("http://audiencias", null);

        assertFalse(client.isConfigured());
        assertTrue(client.hearings("DE-2026-12-00431").isEmpty());
    }

    @Test
    void readsTheHearingsOfTheCaseFileWithTheKey() throws Exception {
        AtomicReference<String> asked = new AtomicReference<>();
        AtomicReference<String> key = new AtomicReference<>();
        HttpServer server = answering(200, "{\"data\":[{\"id\":1,\"caseFileNumber\":\"DE-2026-12-00431\","
            + "\"scheduledAt\":\"2026-12-15T10:00\",\"status\":\"PENDING\",\"courtroom\":\"Sala 2\","
            + "\"deskName\":\"Mesa 1\"},{\"id\":2,\"scheduledAt\":null,\"status\":\"PENDING\"}],\"count\":2}",
            asked, key);
        try {
            List<AudienciasHearing> hearings = new AudienciasClient(url(server), "k-per").hearings("DE-2026-12-00431")
                .orElseThrow();

            assertEquals("/api/v1/hearings?caseFileNumber=DE-2026-12-00431", asked.get());
            assertEquals("k-per", key.get());
            assertEquals(2, hearings.size());
            assertEquals("15 de diciembre de 2026, 10:00", hearings.get(0).getScheduledText());
            assertEquals("Programada", hearings.get(0).getStatusLabel());
            assertEquals("Mesa 1", hearings.get(0).getDeskName());
            assertEquals("Sin fecha todavía", hearings.get(1).getScheduledText());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void anErrorOfAudienciasIsEmptySoThePageSaysItIsNotAvailable() throws Exception {
        HttpServer server = answering(503, "{}", new AtomicReference<>(), new AtomicReference<>());
        try {
            assertTrue(new AudienciasClient(url(server), "k").hearings("DE-2026-12-00431").isEmpty());
        } finally {
            server.stop(0);
        }
    }

    private static HttpServer answering(int status, String body, AtomicReference<String> asked,
                                        AtomicReference<String> key) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            asked.set(exchange.getRequestURI().getRawPath() + "?" + exchange.getRequestURI().getRawQuery());
            key.set(exchange.getRequestHeaders().getFirst("X-Api-Key"));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
        return server;
    }

    private static String url(HttpServer server) {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }
}
