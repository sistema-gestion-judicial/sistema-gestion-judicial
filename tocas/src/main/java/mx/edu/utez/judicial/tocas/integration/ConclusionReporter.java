package mx.edu.utez.judicial.tocas.integration;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Tells Oficialía that a case file concluded when its toca concludes (DFR 3.6):
 * POST {OFICIALIA_API_URL}/api/v1/case-files/{number}/conclusion with OFICIALIA_API_KEY.
 * Every concluded toca is checked right after concluding one and every 5 minutes, so a conclusion Oficialía
 * missed while it was down reaches it later. Oficialía keeps the first date when it hears the same news again.
 */
public final class ConclusionReporter {

    private static final Logger LOG = Logger.getLogger(ConclusionReporter.class.getName());
    private static final Pattern CASE_FILE = Pattern.compile("DE-\\d{4}-\\d{2}-\\d{5}");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static volatile ConclusionReporter instance;

    private final String baseUrl;
    private final String apiKey;
    private final Supplier<List<String>> concludedCaseFiles;
    /** Case files Oficialía already answered for, so they are not sent again until the next restart. */
    private final Set<String> done = ConcurrentHashMap.newKeySet();
    private ScheduledExecutorService scheduler;

    public ConclusionReporter(String baseUrl, String apiKey, Supplier<List<String>> concludedCaseFiles) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.concludedCaseFiles = concludedCaseFiles;
    }

    public static void install(ConclusionReporter reporter) {
        instance = reporter;
    }

    /** After a toca concludes: report it now, without making the magistrate wait. */
    public static void reportSoon() {
        ConclusionReporter reporter = instance;
        if (reporter != null && reporter.scheduler != null) {
            reporter.scheduler.execute(reporter::reportPending);
        }
    }

    public boolean isConfigured() {
        return !baseUrl.isEmpty() && !apiKey.isEmpty();
    }

    public void start() {
        if (!isConfigured()) {
            LOG.info("OFICIALIA_API_URL or OFICIALIA_API_KEY is not set: Oficialía will not hear about concluded tocas");
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "tocas-conclusions");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleWithFixedDelay(this::reportPending, 30, 300, TimeUnit.SECONDS);
    }

    public void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    /** Sends the conclusions Oficialía has not answered yet; returns how many it took. */
    public int reportPending() {
        if (!isConfigured()) {
            return 0;
        }
        int sent = 0;
        try {
            for (String number : concludedCaseFiles.get()) {
                if (number != null && CASE_FILE.matcher(number).matches() && !done.contains(number) && report(number)) {
                    sent++;
                }
            }
        } catch (RuntimeException e) {
            LOG.warning("Could not read the concluded tocas: " + e.getMessage());
        }
        return sent;
    }

    private boolean report(String number) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/v1/case-files/" + number + "/conclusion"))
            .header("X-Api-Key", apiKey)
            .header("Accept", "application/json")
            .timeout(Duration.ofSeconds(10))
            .POST(HttpRequest.BodyPublishers.noBody())
            .build();
        try {
            int status = HTTP.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status >= 200 && status < 300) {
                done.add(number);
                return true;
            }
            if (status == 404) {
                // Not a case file of Oficialía (for example the sample tocas): nothing to tell
                done.add(number);
                return false;
            }
            LOG.warning("Oficialía answered " + status + " to the conclusion of " + number);
        } catch (IOException e) {
            LOG.warning("Oficialía did not answer the conclusion of " + number + ": " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
    }
}
