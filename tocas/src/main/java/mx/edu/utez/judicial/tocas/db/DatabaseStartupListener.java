package mx.edu.utez.judicial.tocas.db;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.List;

/** Prepares MySQL when the app starts (migrations + seed from MemoryStore). Never crashes the deployment. */
@WebListener
public class DatabaseStartupListener implements ServletContextListener {

    static final List<String> MIGRATIONS = List.of("V001__create_tocas_tables.sql", "V002__ui_model_and_hybrid_seed.sql",
        "V003__add_sala_districts.sql", "V004__add_must_change_password.sql",
        "V005__all_subject_matters.sql");

    @Override
    public void contextInitialized(ServletContextEvent event) {
        Persistence.bootstrap();
    }
}
