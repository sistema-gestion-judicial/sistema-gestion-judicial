package mx.edu.utez.judicial.peritos.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.peritos.exception.ReportLockedException;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.DeliveryStatus;
import mx.edu.utez.judicial.peritos.model.ExpertReport;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.ReportDelivery;
import mx.edu.utez.judicial.peritos.model.ReportEvidence;
import mx.edu.utez.judicial.peritos.model.RequestStatus;

public class JdbcExpertReportDao implements ExpertReportDao {

    private static final String SELECT_REPORTS = "SELECT r.id, r.request_id, r.expert_id, r.methodology, "
        + "r.answers, r.conclusion, r.draft, r.issued_at, r.updated_at, d.status AS delivery_status, d.attempts, "
        + "d.receipt, d.delivered_at FROM expert_reports r JOIN report_deliveries d ON d.report_id = r.id";

    private static final String SELECT_EVIDENCE = "SELECT id, report_id, file_name, format, size_bytes, "
        + "stored_path, uploaded_at FROM expert_report_evidence";

    private final Database database;

    public JdbcExpertReportDao(Database database) {
        this.database = database;
    }

    @Override
    public Optional<ExpertReport> findByRequest(long requestId) {
        try (Connection connection = database.getConnection()) {
            return Optional.ofNullable(findByRequest(connection, requestId));
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the report of the request " + requestId, e);
        }
    }

    @Override
    public List<ExpertReport> findByExpert(long expertId) {
        return read(" WHERE r.expert_id = ?", expertId);
    }

    @Override
    public List<ExpertReport> findAll() {
        return read("", null);
    }

