package mx.edu.utez.judicial.peritos.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.AssignmentType;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestAnnex;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.Subject;

public class JdbcExpertRequestDao implements ExpertRequestDao {

    private static final String SELECT_REQUESTS = "SELECT id, folio, source_request_id, idempotency_key, "
        + "case_file_number, subject_code, specialty, justification, status, expert_id, next_hearing_at, "
        + "return_reason, received_at FROM expert_requests";

    private static final String SELECT_ANNEXES = "SELECT id, request_id, file_name, size_bytes, stored_path, "
        + "uploaded_at FROM expert_request_annexes";

    private static final String SELECT_HISTORY = "SELECT id, request_id, expert_id, assignment_type, reason, "
        + "assigned_at FROM assignment_history";

    private final Database database;

    public JdbcExpertRequestDao(Database database) {
        this.database = database;
    }

    @Override
    public List<ExpertRequest> findAll() {
        try (Connection connection = database.getConnection()) {
            Map<Long, List<RequestAnnex>> annexes = new HashMap<>();
            try (PreparedStatement statement = connection.prepareStatement(SELECT_ANNEXES + " ORDER BY id");
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    RequestAnnex annex = toAnnex(rows);
                    annexes.computeIfAbsent(annex.getRequestId(), id -> new ArrayList<>()).add(annex);
                }
            }
            List<ExpertRequest> requests = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                     SELECT_REQUESTS + " ORDER BY received_at DESC, id DESC");
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    requests.add(toRequest(rows, annexes.getOrDefault(rows.getLong("id"), List.of())));
                }
            }
            return requests;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the expert requests", e);
        }
    }

    @Override
    public Optional<ExpertRequest> findById(long id) {
        return findOne(" WHERE id = ?", String.valueOf(id));
    }

    @Override
    public Optional<ExpertRequest> findByFolio(String folio) {
        return findOne(" WHERE folio = ?", folio);
    }

    @Override
    public Optional<ExpertRequest> findByIdempotencyKey(String idempotencyKey) {
        return findOne(" WHERE idempotency_key = ?", idempotencyKey);
    }

    private Optional<ExpertRequest> findOne(String where, String value) {
        try (Connection connection = database.getConnection()) {
            return Optional.ofNullable(findOne(connection, where, value));
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the expert request " + value, e);
        }
    }

    static ExpertRequest findById(Connection connection, long id) throws SQLException {
        return findOne(connection, " WHERE id = ?", String.valueOf(id));
    }

    private static ExpertRequest findOne(Connection connection, String where, String value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_REQUESTS + where)) {
            statement.setString(1, value);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                long id = rows.getLong("id");
                return toRequest(rows, findAnnexes(connection, id));
            }
        }
    }

    private static List<RequestAnnex> findAnnexes(Connection connection, long requestId) throws SQLException {
        List<RequestAnnex> annexes = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                 SELECT_ANNEXES + " WHERE request_id = ? ORDER BY id")) {
            statement.setLong(1, requestId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    annexes.add(toAnnex(rows));
                }
            }
        }
        return annexes;
    }

    @Override
    public ExpertRequest insert(ExpertRequest request, String actorType, String actorName) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int year = request.getReceivedAt().getYear();
                String folio = ExpertRequestFolio.of(year, nextSequence(connection, year));
                long id = insertRequest(connection, request, folio);
                List<RequestAnnex> annexes = insertAnnexes(connection, id, request.getAnnexes());
                ExpertRequest saved = request.withSaved(id, folio, annexes);
                JdbcAuditLogDao.record(connection, AuditEntry.ofRequest(AuditAction.REQUEST_RECEIVED, saved,
                    actorType, actorName, null));
                connection.commit();
                return saved;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            return findByIdempotencyKey(request.getIdempotencyKey())
                .orElseThrow(() -> new DataAccessException("Could not save the expert request", e));
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the expert request", e);
        }
    }

    private static int nextSequence(Connection connection, int year) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO expert_request_sequences "
            + "(year, last_sequence) VALUES (?, LAST_INSERT_ID(1)) "
            + "ON DUPLICATE KEY UPDATE last_sequence = LAST_INSERT_ID(last_sequence + 1)")) {
            statement.setInt(1, year);
            statement.executeUpdate();
        }
        try (PreparedStatement statement = connection.prepareStatement("SELECT LAST_INSERT_ID()");
             ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getInt(1);
        }
    }

    private static long insertRequest(Connection connection, ExpertRequest request, String folio)
            throws SQLException {
        String sql = "INSERT INTO expert_requests (folio, source_request_id, idempotency_key, case_file_number, "
            + "subject_code, specialty, justification, status, expert_id, next_hearing_at, return_reason, "
            + "received_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, folio);
            statement.setString(2, request.getSourceRequestId());
            statement.setString(3, request.getIdempotencyKey());
            statement.setString(4, request.getCaseFileNumber());
            statement.setString(5, request.getSubject().name());
            statement.setString(6, request.getSpecialty());
            statement.setString(7, request.getJustification());
            statement.setString(8, request.getStatus().name());
            statement.setObject(9, request.getExpertId());
            statement.setTimestamp(10, request.getNextHearingAt() == null ? null
                : Timestamp.valueOf(request.getNextHearingAt()));
            statement.setString(11, request.getReturnReason());
            statement.setTimestamp(12, Timestamp.valueOf(request.getReceivedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private static List<RequestAnnex> insertAnnexes(Connection connection, long requestId, List<RequestAnnex> annexes)
            throws SQLException {
        List<RequestAnnex> saved = new ArrayList<>();
        String sql = "INSERT INTO expert_request_annexes (request_id, file_name, size_bytes, stored_path, "
            + "uploaded_at) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (RequestAnnex annex : annexes) {
                statement.setLong(1, requestId);
                statement.setString(2, annex.getFileName());
                statement.setLong(3, annex.getSizeBytes());
                statement.setString(4, annex.getStoredPath());
                statement.setTimestamp(5, Timestamp.valueOf(annex.getUploadedAt()));
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    saved.add(annex.withIds(keys.getLong(1), requestId));
                }
            }
        }
        return saved;
    }

    @Override
    public void markPending(long id, String actorType, String actorName) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                updateAssignment(connection, id, RequestStatus.PENDING, null);
                ExpertRequest changed = findOne(connection, " WHERE id = ?", String.valueOf(id));
                if (changed != null) {
                    JdbcAuditLogDao.record(connection, AuditEntry.ofRequest(AuditAction.REQUEST_PENDING, changed,
                        actorType, actorName, null));
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not leave the expert request " + id + " pending", e);
        }
    }

    @Override
    public void assign(long id, AssignmentRecord assignment, AuditAction action, String actorType,
                       String actorName) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                updateAssignment(connection, id, RequestStatus.ASSIGNED, assignment.getExpertId());
                try (PreparedStatement statement = connection.prepareStatement("INSERT INTO assignment_history "
                    + "(request_id, expert_id, assignment_type, reason, assigned_at) VALUES (?, ?, ?, ?, ?)")) {
                    statement.setLong(1, id);
                    statement.setLong(2, assignment.getExpertId());
                    statement.setString(3, assignment.getType().name());
                    statement.setString(4, assignment.getReason());
                    statement.setTimestamp(5, Timestamp.valueOf(assignment.getAssignedAt()));
                    statement.executeUpdate();
                }
                ExpertRequest changed = findOne(connection, " WHERE id = ?", String.valueOf(id));
                if (changed != null) {
                    JdbcAuditLogDao.record(connection, AuditEntry.ofRequest(action, changed, actorType, actorName,
                        assignment.getReason()));
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not assign the expert request " + id, e);
        }
    }

    @Override
    public void recordNotice(long id, String actorType, String actorName) {
        try (Connection connection = database.getConnection()) {
            ExpertRequest request = findOne(connection, " WHERE id = ?", String.valueOf(id));
            if (request != null) {
                JdbcAuditLogDao.record(connection, AuditEntry.ofRequest(AuditAction.REQUEST_NOTIFIED, request,
                    actorType, actorName, null));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not record the notice of the expert request " + id, e);
        }
    }

    private static void updateAssignment(Connection connection, long id, RequestStatus status, Long expertId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                 "UPDATE expert_requests SET status = ?, expert_id = ? WHERE id = ?")) {
            statement.setString(1, status.name());
            statement.setObject(2, expertId);
            statement.setLong(3, id);
            statement.executeUpdate();
        }
    }

    @Override
    public List<AssignmentRecord> findHistory(long requestId) {
        return readHistory(" WHERE request_id = ? ORDER BY assigned_at, id", requestId);
    }

    @Override
    public List<AssignmentRecord> findAllHistory() {
        return readHistory(" ORDER BY assigned_at, id", null);
    }

    private List<AssignmentRecord> readHistory(String where, Long requestId) {
        List<AssignmentRecord> records = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_HISTORY + where)) {
            if (requestId != null) {
                statement.setLong(1, requestId);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    records.add(new AssignmentRecord(rows.getLong("id"), rows.getLong("request_id"),
                        rows.getLong("expert_id"), AssignmentType.valueOf(rows.getString("assignment_type")),
                        rows.getString("reason"), rows.getTimestamp("assigned_at").toLocalDateTime()));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the assignment history", e);
        }
        return records;
    }

    private static RequestAnnex toAnnex(ResultSet row) throws SQLException {
        return new RequestAnnex(row.getLong("id"), row.getLong("request_id"), row.getString("file_name"),
            row.getLong("size_bytes"), row.getString("stored_path"),
            row.getTimestamp("uploaded_at").toLocalDateTime());
    }

    private static ExpertRequest toRequest(ResultSet row, List<RequestAnnex> annexes) throws SQLException {
        long expertId = row.getLong("expert_id");
        Long expert = row.wasNull() ? null : expertId;
        Timestamp hearing = row.getTimestamp("next_hearing_at");
        return new ExpertRequest(row.getLong("id"), row.getString("folio"), row.getString("source_request_id"),
            row.getString("idempotency_key"), row.getString("case_file_number"),
            Subject.valueOf(row.getString("subject_code")), row.getString("specialty"),
            row.getString("justification"), RequestStatus.valueOf(row.getString("status")), expert,
            hearing == null ? null : hearing.toLocalDateTime(), row.getString("return_reason"),
            row.getTimestamp("received_at").toLocalDateTime(), annexes);
    }
}
