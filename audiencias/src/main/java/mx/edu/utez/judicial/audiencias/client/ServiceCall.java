package mx.edu.utez.judicial.audiencias.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.function.Function;
import mx.edu.utez.judicial.common.api.ApiJson;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

/**
 * JSON calls to another system of the judicial body, with its X-Api-Key. Every failure (no answer, a status that
 * is not 2xx, a body that is not JSON) becomes a {@link ServiceException}, so the caller decides how to go on.
 */
public class ServiceCall {

    static final Duration TIMEOUT = Duration.ofSeconds(5);

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    private final String system;
    private final String baseUrl;
    private final String apiKey;

    public ServiceCall(String system, String baseUrl, String apiKey) {
        this.system = system;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
    }

    /** The call set by {@code <prefix>_API_URL} and {@code <prefix>_API_KEY}; empty when there is no URL. */
    public static Optional<ServiceCall> fromEnvironment(String system, String prefix, Function<String, String> env) {
        String url = env.apply(prefix + "_API_URL");
        if (url == null || url.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new ServiceCall(system, url.trim(), env.apply(prefix + "_API_KEY")));
    }

    public String system() {
        return system;
    }

    public JsonNode get(String pathAndQuery) {
        return send(request(pathAndQuery).GET());
    }

    public JsonNode post(String path, Object body) {
        return send(request(path)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(ApiJson.write(body), StandardCharsets.UTF_8)));
    }

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
            .timeout(TIMEOUT)
            .header("Accept", "application/json");
        if (apiKey != null && !apiKey.isBlank()) {
            request.header("X-Api-Key", apiKey.trim());
        }
        return request;
    }

    private JsonNode send(HttpRequest.Builder request) {
        HttpResponse<String> response;
        try {
            response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ServiceException(system, 0, "", system + " no respondió");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException(system, 0, "", "Se interrumpió la llamada a " + system);
        }
        JsonNode body;
        try {
            body = ApiJson.MAPPER.readTree(response.body() == null || response.body().isBlank() ? "{}" : response.body());
        } catch (JacksonException e) {
            throw new ServiceException(system, response.statusCode(), "", system + " respondió algo que no es JSON");
        }
        if (response.statusCode() < 200 || response.statusCode() > 299) {
            JsonNode error = body.path("error");
            throw new ServiceException(system, response.statusCode(), error.path("code").asString(""),
                system + " respondió " + response.statusCode() + " " + error.path("message").asString(""));
        }
        return body;
    }
}
