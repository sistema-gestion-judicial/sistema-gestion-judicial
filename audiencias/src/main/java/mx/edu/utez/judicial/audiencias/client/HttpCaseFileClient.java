package mx.edu.utez.judicial.audiencias.client;


import mx.edu.utez.judicial.audiencias.model.OficialiaCaseFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Reads GET {OFICIALIA_API_URL}/api/v1/case-files with the system's X-Api-Key. */
public class HttpCaseFileClient implements CaseFileClient {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final OficialiaSettings settings;
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    public HttpCaseFileClient(OficialiaSettings settings) {
        this.settings = settings;
    }

    @Override
    public List<OficialiaCaseFile> fetchAdmittedSince(LocalDate since) {
        String url = settings.baseUrl() + "/api/v1/case-files"
            + (since == null ? "" : "?admittedSince=" + since);
        HttpResponse<String> response;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("X-Api-Key", settings.apiKey())
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OficialiaUnavailableException("The request to Oficialía was interrupted", e);
        } catch (IOException | IllegalArgumentException e) {
            throw new OficialiaUnavailableException("Could not reach Oficialía at " + settings.baseUrl(), e);
        }
        if (response.statusCode() == 401) {
            throw new OficialiaUnavailableException("Oficialía rejected the API key (401): check OFICIALIA_API_KEY");
        }
        if (response.statusCode() != 200) {
            throw new OficialiaUnavailableException("Oficialía answered " + response.statusCode()
                + " to GET /api/v1/case-files");
        }
        return parse(response.body());
    }

    /** Turns the body {"data": [...], "count": n} into case files. */
    static List<OficialiaCaseFile> parse(String body) {
        JsonNode data;
        try {
            data = MAPPER.readTree(body).path("data");
        } catch (RuntimeException e) {
            throw new OficialiaUnavailableException("Oficialía answered something that is not JSON", e);
        }
        if (!data.isArray()) {
            throw new OficialiaUnavailableException("Oficialía's answer has no \"data\" list");
        }
        List<OficialiaCaseFile> caseFiles = new ArrayList<>();
        for (JsonNode item : data) {
            caseFiles.add(new OficialiaCaseFile(
                text(item.path("caseFileNumber")),
                text(item.path("court").path("code")),
                text(item.path("court").path("name")),
                text(item.path("subjectMatter")),
                text(item.path("hearingDesk")),
                text(item.path("plaintiff").path("name")),
                text(item.path("defendant").path("name"))));
        }
        return caseFiles;
    }

    private static String text(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        String value = node.asString();
        return value == null || value.isBlank() ? null : value.trim();
    }
}

