
package mx.edu.utez.judicial.audiencias.dao.cases;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.model.Case;
import mx.edu.utez.judicial.audiencias.model.ImportedCase;
import mx.edu.utez.judicial.common.db.Database;

public class JdbcCaseDao implements CaseDao {

    private static final String SELECT = "SELECT id, case_number, court_id, matter, defendant, "
        + "plaintiff, status, created_at, closed_at, compiled_url, compiled_at FROM cases";

    private final Database database;

    public JdbcCaseDao(Database database) {
        this.database = database;
    }

    @Override
    public Optional<Case> findById(int id) {
        return find(SELECT + " WHERE id = ?", id).stream().findFirst();
    }

    @Override
    public Optional<Case> findByCaseNumber(String caseNumber) {
        if (caseNumber == null) {
            return Optional.empty();
        }
        return find(SELECT + " WHERE case_number = ?", caseNumber.trim()).stream().findFirst();
    }

    @Override
    public List<Case> findAll() {
        return find(SELECT + " ORDER BY created_at DESC", null);
    }

    @Override
    public List<Case> findActive() {
        return find(SELECT + " WHERE status = 1 ORDER BY created_at DESC", null);
    }

    @Override
    public List<Case> findByCourtAndMatter(String courtId, String matter) {
        String sql = SELECT + " WHERE court_id = ? AND matter = ? ORDER BY created_at DESC";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, courtId);
            statement.setString(2, matter);
            try (ResultSet rows = statement.executeQuery()) {
                return readAll(rows);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the cases of court " + courtId, e);
        }
    }

    @Override
    public int insert(Case caseEntity) {
        String sql = "INSERT INTO cases (case_number, court_id, matter, defendant, plaintiff, status) "
            + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, caseEntity.getCaseNumber());
            statement.setString(2, caseEntity.getCourtId());
            statement.setString(3, caseEntity.getMatter());
            setNullableString(statement, 4, caseEntity.getDefendant());
            setNullableString(statement, 5, caseEntity.getPlaintiff());
            statement.setBoolean(6, caseEntity.isActive());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not create the case " + caseEntity.getCaseNumber(), e);
        }
    }

    @Override
    public int saveImported(ImportedCase imported) {
        // COALESCE: the name of an anonymous plaintiff is registered here, so a new import must not erase it
        String sql = "INSERT INTO cases (case_number, court_id, matter, plaintiff, plaintiff_contact_phone, defendant, "
            + "desk_name, received_date, status, imported_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1, NOW()) "
            + "ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id), plaintiff = COALESCE(VALUES(plaintiff), plaintiff), "
            + "plaintiff_contact_phone = COALESCE(VALUES(plaintiff_contact_phone), plaintiff_contact_phone), "
            + "defendant = COALESCE(VALUES(defendant), defendant), desk_name = VALUES(desk_name), "
            + "received_date = VALUES(received_date), imported_at = NOW()";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, imported.caseNumber());
            statement.setString(2, imported.courtCode());
            statement.setString(3, imported.matter());
            setNullableString(statement, 4, imported.plaintiff());
            setNullableString(statement, 5, imported.plaintiffContactPhone());
            setNullableString(statement, 6, imported.defendant());
            setNullableString(statement, 7, imported.deskName());
            statement.setObject(8, imported.receivedDate());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not import the case " + imported.caseNumber(), e);
        }
    }

    @Override
    public List<String> findClosedUnreported() {
        String sql = "SELECT case_number FROM cases WHERE closed_at IS NOT NULL AND resolution_reported_at IS NULL "
            + "AND imported_at IS NOT NULL ORDER BY closed_at";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<String> numbers = new ArrayList<>();
            while (rows.next()) {
                numbers.add(rows.getString("case_number"));
            }
            return numbers;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the closed cases", e);
        }
    }

    @Override
    public void markResolutionReported(String caseNumber, LocalDateTime reportedAt) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "UPDATE cases SET resolution_reported_at = ? WHERE case_number = ?")) {
            statement.setTimestamp(1, Timestamp.valueOf(reportedAt));
            statement.setString(2, caseNumber);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not mark the resolution of " + caseNumber, e);
        }
    }

    @Override
    public List<ImportedCase> findImported() {
        String sql = "SELECT case_number, court_id, matter, plaintiff, defendant, desk_name, received_date, "
            + "plaintiff_contact_phone "
            + "FROM cases WHERE imported_at IS NOT NULL ORDER BY received_date DESC, case_number DESC";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<ImportedCase> cases = new ArrayList<>();
            while (rows.next()) {
                java.sql.Date received = rows.getDate("received_date");
                cases.add(new ImportedCase(rows.getString("case_number"), rows.getString("court_id"),
                    rows.getString("matter"), rows.getString("plaintiff"), rows.getString("defendant"),
                    rows.getString("desk_name"), received == null ? null : received.toLocalDate(),
                    rows.getString("plaintiff_contact_phone")));
            }
            return cases;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the imported cases", e);
        }
    }

    @Override
    public void close(int id, LocalDateTime closedAt) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement =
                 connection.prepareStatement("UPDATE cases SET status = 0, closed_at = ? WHERE id = ?")) {
            statement.setTimestamp(1, Timestamp.valueOf(closedAt));
            statement.setInt(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not close the case " + id, e);
        }
    }

    @Override
    public void saveCompiledDocument(int id, String compiledUrl, LocalDateTime compiledAt) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "UPDATE cases SET compiled_url = ?, compiled_at = ? WHERE id = ?")) {
            statement.setString(1, compiledUrl);
            statement.setTimestamp(2, Timestamp.valueOf(compiledAt));
            statement.setInt(3, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the compiled document of case " + id, e);
        }
    }

    @Override
    public void invalidateCompiledDocument(int id) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "UPDATE cases SET compiled_url = NULL, compiled_at = NULL WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not invalidate the compiled document of case " + id, e);
        }
    }

    private List<Case> find(String sql, Object parameter) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (parameter instanceof Integer value) {
                statement.setInt(1, value);
            } else if (parameter instanceof String value) {
                statement.setString(1, value);
            }
            try (ResultSet rows = statement.executeQuery()) {
                return readAll(rows);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the cases", e);
        }
    }

    private static List<Case> readAll(ResultSet rows) throws SQLException {
        List<Case> cases = new ArrayList<>();
        while (rows.next()) {
            cases.add(toCase(rows));
        }
        return cases;
    }

    private static void setNullableString(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    private static Case toCase(ResultSet rows) throws SQLException {
        Timestamp closedAt = rows.getTimestamp("closed_at");
        Timestamp compiledAt = rows.getTimestamp("compiled_at");
        return new Case(rows.getInt("id"), rows.getString("case_number"), rows.getString("court_id"),
            rows.getString("matter"), rows.getString("defendant"), rows.getString("plaintiff"),
            rows.getBoolean("status"), rows.getTimestamp("created_at").toLocalDateTime(),
            closedAt == null ? null : closedAt.toLocalDateTime(), rows.getString("compiled_url"),
            compiledAt == null ? null : compiledAt.toLocalDateTime());
    }
}
