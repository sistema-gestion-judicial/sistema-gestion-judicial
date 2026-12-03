package mx.edu.utez.judicial.peritos.listener;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Logger;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.common.db.SqlMigrator;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;

@WebListener
public class DatabaseStartupListener implements ServletContextListener {

    public static final List<String> MIGRATIONS = List.of(
        "V001__create_experts.sql",
        "V002__create_expert_documents.sql",
        "V003__create_expert_status_changes.sql",
        "V004__create_audit_log.sql",
        "V005__create_expert_requests.sql",
        "V006__create_assignment_history.sql",
        "V007__create_users.sql",
        "V008__create_expert_reports.sql",
        "V009__add_notices_seen_at.sql",
        "V010__add_expert_document_kind.sql");

    private static final Logger LOG = Logger.getLogger(DatabaseStartupListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        PeritosDaos.database().ifPresentOrElse(this::migrate,
            () -> LOG.info("PERITOS_DB_URL is not set: using in-memory data"));
        new InitialAccounts(PeritosDaos.users(), System::getenv).createIfEmpty();
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        PeritosDaos.database().ifPresent(database -> {
            if (database instanceof AutoCloseable pool) {
                try {
                    pool.close();
                } catch (Exception e) {
                    LOG.warning("Could not close the database connections: " + e.getMessage());
                }
            }
        });
    }

    private void migrate(Database database) {
        try {
            new SqlMigrator(database, getClass().getClassLoader()).migrate("db/migration", MIGRATIONS);
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("Could not prepare the peritos database", e);
        }
    }
}
