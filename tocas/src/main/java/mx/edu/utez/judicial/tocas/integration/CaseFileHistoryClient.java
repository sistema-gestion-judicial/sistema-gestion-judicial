package mx.edu.utez.judicial.tocas.integration;

import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.tocas.model.Appeal;
import mx.edu.utez.judicial.tocas.model.FirstInstanceHistory;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Reads the first instance history of a case file from the other systems, with the contracts as they are:
 * <ul>
 *   <li>Oficialía: GET {OFICIALIA_API_URL}/api/v1/case-files/{number} with OFICIALIA_API_KEY (the same
 *       variables Tocas already uses to report conclusions).</li>
 *   <li>Audiencias: GET {AUDIENCIAS_API_URL}/api/v1/hearings?caseFileNumber= with AUDIENCIAS_API_KEY
 *       (Audiencias must list that key in its AUDIENCIAS_API_KEYS).</li>
 * </ul>
 * Read only, short timeouts and a one minute cache, so a system that is down never blocks the page.
 */
public final class CaseFileHistoryClient {
    private static final Logger LOG = Logger.getLogger(CaseFileHistoryClient.class.getName());
    private static final Pattern CASE_FILE = Pattern.compile("DE-\\d{4}-\\d{2}-\\d{5}");
    private static final Duration TIMEOUT = Duration.ofSeconds(3);
    private static final long CACHE_MILLIS = 60_000;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private static final Map<String, Cached> CACHE = new ConcurrentHashMap<>();

    private record Cached(long at, FirstInstanceHistory history) {}

    private final String oficialiaUrl = trimSlash(System.getenv("OFICIALIA_API_URL"));
    private final String oficialiaKey = System.getenv("OFICIALIA_API_KEY");
    private final String audienciasUrl = trimSlash(System.getenv("AUDIENCIAS_API_URL"));
    private final String audienciasKey = System.getenv("AUDIENCIAS_API_KEY");

    /** History of the toca's case file, read from Oficialía and Audiencias. */
    public FirstInstanceHistory history(Appeal appeal) {
        String number = appeal.getOriginFile() == null ? "" : appeal.getOriginFile().trim();
        if (!CASE_FILE.matcher(number).matches()) {
            return notLinked(number);
        }
        Cached c = CACHE.get(number);
        if (c != null && System.currentTimeMillis() - c.at() < CACHE_MILLIS) return c.history();
        FirstInstanceHistory h = new FirstInstanceHistory();
        h.setCaseFileNumber(number);
        h.setStatus(loadCaseFile(h, number));
        h.setHearingsStatus(loadHearings(h, number));
        // only successful answers are kept, so a system that comes back is read again on the next visit
        if (h.isOk() || h.isHearingsOk()) CACHE.put(number, new Cached(System.currentTimeMillis(), h));
        return h;
    }

    private String loadCaseFile(FirstInstanceHistory h, String number) {
        if (isBlank(oficialiaUrl) || isBlank(oficialiaKey)) return "NOT_CONFIGURED";
        try {
            HttpResponse<String> r = get(oficialiaUrl + "/api/v1/case-files/" + enc(number), oficialiaKey);
            if (r.statusCode() == 404) return "NOT_FOUND";
            if (r.statusCode() != 200) return "UNAVAILABLE";
            JsonNode d = ApiJson.MAPPER.readTree(r.body()).path("data");
            h.setCourtName(text(d.path("court").path("name")));
            h.setSubjectMatter(text(d.path("subjectMatter")));
            h.setReceivedDate(date(text(d.path("receivedDate"))));
            h.setAdmittedAt(dateTime(text(d.path("admittedAt"))));
            h.setHearingDesk(text(d.path("hearingDesk")));
            h.setPlaintiff(party(d.path("plaintiff"), "No identificado"));
            h.setDefendant(party(d.path("defendant"), "No identificado"));
            h.setLegalRepresentative(text(d.path("legalRepresentative")));
            JsonNode annex = d.path("annexCount");
            h.setAnnexCount(annex.isNumber() ? annex.asInt() : null);
            h.setFirstInstanceResolvedAt(dateTime(text(d.path("firstInstanceResolvedAt"))));
            h.setSecondInstanceAt(dateTime(text(d.path("secondInstanceAt"))));
            h.setChamberName(text(d.path("chamber").path("name")));
            return "OK";
        } catch (Exception e) {
            LOG.log(Level.INFO, "Oficialía did not answer for " + number + ": " + e.getMessage());
            return "UNAVAILABLE";
        }
    }

    private String loadHearings(FirstInstanceHistory h, String number) {
        if (isBlank(audienciasUrl) || isBlank(audienciasKey)) return "NOT_CONFIGURED";
        try {
            HttpResponse<String> r = get(audienciasUrl + "/api/v1/hearings?caseFileNumber=" + enc(number), audienciasKey);
            if (r.statusCode() != 200) return "UNAVAILABLE";
            for (JsonNode n : ApiJson.MAPPER.readTree(r.body()).path("data")) {
                FirstInstanceHistory.Item item = new FirstInstanceHistory.Item();
                item.setScheduledAt(dateTime(text(n.path("scheduledAt"))));
                item.setStatus(text(n.path("status")));
                item.setCourtroom(text(n.path("courtroom")));
                item.setDeskName(text(n.path("deskName")));
                h.getHearings().add(item);
            }
            return "OK";
        } catch (Exception e) {
            LOG.log(Level.INFO, "Audiencias did not answer for " + number + ": " + e.getMessage());
            return "UNAVAILABLE";
        }
    }

    private static HttpResponse<String> get(String url, String key) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(TIMEOUT)
                .header("X-Api-Key", key).header("Accept", "application/json").GET().build();
        return HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static FirstInstanceHistory notLinked(String number) {
        FirstInstanceHistory h = new FirstInstanceHistory();
        h.setCaseFileNumber(number);
        h.setStatus("NOT_LINKED");
        h.setHearingsStatus("NOT_LINKED");
        return h;
    }

    private static String party(JsonNode p, String unknown) {
        if (p.isMissingNode() || p.isNull()) return null;
        String name = text(p.path("name"));
        return p.path("identified").asBoolean(true) && !isBlank(name) ? name : unknown;
    }

    private static String text(JsonNode n) {
        if (n == null || n.isMissingNode() || n.isNull()) return null;
        String s = n.asString();
        return isBlank(s) ? null : s.trim();
    }

    private static LocalDate date(String s) {
        if (s == null) return null;
        try { return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s); } catch (RuntimeException e) { return null; }
    }

    private static LocalDateTime dateTime(String s) {
        if (s == null) return null;
        try { return LocalDateTime.parse(s); } catch (RuntimeException ignored) { }
        try { return OffsetDateTime.parse(s).toLocalDateTime(); } catch (RuntimeException ignored) { }
        LocalDate d = date(s);
        return d == null ? null : d.atStartOfDay();
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
    private static String trimSlash(String s) { return s == null ? null : s.replaceAll("/+$", ""); }
}
