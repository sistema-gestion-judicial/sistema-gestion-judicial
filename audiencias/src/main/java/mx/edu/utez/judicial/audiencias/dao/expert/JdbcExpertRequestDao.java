package mx.edu.utez.judicial.audiencias.dao.expert;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.client.PeritosClient;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import mx.edu.utez.judicial.audiencias.model.expert.ExpertRequest;
import mx.edu.utez.judicial.common.db.Database;

public class JdbcExpertRequestDao implements ExpertRequestDao {

    private static final String SELECT = "SELECT e.id, e.case_id, c.case_number, c.matter, e.idempotency_key, "
        + "e.specialty, e.justification, e.requested_by, e.created_at, e.folio, e.status, e.status_label, "
        + "e.last_error, e.report_issued_at, e.report_methodology, e.report_answers, e.report_conclusion, "
        + "e.report_confirmed FROM expert_requests e JOIN cases c ON c.id = e.case_id";

    private final Database database;

    public JdbcExpertRequestDao(Database database) {
        this.database = database;
    }

    @Override
    public ExpertRequest insert(ExpertRequest request) {
        // The time comes from the application (Mexico City), not from MySQL, which usually runs in UTC
        String sql = "INSERT INTO expert_requests (case_id, idempotency_key, specialty, justification, requested_by, "
            + "status, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, request.caseId());
            statement.setString(2, request.idempotencyKey());
            statement.setString(3, request.specialty());
            statement.setString(4, request.justification());
            statement.setString(5, request.requestedBy());
            statement.setString(6, ExpertRequest.NOT_SENT);
            statement.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now().withNano(0)));
            statement.executeUpdate();
            int id;
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                id = keys.getInt(1);
            }
            return find(" WHERE e.id = ?", id).get(0);
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the expert request of case " + request.caseNumber(), e);
        }
    }

    @Override
    public List<ExpertRequest> findByCaseNumber(String caseNumber) {
        return find(" WHERE c.case_number = ? ORDER BY e.created_at DESC, e.id DESC", caseNumber);
    }

    @Override
    public Optional<ExpertRequest> findByFolio(String folio) {
        if (folio == null || folio.isBlank()) {
            return Optional.empty();
        }
        return find(" WHERE e.folio = ? ORDER BY e.id DESC LIMIT 1", folio.trim()).stream().findFirst();
    }

    @Override
    public List<ExpertRequest> findUnsent() {
        return find(" WHERE e.folio IS NULL ORDER BY e.id", null);
    }

    @Override
    public List<ExpertRequest> findOpen() {
        return find(" WHERE e.folio IS NOT NULL AND e.report_confirmed = 0 AND e.status <> 'CANCELLED' ORDER BY e.id",
            null);
    }

    @Override
    public void saveStatus(int id, PeritosClient.Status status) {
        ExpertRequest.ExpertReport report = status.report();
        String sql = "UPDATE expert_requests SET folio = ?, status = ?, status_label = ?, last_error = NULL"
            + (report == null ? "" : ", report_issued_at = ?, report_methodology = ?, report_answers = ?, "
                + "report_conclusion = ?")
            + " WHERE id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.folio());
            statement.setString(2, status.status());
            statement.setString(3, status.statusLabel());
            int next = 4;
            if (report != null) {
                statement.setTimestamp(next++, Timestamp.valueOf(report.issuedAt()));
                statement.setString(next++, report.methodology());
                statement.setString(next++, report.answers());
                statement.setString(next++, report.conclusion());
            }
            statement.setInt(next, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the status of expert request " + id, e);
        }
    }

    @Override
    public void saveSendError(int id, String error) {
        update("UPDATE expert_requests SET status = ?, last_error = ? WHERE id = ? AND folio IS NULL", id,
            ExpertRequest.SEND_ERROR, error.length() > 255 ? error.substring(0, 255) : error);
    }

    @Override
    public void markReportConfirmed(int id) {
        update("UPDATE expert_requests SET report_confirmed = 1 WHERE id = ?", id);
    }

    private void update(String sql, int id, String... values) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setString(i + 1, values[i]);
            }
            statement.setInt(values.length + 1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update expert request " + id, e);
        }
    }

    private List<ExpertRequest> find(String where, Object parameter) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT + where)) {
            if (parameter != null) {
                statement.setObject(1, parameter);
            }
            try (ResultSet rows = statement.executeQuery()) {
                List<ExpertRequest> requests = new ArrayList<>();
                while (rows.next()) {
                    requests.add(toRequest(rows));
                }
                return requests;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the expert requests", e);
        }
    }

    private static ExpertRequest toRequest(ResultSet rows) throws SQLException {
        Timestamp issued = rows.getTimestamp("report_issued_at");
        ExpertRequest.ExpertReport report = issued == null ? null
            : new ExpertRequest.ExpertReport(issued.toLocalDateTime(), rows.getString("report_methodology"),
                rows.getString("report_answers"), rows.getString("report_conclusion"));
        return new ExpertRequest(rows.getInt("id"), rows.getInt("case_id"), rows.getString("case_number"),
            rows.getString("matter"), rows.getString("idempotency_key"), rows.getString("specialty"),
            rows.getString("justification"), rows.getString("requested_by"), toLocal(rows.getTimestamp("created_at")),
            rows.getString("folio"), rows.getString("status"), rows.getString("status_label"),
            rows.getString("last_error"), report, rows.getBoolean("report_confirmed"));
    }

    private static LocalDateTime toLocal(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }
}
