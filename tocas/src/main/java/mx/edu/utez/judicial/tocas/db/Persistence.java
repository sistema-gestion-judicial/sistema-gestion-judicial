package mx.edu.utez.judicial.tocas.db;

import java.sql.SQLException;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.common.db.SqlMigrator;
import mx.edu.utez.judicial.tocas.domain.TocasException;

/**
 * Single switch between MySQL (default) and MemoryStore (RAM fallback).
 * MySQL is used while it is configured, migrated and reachable. If it is missing or fails, every DAO answers from RAM
 * without raising errors, and MySQL is probed again every few seconds so it is picked up as soon as Docker is back.
 * Data written in RAM while MySQL was down is not copied back to MySQL.
 */
public final class Persistence {
    private static final Logger LOG = Logger.getLogger(Persistence.class.getName());
    private static final long RETRY_MS = 10_000L;
    private static final Object LOCK = new Object();
    private static volatile boolean degraded;
    private static volatile long lastAttempt;

    private Persistence() {}

    /** True when this request must be served by MySQL. */
    public static boolean isMySql() {
        if (TocasDaos.configured().isEmpty()) return false;
        if (!TocasDaos.isReady()) return retryBootstrap();
        if (!degraded) return true;
        return retryRecover();
    }

    public static String mode() { return isMySql() ? "MYSQL" : "RAM"; }

    /** Used by the JSON API: it needs MySQL, so in RAM mode it answers a clean 503 (never a 500). */
    public static void requireMySql() {
        if (!isMySql()) {
            throw new TocasException(503, "PERSISTENCE_RAM_MODE",
                "El sistema opera en Modo Respaldo (RAM): esta API requiere MySQL activo.");
        }
    }

    public static <T> T call(Supplier<T> mysql, Supplier<T> ram) {
        if (isMySql()) {
            try {
                return mysql.get();
            } catch (DataAccessException e) {
                if (!isUnavailable(e)) throw e;
                reportFailure(e);
            }
        }
        return ram.get();
    }

    public static void run(Runnable mysql, Runnable ram) {
        call(() -> { mysql.run(); return Boolean.TRUE; }, () -> { ram.run(); return Boolean.TRUE; });
    }

    /** Connection-level failure (or MySQL not answering). Plain SQL errors with MySQL up are real bugs and are not hidden. */
    public static boolean isUnavailable(DataAccessException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException se && se.getSQLState() != null && se.getSQLState().startsWith("08")) return true;
        }
        return !probe();
    }

    public static void reportFailure(Throwable cause) {
        synchronized (LOCK) {
            if (degraded) return;
            degraded = true;
            lastAttempt = System.currentTimeMillis();
            LOG.log(Level.WARNING, "MySQL no disponible, se activa el Modo Respaldo (RAM): " + root(cause).getMessage());
        }
    }

    /** Migrations + seed. Called at startup and again whenever MySQL shows up later. Never throws. */
    public static void bootstrap() {
        synchronized (LOCK) {
            lastAttempt = System.currentTimeMillis();
            Optional<Database> cfg = TocasDaos.configured();
            if (cfg.isEmpty()) {
                LOG.warning("Base de datos de Tocas no configurada (TOCAS_DB_*): el sistema opera en Modo Respaldo (RAM).");
                return;
            }
            Database db = cfg.get();
            try {
                if (!db.isReachable()) {
                    LOG.warning("MySQL no responde: el sistema opera en Modo Respaldo (RAM).");
                    return;
                }
                new SqlMigrator(db, Persistence.class.getClassLoader()).migrate("db/migration", DatabaseStartupListener.MIGRATIONS);
                // The demo data (with published passwords) goes in only when asked, never in production
                if (TocasSeed.sampleDataWanted(System::getenv)) {
                    TocasSeed.syncFromMemoryStore(db);
                } else {
                    LOG.info("Sin datos de ejemplo (TOCAS_SAMPLE_DATA no es true). El administrador de Tocas se da de alta "
                        + "desde Oficialía, en Administradores de sistemas.");
                }
                TocasDaos.markReadyAfterMigration();
                degraded = false;
                LOG.info("BD: MySQL lista (migraciones aplicadas y datos semilla sincronizados).");
            } catch (Exception e) {
                LOG.log(Level.WARNING, "No se pudo preparar MySQL, se mantiene el Modo Respaldo (RAM): " + root(e).getMessage(), e);
            }
        }
    }

    private static boolean retryBootstrap() {
        if (System.currentTimeMillis() - lastAttempt < RETRY_MS) return false;
        synchronized (LOCK) {
            if (TocasDaos.isReady()) return !degraded;
            if (System.currentTimeMillis() - lastAttempt < RETRY_MS) return false;
            bootstrap();
            return TocasDaos.isReady();
        }
    }

    private static boolean retryRecover() {
        if (System.currentTimeMillis() - lastAttempt < RETRY_MS) return false;
        synchronized (LOCK) {
            if (!degraded) return true;
            if (System.currentTimeMillis() - lastAttempt < RETRY_MS) return false;
            lastAttempt = System.currentTimeMillis();
            if (probe()) {
                bootstrap();
                return !degraded;
            }
            return false;
        }
    }

    private static boolean probe() {
        try {
            return TocasDaos.configured().map(Database::isReachable).orElse(false);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static Throwable root(Throwable t) {
        Throwable c = t;
        while (c.getCause() != null && c.getCause() != c) c = c.getCause();
        return c;
    }
}
