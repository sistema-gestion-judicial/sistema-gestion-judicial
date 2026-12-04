package mx.edu.utez.judicial.tocas.integration;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import mx.edu.utez.judicial.tocas.dao.AppealDao;

/** Starts the report of concluded tocas to Oficialía. */
@WebListener
public class IntegrationListener implements ServletContextListener {

    private ConclusionReporter reporter;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        AppealDao appeals = new AppealDao();
        reporter = new ConclusionReporter(System.getenv("OFICIALIA_API_URL"), System.getenv("OFICIALIA_API_KEY"),
            appeals::concludedOriginFiles);
        ConclusionReporter.install(reporter);
        reporter.start();
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (reporter != null) {
            reporter.stop();
        }
    }
}
