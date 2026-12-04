package mx.edu.utez.judicial.peritos.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.common.api.ApiJson;

public class OficialiaClient implements CaseFileSource {

    private static final Logger LOG = Logger.getLogger(OficialiaClient.class.getName());
    private static final Duration CACHE_TIME = Duration.ofMinutes(5);
    private static final OficialiaClient INSTANCE = new OficialiaClient(System.getenv("OFICIALIA_API_URL"),
        System.getenv("OFICIALIA_API_KEY"));

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CaseFileResponse(OficialiaCaseFile data) {
    }

    private record Cached(Optional<OficialiaCaseFile> caseFile, Instant until) {
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();
    private final String baseUrl;
    private final String apiKey;

    public OficialiaClient(String baseUrl, String apiKey) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public static OficialiaClient getInstance() {
        return INSTANCE;
    }

    public boolean isConfigured() {
        return !baseUrl.isEmpty() && !apiKey.isEmpty();
    }

    @Override
    public Optional<OficialiaCaseFile> find(String caseFileNumber) {
        if (!isConfigured() || caseFileNumber == null) {
            return Optional.empty();
        }
        Cached cached = cache.get(caseFileNumber);
        if (cached != null && cached.until().isAfter(Instant.now())) {
            return cached.caseFile();
        }
        Optional<OficialiaCaseFile> found = fetch(caseFileNumber);
        cache.put(caseFileNumber, new Cached(found, Instant.now().plus(CACHE_TIME)));
        return found;
    }

    private Optional<OficialiaCaseFile> fetch(String caseFileNumber) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/v1/case-files/" + caseFileNumber))
            .header("X-Api-Key", apiKey)
            .header("Accept", "application/json")
            .timeout(Duration.ofSeconds(10))
            .GET()
            .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return Optional.ofNullable(ApiJson.MAPPER.readValue(response.body(), CaseFileResponse.class).data());
            }
            if (response.statusCode() != 404) {
                LOG.warning("Oficialía answered " + response.statusCode() + " for the case file " + caseFileNumber);
            }
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.WARNING, "Could not read the case file " + caseFileNumber + " from Oficialía", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return Optional.empty();
    }
}
