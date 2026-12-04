package mx.edu.utez.judicial.tocas.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ConclusionReporterTest {

    private final List<String> asked = new CopyOnWriteArrayList<>();
    private final AtomicInteger status = new AtomicInteger(200);

    private HttpServer oficialia() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            asked.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath() + " "
                + exchange.getRequestHeaders().getFirst("X-Api-Key"));
            exchange.sendResponseHeaders(status.get(), -1);
            exchange.close();
        });
        server.start();
        return server;
    }

    private static String url(HttpServer server) {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Test
    void tellsOficialiaEachConcludedCaseFileOnce() throws Exception {
        HttpServer server = oficialia();
        try {
            ConclusionReporter reporter = new ConclusionReporter(url(server), "k-toc",
                () -> List.of("DE-2026-12-00431", "TOCA-DE-EJEMPLO", "DE-2026-12-00431"));

            assertEquals(1, reporter.reportPending());
            assertEquals(0, reporter.reportPending());
            assertEquals(List.of("POST /api/v1/case-files/DE-2026-12-00431/conclusion k-toc"), asked);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void triesAgainWhileOficialiaFailsButNotForACaseFileItDoesNotHave() throws Exception {
        HttpServer server = oficialia();
        try {
            ConclusionReporter reporter = new ConclusionReporter(url(server), "k", () -> List.of("DE-2026-12-00431"));
            status.set(503);
            assertEquals(0, reporter.reportPending());
            status.set(200);
            assertEquals(1, reporter.reportPending());

            ConclusionReporter unknown = new ConclusionReporter(url(server), "k", () -> List.of("DE-2026-12-99999"));
            status.set(404);
            unknown.reportPending();
            unknown.reportPending();
            assertEquals(1, asked.stream().filter(line -> line.contains("99999")).count());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void withoutUrlOrKeyNothingIsSent() {
        ConclusionReporter reporter = new ConclusionReporter(null, "k", () -> List.of("DE-2026-12-00431"));
        assertFalse(reporter.isConfigured());
        assertEquals(0, reporter.reportPending());
    }
}
