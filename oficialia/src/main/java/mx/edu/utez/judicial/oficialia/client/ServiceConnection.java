package mx.edu.utez.judicial.oficialia.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

/**
 * JSON over HTTP with another system of the project, following contracts/README.md: the key goes in
 * X-Api-Key and errors come as {"error": {"code": ...}}. Any answer that is not a 2xx, a timeout or a
 * connection that fails is a {@link ServiceUnavailableException}, so the caller keeps its pending state.
 */
public class ServiceConnection {

    static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final String system;
    private final String baseUrl;
    private final String apiKey;
    private final HttpClient http;

    public ServiceConnection(String system, String baseUrl, String apiKey) {
        this.system = system;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    }

    /**
     * The connection set by {@code <prefix>_URL} and {@code <prefix>_API_KEY}; empty when there is no URL, so the
     * sample client is used instead.
     */
    public static Optional<ServiceConnection> fromEnvironment(String system, String prefix,
                                                              Function<String, String> env) {
        String url = env.apply(prefix + "_URL");
        if (url == null || url.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new ServiceConnection(system, url.trim(), env.apply(prefix + "_API_KEY")));
    }

    public JsonNode get(String pathAndQuery) {
        return send(request(pathAndQuery).GET());
    }

    public JsonNode post(String path, Object body, Map<String, String> headers) {
        HttpRequest.Builder request = request(path)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(ApiJson.write(body), StandardCharsets.UTF_8));
        headers.forEach(request::header);
        return send(request);
    }

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
            .timeout(TIMEOUT)
            .header("Accept", "application/json");
        if (apiKey != null && !apiKey.isBlank()) {
            request.header("X-Api-Key", apiKey);
        }
        return request;
    }

    private JsonNode send(HttpRequest.Builder request) {
        HttpResponse<String> response;
        try {
            response = http.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ServiceUnavailableException("The " + system + " system did not answer", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceUnavailableException("Interrupted while waiting for the " + system + " system", e);
        }
        int status = response.statusCode();
        if (status < 200 || status > 299) {
            throw new ServiceUnavailableException("The " + system + " system answered " + status + " "
                + errorCode(response.body()));
        }
        try {
            return ApiJson.MAPPER.readTree(response.body().isEmpty() ? "{}" : response.body());
        } catch (JacksonException e) {
            throw new ServiceUnavailableException("The " + system + " system answered something that is not JSON",
                e);
        }
    }

    private static String errorCode(String body) {
        try {
            return ApiJson.MAPPER.readTree(body).path("error").path("code").asString("");
        } catch (JacksonException | IllegalArgumentException e) {
            return "";
        }
    }
}
