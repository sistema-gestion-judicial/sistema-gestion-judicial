package mx.edu.utez.judicial.tocas.db;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.common.db.DatabaseConfig;
import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcAuditDao;
import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcPonenciaDao;
import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcResolutionDao;
import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcSalaDao;
import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcTocaDao;
import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcUserDao;
import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcVisualConfigDao;
import mx.edu.utez.judicial.tocas.domain.TocasException;

/**
 * Central access to the sgj_tocas database. Reads TOCAS_DB_URL, TOCAS_DB_USER and TOCAS_DB_PASSWORD.
 * If any is missing the module still starts (no crash): the JSON APIs answer 503 DATABASE_NOT_CONFIGURED.
 */
public final class TocasDaos {
    private static final Logger LOG = Logger.getLogger(TocasDaos.class.getName());
    private static final Database DATABASE = create();
    private static volatile boolean ready;

    private TocasDaos() {}

    private static Database create() {
        Optional<DatabaseConfig> config = DatabaseConfig.fromEnvironment("TOCAS");
        if (config.isEmpty()) {
            LOG.warning("TOCAS_DB_URL no está configurada: el módulo arranca SIN base de datos (APIs responden 503).");
            return null;
        }
        List<String> missing = new ArrayList<>();
        if (config.get().getUser() == null) missing.add("TOCAS_DB_USER");
        if (config.get().getPassword() == null) missing.add("TOCAS_DB_PASSWORD");
        if (!missing.isEmpty()) {
            LOG.warning("Faltan variables de entorno " + missing + ": el módulo arranca SIN base de datos (APIs responden 503).");
            return null;
        }
        try {
            return new Database(config.get());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "No se pudo inicializar el driver JDBC: " + e.getMessage(), e);
            return null;
        }
    }

    /** The database when the three variables are set (migrations may not have run yet). */
    public static Optional<Database> configured() { return Optional.ofNullable(DATABASE); }

    public static boolean isReady() { return ready && DATABASE != null; }

    static void markReady() { ready = true; }

    public static void markReadyAfterMigration() { markReady(); }

    private static Database db() {
        if (!isReady()) {
            throw new TocasException(503, "DATABASE_NOT_CONFIGURED",
                "La base de datos sgj_tocas no está disponible. Revise TOCAS_DB_URL, TOCAS_DB_USER y TOCAS_DB_PASSWORD.");
        }
        return DATABASE;
    }

    public static void requireReady() { db(); }

    public static JdbcUserDao users() { return new JdbcUserDao(db()); }
    public static JdbcSalaDao salas() { return new JdbcSalaDao(db()); }
    public static JdbcTocaDao tocas() { return new JdbcTocaDao(db()); }
    public static JdbcPonenciaDao ponencias() { return new JdbcPonenciaDao(db()); }
    public static JdbcResolutionDao resolutions() { return new JdbcResolutionDao(db()); }
    public static JdbcVisualConfigDao visualConfig() { return new JdbcVisualConfigDao(db()); }
    public static JdbcAuditDao audit() { return new JdbcAuditDao(db()); }
}
