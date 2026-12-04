package mx.edu.utez.judicial.audiencias.dao;

import java.util.Optional;
import mx.edu.utez.judicial.audiencias.dao.cases.CaseDao;
import mx.edu.utez.judicial.audiencias.dao.cases.JdbcCaseDao;
import mx.edu.utez.judicial.audiencias.dao.desk.DeskDao;
import mx.edu.utez.judicial.audiencias.dao.desk.JdbcDeskDao;
import mx.edu.utez.judicial.audiencias.dao.hearing.HearingDao;
import mx.edu.utez.judicial.audiencias.dao.hearing.JdbcHearingDao;
import mx.edu.utez.judicial.audiencias.dao.user.JdbcUserDao;
import mx.edu.utez.judicial.audiencias.dao.user.UserDao;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.common.db.DatabaseConfig;

/**
 * Provides centralized access to the Audiences database and its DAOs.
 * Reads the environment variables AUDIENCIAS_DB_URL, AUDIENCIAS_DB_USER, and AUDIENCIAS_DB_PASSWORD.
 */
public final class HearingsDaos {

    private static final Optional<Database> DATABASE =
        DatabaseConfig.fromEnvironment("AUDIENCIAS").map(Database::new);

    private static final UserDao USER_DAO = DATABASE
        .<UserDao>map(JdbcUserDao::new)
        .orElse(null);

    private static final CaseDao CASE_DAO = DATABASE
        .<CaseDao>map(JdbcCaseDao::new)
        .orElse(null);

    private static final HearingDao HEARING_DAO = DATABASE
        .<HearingDao>map(JdbcHearingDao::new)
        .orElse(null);

    private static final DeskDao DESK_DAO = DATABASE
        .<DeskDao>map(JdbcDeskDao::new)
        .orElse(null);

    private HearingsDaos() {
    }

    /**Returns the database instance when AUDIENCIAS_DB_URL is configured. */
    public static Optional<Database> database() {
        return DATABASE;
    }

    /**Returns the user DAO connected to MySQL. */
    public static UserDao userDao() {
        if (USER_DAO == null) {
            throw new IllegalStateException("AUDIENCIAS_DB_URL is not configured.");
        }
        return USER_DAO;
    }

    /**Returns the case DAO connected to MySQL. */
    public static CaseDao caseDao() {
        return require(CASE_DAO);
    }

    /**Returns the hearing DAO connected to MySQL. */
    public static HearingDao hearingDao() {
        return require(HEARING_DAO);
    }

    /**Returns the desk DAO connected to MySQL. */
    public static DeskDao deskDao() {
        return require(DESK_DAO);
    }

    private static <T> T require(T dao) {
        if (dao == null) {
            throw new IllegalStateException("AUDIENCIAS_DB_URL is not configured.");
        }
        return dao;
    }
}

