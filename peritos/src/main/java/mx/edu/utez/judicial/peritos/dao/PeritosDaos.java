package mx.edu.utez.judicial.peritos.dao;

import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.common.db.DatabaseConfig;

public final class PeritosDaos {

    private static final Optional<Database> DATABASE =
        DatabaseConfig.fromEnvironment("PERITOS").map(PooledDatabase::new);

    private static final ExpertDao EXPERTS = DATABASE
        .<ExpertDao>map(JdbcExpertDao::new)
        .orElseGet(InMemoryExpertDao::getInstance);

    private static final ExpertDocumentDao DOCUMENTS = DATABASE
        .<ExpertDocumentDao>map(JdbcExpertDocumentDao::new)
        .orElseGet(InMemoryExpertDocumentDao::getInstance);

    private static final AuditLogDao AUDIT_LOG = DATABASE
        .<AuditLogDao>map(JdbcAuditLogDao::new)
        .orElseGet(InMemoryAuditLogDao::getInstance);

    private static final UserDao USERS = DATABASE
        .<UserDao>map(JdbcUserDao::new)
        .orElseGet(InMemoryUserDao::getInstance);

    private static final ExpertRequestDao REQUESTS = DATABASE
        .<ExpertRequestDao>map(JdbcExpertRequestDao::new)
        .orElseGet(InMemoryExpertRequestDao::getInstance);

    private static final ExpertReportDao REPORTS = DATABASE
        .<ExpertReportDao>map(JdbcExpertReportDao::new)
        .orElseGet(InMemoryExpertReportDao::getInstance);

    private PeritosDaos() {
    }

    public static Optional<Database> database() {
        return DATABASE;
    }

    public static ExpertDao experts() {
        return EXPERTS;
    }

    public static ExpertDocumentDao documents() {
        return DOCUMENTS;
    }

    public static UserDao users() {
        return USERS;
    }

    public static AuditLogDao auditLog() {
        return AUDIT_LOG;
    }

    public static ExpertRequestDao requests() {
        return REQUESTS;
    }

    public static ExpertReportDao reports() {
        return REPORTS;
    }
}
