package mx.edu.utez.judicial.audiencias.client;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Another system of the project on a free local port, answering every request with the same response. */
public final class FakeService implements AutoCloseable {

    /** What one request brought. */
    public record Received(String method, String pathAndQuery, Map<String, List<String>> headers, String body) {

        public String header(String name) {
            return headers.entrySet().stream().filter(entry -> entry.getKey().equalsIgnoreCase(name))
                .map(entry -> entry.getValue().get(0)).findFirst().orElse(null);
        }
    }

    private final HttpServer server;
    private final List<Received> received = new ArrayList<>();
    private volatile int status = 200;
    private volatile String body = "{}";
    private volatile long delayMillis;
    /** Answers by path prefix; the longest prefix wins, and the default answer covers the rest. */
    private final Map<String, String[]> routes = new java.util.concurrent.ConcurrentHashMap<>();

    public FakeService() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getRawPath();
            String query = exchange.getRequestURI().getRawQuery();
            synchronized (received) {
                received.add(new Received(exchange.getRequestMethod(), query == null ? path : path + "?" + query,
                    Map.copyOf(exchange.getRequestHeaders()),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            }
            try {
                Thread.sleep(delayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            String[] route = routes.entrySet().stream()
                .filter(entry -> (exchange.getRequestMethod() + " " + path).startsWith(entry.getKey()))
                .max(java.util.Comparator.comparingInt(entry -> entry.getKey().length()))
                .map(Map.Entry::getValue).orElse(new String[] {String.valueOf(status), body});
            byte[] bytes = route[1].getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(Integer.parseInt(route[0]), bytes.length == 0 ? -1 : bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
    }

    /** For example route("POST /api/v1/expert-requests", 201, "{...}"). */
    public FakeService route(String methodAndPathPrefix, int status, String body) {
        routes.put(methodAndPathPrefix, new String[] {String.valueOf(status), body});
        return this;
    }

    public List<Received> all() {
        synchronized (received) {
            return List.copyOf(received);
        }
    }

    public FakeService answering(int status, String body) {
        this.status = status;
        this.body = body;
        return this;
    }

    public FakeService slowerThan(long millis) {
        this.delayMillis = millis;
        return this;
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public Received last() {
        synchronized (received) {
            return received.get(received.size() - 1);
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
