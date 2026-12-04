package mx.edu.utez.judicial.peritos.client;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.common.api.ApiJson;
import tools.jackson.databind.JsonNode;

/**
 * Reads the hearings of a case file from Audiencias (contracts/audiencias.yaml), with AUDIENCIAS_API_URL and
 * AUDIENCIAS_API_KEY. Answers are kept one minute so moving between the tabs of a case file does not ask again.
 */
public class AudienciasClient {

    private static final Logger LOG = Logger.getLogger(AudienciasClient.class.getName());
    private static final Duration CACHE_TIME = Duration.ofMinutes(1);
    private static final AudienciasClient INSTANCE = new AudienciasClient(System.getenv("AUDIENCIAS_API_URL"),
        System.getenv("AUDIENCIAS_API_KEY"));

    private record Cached(List<AudienciasHearing> hearings, Instant until) {
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();
    private final String baseUrl;
    private final String apiKey;

    public AudienciasClient(String baseUrl, String apiKey) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public static AudienciasClient getInstance() {
        return INSTANCE;
    }

    public boolean isConfigured() {
        return !baseUrl.isEmpty() && !apiKey.isEmpty();
    }

    /** The hearings by date; empty when Audiencias is not configured or does not answer. */
    public Optional<List<AudienciasHearing>> hearings(String caseFileNumber) {
        if (!isConfigured() || caseFileNumber == null) {
            return Optional.empty();
        }
        Cached cached = cache.get(caseFileNumber);
        if (cached != null && cached.until().isAfter(Instant.now())) {
            return Optional.of(cached.hearings());
        }
        Optional<List<AudienciasHearing>> found = fetch(caseFileNumber);
        found.ifPresent(hearings -> cache.put(caseFileNumber, new Cached(hearings, Instant.now().plus(CACHE_TIME))));
        return found;
    }

    private Optional<List<AudienciasHearing>> fetch(String caseFileNumber) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/v1/hearings?caseFileNumber="
                + URLEncoder.encode(caseFileNumber, StandardCharsets.UTF_8)))
            .header("X-Api-Key", apiKey)
            .header("Accept", "application/json")
            .timeout(Duration.ofSeconds(5))
            .GET()
            .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                LOG.warning("Audiencias answered " + response.statusCode() + " for the hearings of " + caseFileNumber);
                return Optional.empty();
            }
            List<AudienciasHearing> hearings = new ArrayList<>();
            for (JsonNode node : ApiJson.MAPPER.readTree(response.body()).path("data")) {
                JsonNode date = node.path("scheduledAt");
                hearings.add(new AudienciasHearing(date.isNull() || date.isMissingNode() ? null
                    : LocalDateTime.parse(date.asString()), node.path("status").asString(""),
                    text(node, "courtroom"), text(node, "deskName")));
            }
            return Optional.of(hearings);
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.WARNING, "Could not read the hearings of " + caseFileNumber + " from Audiencias", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return Optional.empty();
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asString();
    }
}
