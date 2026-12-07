package mx.edu.utez.judicial.audiencias.dao.workspace;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import mx.edu.utez.judicial.audiencias.dao.board.CaseBoardDao;
import mx.edu.utez.judicial.common.db.Database;

/**
 * Persistence for the hearing workspace (resumen, verbatim, acta, outcome, reschedule requests, documents,
 * audit trail) and lawyer notifications in {@code sgj_audiencias}.
 */
public class JdbcWorkspaceDao {

    public record CaseDetail(int caseId, String caseNumber, String courtCode, String matter, String deskName,
                             String plaintiff, String defendant, LocalDate receivedDate, LocalDateTime createdAt,
                             boolean open, LocalDateTime closedAt, String compiledUrl, LocalDateTime compiledAt,
                             Integer hearingId, LocalDateTime hearingAt, String hearingStatus, String courtroom) {
    }

    public record VerbatimEntry(String content, int version, String status, String updatedBy, LocalDateTime updatedAt) {
    }

    public record OutcomeEntry(String outcomeType, String outcomeLabel, String description, String recordedBy,
                               LocalDateTime recordedAt) {
    }

    public record RescheduleEntry(int id, String hearingType, LocalDateTime requestedDate, String status,
                                  String requestedBy, LocalDateTime requestedAt) {
    }

    public record DocumentEntry(int id, int caseId, String docKind, String description, String fileName, Long fileSize,
                                String storagePath, String uploadedBy, LocalDateTime uploadedAt, int sequenceNumber,
                                String url) {
    }

    public record AuditEntry(int id, LocalDateTime occurredAt, String actorName, String action, String detail) {
    }

    public record NotificationEntry(int id, int userId, String caseNumber, String notifType, String title,
                                    String message, LocalDateTime createdAt, boolean read) {
    }

    private final Database database;

    public JdbcWorkspaceDao(Database database) {
        this.database = database;
    }

    public Optional<CaseDetail> findCaseDetail(String caseNumber) {
        if (caseNumber == null || caseNumber.isBlank()) {
            return Optional.empty();
        }
        String sql = "SELECT c.id, c.case_number, c.court_id, c.matter, c.desk_name, c.plaintiff, c.defendant, "
            + "c.received_date, c.created_at, c.status, c.closed_at, c.compiled_url, c.compiled_at, "
            + "h.id AS hearing_id, h.hearing_date, h.status AS hearing_status, h.courtroom "
            + "FROM cases c LEFT JOIN hearings h ON h.id = (SELECT h2.id FROM hearings h2 WHERE h2.case_id = c.id "
            + "ORDER BY (h2.status = 'COMPLETED'), h2.hearing_date IS NULL, h2.hearing_date DESC, h2.id DESC LIMIT 1) "
            + "WHERE c.case_number = ? LIMIT 1";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, caseNumber.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                java.sql.Date received = rs.getDate("received_date");
                Timestamp createdAt = rs.getTimestamp("created_at");
                Timestamp closedAt = rs.getTimestamp("closed_at");
                Timestamp compiledAt = rs.getTimestamp("compiled_at");
                Timestamp hearingAt = rs.getTimestamp("hearing_date");
                int hearingId = rs.getInt("hearing_id");
                Integer resolvedHearingId = rs.wasNull() || hearingId == 0 ? null : hearingId;
                return Optional.of(new CaseDetail(
                    rs.getInt("id"), rs.getString("case_number"), rs.getString("court_id"),
                    rs.getString("matter"), rs.getString("desk_name"), rs.getString("plaintiff"),
                    rs.getString("defendant"), received == null ? null : received.toLocalDate(),
                    createdAt == null ? null : createdAt.toLocalDateTime(), rs.getBoolean("status"),
                    closedAt == null ? null : closedAt.toLocalDateTime(), rs.getString("compiled_url"),
                    compiledAt == null ? null : compiledAt.toLocalDateTime(), resolvedHearingId,
                    hearingAt == null ? null : hearingAt.toLocalDateTime(), rs.getString("hearing_status"),
                    rs.getString("courtroom")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read case detail for " + caseNumber, e);
        }
    }

    /** Matches {@link CaseBoardDao#casesFor} access rules for a case file. */
    public boolean isCaseAccessible(CaseDetail detail, CaseBoardDao.Scope scope, boolean admin) {
        if (scope.courtCode() != null && !scope.courtCode().equals(detail.courtCode())) {
            return false;
        }
        if (admin) {
            return true;
        }
        if (scope.deskName() != null) {
            return scope.deskName().equals(detail.deskName());
        }
        return scope.matter() == null || scope.matter().equals(detail.matter());
    }

    public Optional<VerbatimEntry> findVerbatim(int caseId) {
        String sql = "SELECT content, version, status, updated_by, updated_at FROM hearing_verbatims WHERE case_id = ?";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Timestamp updated = rs.getTimestamp("updated_at");
                return Optional.of(new VerbatimEntry(rs.getString("content"), rs.getInt("version"),
                    rs.getString("status"), rs.getString("updated_by"),
                    updated == null ? null : updated.toLocalDateTime()));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read verbatim for case " + caseId, e);
        }
    }

