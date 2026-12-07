package mx.edu.utez.judicial.peritos.client;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.peritos.model.ExpertReport;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.ReportEvidence;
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

    /** Pushes an issued expert report and its PDF evidences to Audiencias ({@code POST /api/v1/expert-reports}). */
    public boolean sendReport(ExpertRequest expertRequest, ExpertReport report) {
        if (!isConfigured() || expertRequest == null || report == null || report.isDraft()) {
            return false;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("folio", expertRequest.getFolio());
        body.put("caseFileNumber", expertRequest.getCaseFileNumber());
        if (report.getIssuedAt() != null) {
            body.put("issuedAt", report.getIssuedAt().withNano(0).toString());
        }
        body.put("methodology", report.getMethodology());
        body.put("answers", report.getAnswers());
        body.put("conclusion", report.getConclusion());

        List<Map<String, String>> evidences = new ArrayList<>();
        for (ReportEvidence ev : report.getEvidence()) {
            if (ev.getStoredPath() == null || ev.getStoredPath().isBlank()) {
                continue;
            }
            try {
                byte[] bytes = Files.readAllBytes(Path.of(ev.getStoredPath()));
                evidences.add(Map.of(
                    "fileName", ev.getFileName() == null ? "evidencia.pdf" : ev.getFileName(),
                    "contentBase64", Base64.getEncoder().encodeToString(bytes)));
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Could not read evidence file " + ev.getStoredPath(), e);
            }
        }
        if (!evidences.isEmpty()) {
            body.put("evidences", evidences);
        }

        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/v1/expert-reports"))
            .header("X-Api-Key", apiKey)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .timeout(Duration.ofSeconds(10))
            .POST(HttpRequest.BodyPublishers.ofString(ApiJson.write(body), StandardCharsets.UTF_8))
            .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return true;
            }
            LOG.warning("Audiencias answered " + response.statusCode() + " when pushing report "
                + expertRequest.getFolio());
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.WARNING, "Could not push report " + expertRequest.getFolio() + " to Audiencias", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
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
