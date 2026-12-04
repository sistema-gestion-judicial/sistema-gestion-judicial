package mx.edu.utez.judicial.audiencias.listener;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.time.LocalDate;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.audiencias.client.HttpCaseFileClient;
import mx.edu.utez.judicial.audiencias.client.OficialiaSettings;
import mx.edu.utez.judicial.audiencias.client.OficialiaUnavailableException;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.service.CaseSyncService;

/**
 * Asks Oficialía every few minutes for admitted case files and creates the cases that are new.
 *
 * <p>Settings (environment): OFICIALIA_API_URL and OFICIALIA_API_KEY are required, or nothing runs;
 * AUDIENCIAS_SYNC_ENABLED=false turns it off; AUDIENCIAS_SYNC_MINUTES (default 2) is the pause between
 * runs; AUDIENCIAS_SYNC_LOOKBACK_DAYS (default 3) is how many days back each run reads. Oficialía filters
 * by day, not by time, and the sync is safe to repeat, so no "last run" has to be remembered. Use a large
 * lookback (for example 365) for the first run on a database that already has case files in Oficialía.
 */
@WebListener
public class CaseSyncListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(CaseSyncListener.class.getName());
    private static final long FIRST_DELAY_SECONDS = 60; // the migrations have run by then
    private static final int DEFAULT_MINUTES = 2;
    private static final int DEFAULT_LOOKBACK_DAYS = 3;

    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        if ("false".equalsIgnoreCase(System.getenv("AUDIENCIAS_SYNC_ENABLED"))) {
            LOG.info("Case sync with Oficialía is turned off (AUDIENCIAS_SYNC_ENABLED=false)");
            return;
        }
        if (HearingsDaos.database().isEmpty()) {
            LOG.info("AUDIENCIAS_DB_URL is not set: case sync with Oficialía does not run");
            return;
        }
        OficialiaSettings settings = OficialiaSettings.fromEnvironment().orElse(null);
        if (settings == null) {
            LOG.warning("OFICIALIA_API_URL or OFICIALIA_API_KEY is not set: case sync with Oficialía does not run");
            return;
        }
        CaseSyncService service = new CaseSyncService(new HttpCaseFileClient(settings),
            HearingsDaos.caseDao(), HearingsDaos.hearingDao(), HearingsDaos.deskDao());
        int minutes = positiveInt("AUDIENCIAS_SYNC_MINUTES", DEFAULT_MINUTES);
        int lookbackDays = positiveInt("AUDIENCIAS_SYNC_LOOKBACK_DAYS", DEFAULT_LOOKBACK_DAYS);

        scheduler = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "case-sync");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleWithFixedDelay(() -> run(service, lookbackDays), FIRST_DELAY_SECONDS,
            minutes * 60L, TimeUnit.SECONDS);
        LOG.info(() -> "Case sync with Oficialía every " + minutes + " min, reading the last " + lookbackDays
            + " days");
    }

    /** Any failure is only logged: an exception would stop the next runs. */
    static void run(CaseSyncService service, int lookbackDays) {
        try {
            CaseSyncService.SyncResult result = service.sync(LocalDate.now().minusDays(lookbackDays));
            if (result.created() > 0 || result.hearingsCreated() > 0 || result.failed() > 0
                || result.unknownDesk() > 0) {
                LOG.info(() -> "Case sync: " + result);
            }
        } catch (OficialiaUnavailableException e) {
            LOG.log(Level.WARNING, "Case sync skipped: " + e.getMessage(), e.getCause());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Case sync failed", e);
        }
    }

    private static int positiveInt(String name, int fallback) {
        try {
            int value = Integer.parseInt(System.getenv(name).trim());
            return value > 0 ? value : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }
}