    public VerbatimEntry saveVerbatim(int caseId, String content, String status, String actorName) {
        String sql = "INSERT INTO hearing_verbatims (case_id, content, version, status, updated_by, updated_at) "
            + "VALUES (?, ?, 1, ?, ?, NOW()) "
            + "ON DUPLICATE KEY UPDATE content = VALUES(content), version = version + 1, "
            + "status = VALUES(status), updated_by = VALUES(updated_by), updated_at = NOW()";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, caseId);
            ps.setString(2, content);
            ps.setString(3, status);
            ps.setString(4, actorName);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save verbatim for case " + caseId, e);
        }
        VerbatimEntry saved = findVerbatim(caseId).orElseThrow();
        logAudit(caseId, actorName, "Editar verbatim",
            "Guardó la versión " + saved.version() + " del editor verbatim");
        return saved;
    }

    public Optional<OutcomeEntry> findOutcome(int caseId) {
        String sql = "SELECT outcome_type, outcome_label, description, recorded_by, recorded_at "
            + "FROM hearing_outcomes WHERE case_id = ?";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Timestamp recorded = rs.getTimestamp("recorded_at");
                return Optional.of(new OutcomeEntry(rs.getString("outcome_type"), rs.getString("outcome_label"),
                    rs.getString("description"), rs.getString("recorded_by"),
                    recorded == null ? null : recorded.toLocalDateTime()));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read outcome for case " + caseId, e);
        }
    }

    public OutcomeEntry saveOutcome(int caseId, String outcomeType, String outcomeLabel, String description,
                                    String actorName) {
        String sql = "INSERT INTO hearing_outcomes (case_id, outcome_type, outcome_label, description, recorded_by, recorded_at) "
            + "VALUES (?, ?, ?, ?, ?, NOW()) "
            + "ON DUPLICATE KEY UPDATE outcome_type = VALUES(outcome_type), outcome_label = VALUES(outcome_label), "
            + "description = VALUES(description), recorded_by = VALUES(recorded_by), recorded_at = NOW()";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, caseId);
            ps.setString(2, outcomeType);
            ps.setString(3, outcomeLabel);
            ps.setString(4, description);
            ps.setString(5, actorName);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save outcome for case " + caseId, e);
        }
        logAudit(caseId, actorName, "Registrar resultado", outcomeLabel + ": " + abbreviate(description, 160));
        return findOutcome(caseId).orElseThrow();
    }

    public Optional<RescheduleEntry> findPendingReschedule(int caseId) {
        String sql = "SELECT id, hearing_type, requested_date, status, requested_by, requested_at "
            + "FROM reschedule_requests WHERE case_id = ? AND status = 'PENDING' ORDER BY id DESC LIMIT 1";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Timestamp reqDate = rs.getTimestamp("requested_date");
                Timestamp reqAt = rs.getTimestamp("requested_at");
                return Optional.of(new RescheduleEntry(rs.getInt("id"), rs.getString("hearing_type"),
                    reqDate == null ? null : reqDate.toLocalDateTime(), rs.getString("status"),
                    rs.getString("requested_by"), reqAt == null ? null : reqAt.toLocalDateTime()));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read reschedule request for case " + caseId, e);
        }
    }

    public RescheduleEntry requestReschedule(int caseId, String caseNumber, String hearingType,
                                             LocalDateTime requestedDate, String actorName) {
        try (Connection con = database.getConnection()) {
            try (PreparedStatement cancel = con.prepareStatement(
                    "UPDATE reschedule_requests SET status = 'CANCELLED', resolved_at = NOW() "
                    + "WHERE case_id = ? AND status = 'PENDING'")) {
                cancel.setInt(1, caseId);
                cancel.executeUpdate();
            }
            try (PreparedStatement insert = con.prepareStatement(
                    "INSERT INTO reschedule_requests (case_id, hearing_type, requested_date, status, requested_by) "
                    + "VALUES (?, ?, ?, 'PENDING', ?)")) {
                insert.setInt(1, caseId);
                insert.setString(2, hearingType);
                insert.setTimestamp(3, Timestamp.valueOf(requestedDate));
                insert.setString(4, actorName);
                insert.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save reschedule request for case " + caseId, e);
        }
        logAudit(caseId, actorName, "Solicitar reagendamiento",
            hearingType + " propuesta para " + requestedDate.toLocalDate() + " " + requestedDate.toLocalTime());
        notifyUsersForCase(caseId, caseNumber, "RESCHEDULE_REQUESTED",
            "Audiencia por reagendar",
            "Se solicitó reagendar la audiencia del expediente " + caseNumber + " (" + hearingType + ").");
        return findPendingReschedule(caseId).orElseThrow();
    }

    public List<DocumentEntry> findDocuments(int caseId) {
        String sql = "SELECT id, case_id, doc_kind, description, file_name, file_size, storage_path, uploaded_by, "
            + "uploaded_at, sequence_number, url FROM case_documents WHERE case_id = ? ORDER BY sequence_number DESC, id DESC";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, caseId);
            List<DocumentEntry> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(toDocumentEntry(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read documents for case " + caseId, e);
        }
    }

    public Optional<DocumentEntry> findDocumentById(int docId) {
        String sql = "SELECT id, case_id, doc_kind, description, file_name, file_size, storage_path, uploaded_by, "
            + "uploaded_at, sequence_number, url FROM case_documents WHERE id = ?";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, docId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(toDocumentEntry(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read document " + docId, e);
        }
    }

    public DocumentEntry saveDocument(int caseId, String docKind, String description, String fileName, long fileSize,
                                      String storagePath, String uploadedBy, String url) {
        int id;
        try (Connection con = database.getConnection()) {
            int seq = 1;
            try (PreparedStatement seqPs = con.prepareStatement(
                    "SELECT COALESCE(MAX(sequence_number), 0) + 1 FROM case_documents WHERE case_id = ?")) {
                seqPs.setInt(1, caseId);
                try (ResultSet rs = seqPs.executeQuery()) {
                    if (rs.next()) {
                        seq = rs.getInt(1);
                    }
                }
            }
            String insertSql = "INSERT INTO case_documents (case_id, url, description, sequence_number, doc_kind, "
                + "file_name, file_size, storage_path, uploaded_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, caseId);
                ps.setString(2, url);
                ps.setString(3, description);
                ps.setInt(4, seq);
                ps.setString(5, docKind);
                ps.setString(6, fileName);
                ps.setLong(7, fileSize);
                ps.setString(8, storagePath);
                ps.setString(9, uploadedBy);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    id = keys.getInt(1);
                }
            }
            if ("EXPEDIENTE_FINAL".equals(docKind) || "EXPEDIENTE_FINAL_BORRADOR".equals(docKind)) {
                try (PreparedStatement upd = con.prepareStatement(
                        "UPDATE cases SET compiled_url = ?, compiled_at = NOW() WHERE id = ?")) {
                    upd.setString(1, "/audiencia-documentos?id=" + id);
                    upd.setInt(2, caseId);
                    upd.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save document " + fileName, e);
        }
        logAudit(caseId, uploadedBy, documentActionLabel(docKind), description + " (" + fileName + ")");
        return findDocumentById(id).orElseThrow();
    }

    public List<AuditEntry> findAuditLog(int caseId) {
        String sql = "SELECT id, occurred_at, actor_name, action, detail FROM case_audit_log "
            + "WHERE case_id = ? ORDER BY occurred_at DESC, id DESC";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, caseId);
            List<AuditEntry> entries = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("occurred_at");
                    entries.add(new AuditEntry(rs.getInt("id"), ts == null ? null : ts.toLocalDateTime(),
                        rs.getString("actor_name"), rs.getString("action"), rs.getString("detail")));
                }
            }
            return entries;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read audit log for case " + caseId, e);
        }
    }

    public void logAudit(int caseId, String actorName, String action, String detail) {
        String sql = "INSERT INTO case_audit_log (case_id, actor_name, action, detail) VALUES (?, ?, ?, ?)";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, caseId);
            ps.setString(2, abbreviate(actorName, 150));
            ps.setString(3, abbreviate(action, 80));
            ps.setString(4, abbreviate(detail, 500));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not write audit log for case " + caseId, e);
        }
    }

    public List<NotificationEntry> findNotifications(int userId) {
        String sql = "SELECT id, user_id, case_number, notif_type, title, message, created_at, is_read "
            + "FROM notifications WHERE user_id = ? ORDER BY is_read ASC, created_at DESC, id DESC";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            List<NotificationEntry> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("created_at");
                    list.add(new NotificationEntry(rs.getInt("id"), rs.getInt("user_id"),
                        rs.getString("case_number"), rs.getString("notif_type"), rs.getString("title"),
                        rs.getString("message"), ts == null ? null : ts.toLocalDateTime(),
                        rs.getBoolean("is_read")));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read notifications for user " + userId, e);
        }
    }

    public void markNotificationRead(int userId, int notificationId) {
        try (Connection con = database.getConnection();
             PreparedStatement ps = con.prepareStatement(
                 "UPDATE notifications SET is_read = 1 WHERE id = ? AND user_id = ?")) {
            ps.setInt(1, notificationId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not mark notification " + notificationId + " read", e);
        }
    }

    public void markAllNotificationsRead(int userId) {
        try (Connection con = database.getConnection();
             PreparedStatement ps = con.prepareStatement(
                 "UPDATE notifications SET is_read = 1 WHERE user_id = ? AND is_read = 0")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not mark notifications read for user " + userId, e);
        }
    }

    /** Notifies active users assigned to the case's desk or court+matter. */
    public void notifyUsersForCase(int caseId, String caseNumber, String notifType, String title, String message) {
        try (Connection con = database.getConnection()) {
            Set<Integer> recipientIds = findRecipientIds(con, caseId);
            if (recipientIds.isEmpty()) {
                return;
            }
            String insertSql = "INSERT INTO notifications (user_id, case_number, notif_type, title, message) "
                + "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                for (Integer userId : recipientIds) {
                    ps.setInt(1, userId);
                    ps.setString(2, caseNumber);
                    ps.setString(3, notifType);
                    ps.setString(4, abbreviate(title, 150));
                    ps.setString(5, abbreviate(message, 500));
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not create notifications for case " + caseNumber, e);
        }
    }

    private static Set<Integer> findRecipientIds(Connection con, int caseId) throws SQLException {
        Set<Integer> ids = new LinkedHashSet<>();
        String deskUsersSql = "SELECT d.user_id FROM cases c JOIN desks d ON d.desk_name = c.desk_name "
            + "AND (d.court_id = c.court_id OR d.court_id IS NULL) WHERE c.id = ? AND d.active = 1 AND d.user_id IS NOT NULL";
        try (PreparedStatement ps = con.prepareStatement(deskUsersSql)) {
            ps.setInt(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        if (ids.isEmpty()) {
            String courtUsersSql = "SELECT u.id FROM cases c JOIN users u ON u.status = 1 AND u.court_code = c.court_id "
                + "AND (u.matter IS NULL OR u.matter = c.matter) WHERE c.id = ?";
            try (PreparedStatement ps = con.prepareStatement(courtUsersSql)) {
                ps.setInt(1, caseId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ids.add(rs.getInt(1));
                    }
                }
            }
        }
        return ids;
    }

    private static DocumentEntry toDocumentEntry(ResultSet rs) throws SQLException {
        Timestamp uploaded = rs.getTimestamp("uploaded_at");
        long rawSize = rs.getLong("file_size");
        Long fileSize = rs.wasNull() ? null : rawSize;
        return new DocumentEntry(rs.getInt("id"), rs.getInt("case_id"), rs.getString("doc_kind"),
            rs.getString("description"), rs.getString("file_name"), fileSize, rs.getString("storage_path"),
            rs.getString("uploaded_by"), uploaded == null ? null : uploaded.toLocalDateTime(),
            rs.getInt("sequence_number"), rs.getString("url"));
    }

    private static String documentActionLabel(String docKind) {
        return switch (docKind) {
            case "ACTA" -> "Vincular acta firmada";
            case "ACTA_BORRADOR" -> "Guardar borrador de acta";
            case "EXPEDIENTE_FINAL" -> "Subir expediente consolidado";
            case "EXPEDIENTE_FINAL_BORRADOR" -> "Guardar borrador consolidado";
            default -> "Adjuntar actuación";
        };
    }

    private static String abbreviate(String value, int max) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max - 1) + "…";
    }
}