    private List<ExpertReport> read(String where, Long expertId) {
        try (Connection connection = database.getConnection()) {
            Map<Long, List<ReportEvidence>> evidence = new HashMap<>();
            try (PreparedStatement statement = connection.prepareStatement(SELECT_EVIDENCE + " ORDER BY id");
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    ReportEvidence file = toEvidence(rows);
                    evidence.computeIfAbsent(file.getReportId(), id -> new ArrayList<>()).add(file);
                }
            }
            List<ExpertReport> reports = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                     SELECT_REPORTS + where + " ORDER BY r.updated_at DESC, r.id DESC")) {
                if (expertId != null) {
                    statement.setLong(1, expertId);
                }
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        reports.add(toReport(rows, evidence.getOrDefault(rows.getLong("id"), List.of())));
                    }
                }
            }
            return reports;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the expert reports", e);
        }
    }

    @Override
    public ExpertReport save(ExpertReport report, List<ReportEvidence> added, boolean issue, String actorName) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Long existing = lockReportOf(connection, report.getRequestId());
                long id = existing == null ? insert(connection, report) : update(connection, existing, report);
                insertEvidence(connection, id, added);
                if (issue) {
                    issue(connection, id, LocalDateTime.now());
                }
                RequestStatus status = issue ? RequestStatus.CONCLUDED : RequestStatus.IN_PROGRESS;
                changeRequestStatus(connection, report.getRequestId(), status);
                ExpertRequest request = JdbcExpertRequestDao.findById(connection, report.getRequestId());
                JdbcAuditLogDao.record(connection, AuditEntry.ofRequest(
                    issue ? AuditAction.REPORT_ISSUED : AuditAction.REPORT_DRAFT_SAVED, request,
                    AuditEntry.ACTOR_USER, actorName, null));
                ExpertReport saved = findByRequest(connection, report.getRequestId());
                connection.commit();
                return saved;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the report of the request " + report.getRequestId(), e);
        }
    }

    @Override
    public Optional<ExpertReport> markDelivered(long requestId, String receipt, String client) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                lockReportOf(connection, requestId);
                ExpertReport current = findByRequest(connection, requestId);
                if (current == null || current.isDraft()) {
                    connection.rollback();
                    return Optional.empty();
                }
                if (current.getDelivery().status() != DeliveryStatus.DELIVERED) {
                    try (PreparedStatement statement = connection.prepareStatement("UPDATE report_deliveries "
                        + "SET status = ?, attempts = attempts + 1, receipt = ?, delivered_at = ? WHERE report_id = ?")) {
                        statement.setString(1, DeliveryStatus.DELIVERED.name());
                        statement.setString(2, receipt);
                        statement.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                        statement.setLong(4, current.getId());
                        statement.executeUpdate();
                    }
                    JdbcAuditLogDao.record(connection, AuditEntry.ofRequest(AuditAction.REPORT_DELIVERED,
                        JdbcExpertRequestDao.findById(connection, requestId), AuditEntry.ACTOR_API_CLIENT, client,
                        receipt));
                }
                ExpertReport saved = findByRequest(connection, requestId);
                connection.commit();
                return Optional.of(saved);
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not record the delivery of the report of the request " + requestId, e);
        }
    }

    private static long insert(Connection connection, ExpertReport report) throws SQLException {
        long id;
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO expert_reports (request_id, "
            + "expert_id, methodology, answers, conclusion, draft, updated_at) VALUES (?, ?, ?, ?, ?, TRUE, ?)",
            Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, report.getRequestId());
            statement.setLong(2, report.getExpertId());
            statement.setString(3, report.getMethodology());
            statement.setString(4, report.getAnswers());
            statement.setString(5, report.getConclusion());
            statement.setTimestamp(6, Timestamp.valueOf(report.getUpdatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                id = keys.getLong(1);
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                 "INSERT INTO report_deliveries (report_id, status) VALUES (?, ?)")) {
            statement.setLong(1, id);
            statement.setString(2, DeliveryStatus.NOT_GENERATED.name());
            statement.executeUpdate();
        }
        return id;
    }

    private static Long lockReportOf(Connection connection, long requestId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                 "SELECT id FROM expert_requests WHERE id = ? FOR UPDATE")) {
            statement.setLong(1, requestId);
            statement.executeQuery().close();
        }
        try (PreparedStatement statement = connection.prepareStatement(
                 "SELECT id FROM expert_reports WHERE request_id = ? FOR UPDATE")) {
            statement.setLong(1, requestId);
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? row.getLong("id") : null;
            }
        }
    }

    private static long update(Connection connection, long id, ExpertReport report) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE expert_reports SET methodology = ?, "
            + "answers = ?, conclusion = ?, updated_at = ? WHERE id = ? AND draft = TRUE")) {
            statement.setString(1, report.getMethodology());
            statement.setString(2, report.getAnswers());
            statement.setString(3, report.getConclusion());
            statement.setTimestamp(4, Timestamp.valueOf(report.getUpdatedAt()));
            statement.setLong(5, id);
            if (statement.executeUpdate() == 0) {
                throw new ReportLockedException();
            }
        }
        return id;
    }

    private static void insertEvidence(Connection connection, long reportId, List<ReportEvidence> added)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO expert_report_evidence "
            + "(report_id, file_name, format, size_bytes, stored_path, uploaded_at) VALUES (?, ?, ?, ?, ?, ?)")) {
            for (ReportEvidence file : added) {
                statement.setLong(1, reportId);
                statement.setString(2, file.getFileName());
                statement.setString(3, file.getFormat());
                statement.setLong(4, file.getSizeBytes());
                statement.setString(5, file.getStoredPath());
                statement.setTimestamp(6, Timestamp.valueOf(file.getUploadedAt()));
                statement.executeUpdate();
            }
        }
    }

    private static void issue(Connection connection, long reportId, LocalDateTime at) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE expert_reports SET draft = FALSE, "
            + "issued_at = ?, updated_at = ? WHERE id = ? AND draft = TRUE")) {
            statement.setTimestamp(1, Timestamp.valueOf(at));
            statement.setTimestamp(2, Timestamp.valueOf(at));
            statement.setLong(3, reportId);
            if (statement.executeUpdate() == 0) {
                throw new ReportLockedException();
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                 "UPDATE report_deliveries SET status = ? WHERE report_id = ?")) {
            statement.setString(1, DeliveryStatus.PENDING_DELIVERY.name());
            statement.setLong(2, reportId);
            statement.executeUpdate();
        }
    }

    private static void changeRequestStatus(Connection connection, long requestId, RequestStatus status)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                 "UPDATE expert_requests SET status = ? WHERE id = ?")) {
            statement.setString(1, status.name());
            statement.setLong(2, requestId);
            statement.executeUpdate();
        }
    }

    private static ExpertReport findByRequest(Connection connection, long requestId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_REPORTS + " WHERE r.request_id = ?")) {
            statement.setLong(1, requestId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                long id = rows.getLong("id");
                return toReport(rows, findEvidence(connection, id));
            }
        }
    }

    private static List<ReportEvidence> findEvidence(Connection connection, long reportId) throws SQLException {
        List<ReportEvidence> evidence = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                 SELECT_EVIDENCE + " WHERE report_id = ? ORDER BY id")) {
            statement.setLong(1, reportId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    evidence.add(toEvidence(rows));
                }
            }
        }
        return evidence;
    }

    private static ReportEvidence toEvidence(ResultSet row) throws SQLException {
        return new ReportEvidence(row.getLong("id"), row.getLong("report_id"), row.getString("file_name"),
            row.getString("format"), row.getLong("size_bytes"), row.getString("stored_path"),
            row.getTimestamp("uploaded_at").toLocalDateTime());
    }

    private static ExpertReport toReport(ResultSet row, List<ReportEvidence> evidence) throws SQLException {
        Timestamp issuedAt = row.getTimestamp("issued_at");
        Timestamp deliveredAt = row.getTimestamp("delivered_at");
        ReportDelivery delivery = new ReportDelivery(DeliveryStatus.valueOf(row.getString("delivery_status")),
            row.getInt("attempts"), row.getString("receipt"),
            deliveredAt == null ? null : deliveredAt.toLocalDateTime());
        return new ExpertReport(row.getLong("id"), row.getLong("request_id"), row.getLong("expert_id"),
            row.getString("methodology"), row.getString("answers"), row.getString("conclusion"),
            row.getBoolean("draft"), issuedAt == null ? null : issuedAt.toLocalDateTime(),
            row.getTimestamp("updated_at").toLocalDateTime(), evidence, delivery);
    }
}
