package mx.edu.utez.judicial.oficialia.listener;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.oficialia.service.RulingService;

/**
 * Asks the hearings service again, every few minutes, for the desks still pending, so a case file gets its
 * desk as soon as that service answers (DFR 3.5).
 */
@WebListener
public class PendingDeskListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(PendingDeskListener.class.getName());
    private static final long FIRST_DELAY_MINUTES = 1;
    private static final long EVERY_MINUTES = 5;

    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        scheduler = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "pending-desks");
            thread.setDaemon(true);
            return thread;
        });
        RulingService rulingService = new RulingService();
        scheduler.scheduleWithFixedDelay(() -> assignPendingDesks(rulingService), FIRST_DELAY_MINUTES,
            EVERY_MINUTES, TimeUnit.MINUTES);
    }

    /** Any failure is only logged: an exception would stop the next tries. */
    static void assignPendingDesks(RulingService rulingService) {
        try {
            int assigned = rulingService.assignPendingDesks();
            if (assigned > 0) {
                LOG.info(() -> "Assigned " + assigned + " pending hearing desks");
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Could not assign the pending hearing desks", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }
}
