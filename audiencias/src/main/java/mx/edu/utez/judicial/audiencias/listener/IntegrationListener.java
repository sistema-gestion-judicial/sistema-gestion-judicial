package mx.edu.utez.judicial.audiencias.listener;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.audiencias.service.Integrations;

/**
 * Every 5 minutes (the first time 30 seconds after startup): imports the case files of Oficialía, sends the
 * expert requests that are still pending, brings back the news and reports from Peritos, and tells Oficialía
 * the first-instance resolutions it did not get.
 * A system that does not answer only waits for the next round.
 */
@WebListener
public class IntegrationListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(IntegrationListener.class.getName());
    private static final long FIRST_RUN_SECONDS = 30;
    private static final long EVERY_SECONDS = 300;

    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        if (Integrations.cases().isEmpty()) {
            LOG.info("AUDIENCIAS_DB_URL is not configured: no synchronization with Oficialía and Peritos");
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "audiencias-integrations");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleWithFixedDelay(IntegrationListener::runOnce, FIRST_RUN_SECONDS, EVERY_SECONDS,
            TimeUnit.SECONDS);
    }

    static void runOnce() {
        Integrations.cases().ifPresent(cases -> {
            try {
                cases.importAll();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Case files not imported this round: " + e.getMessage());
            }
        });
        Integrations.resolutions().ifPresent(resolutions -> {
            try {
                resolutions.reportPending();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Resolutions not reported this round: " + e.getMessage());
            }
        });
        Integrations.expertRequests().ifPresent(requests -> {
            try {
                requests.synchronize();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Expert requests not synchronized this round: " + e.getMessage());
            }
        });
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }
}
