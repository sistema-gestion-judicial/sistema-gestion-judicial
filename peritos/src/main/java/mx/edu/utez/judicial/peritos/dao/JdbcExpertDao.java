package mx.edu.utez.judicial.peritos.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.Subject;

public class JdbcExpertDao implements ExpertDao {

    private static final int MYSQL_DUPLICATE_ENTRY = 1062;

    private static final String SELECT_EXPERTS = "SELECT id, first_name, last_name, email, phone, "
        + "professional_license, specialty, certification_status, certification_expiry, active FROM experts";

    private final Database database;

    public JdbcExpertDao(Database database) {
        this.database = database;
    }

    @Override
    public List<Expert> findAll() {
        try (Connection connection = database.getConnection()) {
            Map<Long, List<Subject>> subjects = new HashMap<>();
            try (PreparedStatement statement = connection.prepareStatement(
                     "SELECT expert_id, subject_code FROM expert_subjects ORDER BY subject_code");
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    subjects.computeIfAbsent(rows.getLong("expert_id"), id -> new ArrayList<>())
                        .add(Subject.valueOf(rows.getString("subject_code")));
                }
            }
            List<Expert> experts = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                     SELECT_EXPERTS + " ORDER BY last_name, first_name");
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    experts.add(toExpert(rows, subjects.getOrDefault(rows.getLong("id"), List.of())));
                }
            }
            return experts;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the experts", e);
        }
    }

    @Override
    public Optional<Expert> findById(long id) {
        try (Connection connection = database.getConnection()) {
            return Optional.ofNullable(findById(connection, id));
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the expert " + id, e);
        }
    }

    static Expert findById(Connection connection, long id) throws SQLException {
        List<Subject> subjects = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                 "SELECT subject_code FROM expert_subjects WHERE expert_id = ? ORDER BY subject_code")) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    subjects.add(Subject.valueOf(rows.getString("subject_code")));
                }
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(SELECT_EXPERTS + " WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? toExpert(rows, subjects) : null;
            }
        }
    }

    @Override
    public long insert(Expert expert, String accountPasswordHash) {
        String sql = "INSERT INTO experts (first_name, last_name, email, phone, professional_license, specialty, "
            + "certification_status, certification_expiry, active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long id;
                try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    bind(statement, expert);
                    statement.setBoolean(9, expert.isActive());
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        keys.next();
                        id = keys.getLong(1);
                    }
                }
                insertSubjects(connection, id, expert.getSubjects());
                if (accountPasswordHash != null) {
                    JdbcUserDao.insertExpertAccount(connection, expert.withId(id), accountPasswordHash);
                }
                JdbcAuditLogDao.record(connection, AuditEntry.ofExpert(AuditAction.EXPERT_REGISTERED, expert.withId(id),
                    null));
                connection.commit();
                return id;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw duplicateOrFailure(e, expert);
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the expert " + expert.getEmail(), e);
        }
    }

    @Override
    public void issueAccountPassword(Expert expert, String passwordHash) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                JdbcUserDao.issueExpertPassword(connection, expert, passwordHash);
                JdbcAuditLogDao.record(connection, AuditEntry.ofExpert(AuditAction.EXPERT_PASSWORD_ISSUED, expert,
                    null));
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not issue a password for the expert " + expert.getId(), e);
        }
    }

    @Override
    public void update(Expert expert) {
        String sql = "UPDATE experts SET first_name = ?, last_name = ?, email = ?, phone = ?, "
            + "professional_license = ?, specialty = ?, certification_status = ?, certification_expiry = ? "
            + "WHERE id = ?";
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    bind(statement, expert);
                    statement.setLong(9, expert.getId());
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM expert_subjects WHERE expert_id = ?")) {
                    statement.setLong(1, expert.getId());
                    statement.executeUpdate();
                }
                insertSubjects(connection, expert.getId(), expert.getSubjects());
                JdbcUserDao.updateExpertAccount(connection, expert);
                JdbcAuditLogDao.record(connection, AuditEntry.ofExpert(AuditAction.EXPERT_UPDATED, expert, null));
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw duplicateOrFailure(e, expert);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the expert " + expert.getId(), e);
        }
    }

    @Override
    public void changeStatus(long id, boolean active, String reason) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(
                         "UPDATE experts SET active = ? WHERE id = ?")) {
                    statement.setBoolean(1, active);
                    statement.setLong(2, id);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                         "INSERT INTO expert_status_changes (expert_id, active, reason) VALUES (?, ?, ?)")) {
                    statement.setLong(1, id);
                    statement.setBoolean(2, active);
                    statement.setString(3, reason);
                    statement.executeUpdate();
                }
                Expert changed = findById(connection, id);
                if (changed != null) {
                    JdbcAuditLogDao.record(connection, AuditEntry.ofExpert(
                        active ? AuditAction.EXPERT_ACTIVATED : AuditAction.EXPERT_DEACTIVATED, changed, reason));
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not change the status of the expert " + id, e);
        }
    }

    private static void bind(PreparedStatement statement, Expert expert) throws SQLException {
        statement.setString(1, expert.getFirstName());
        statement.setString(2, expert.getLastName());
        statement.setString(3, expert.getEmail());
        statement.setString(4, expert.getPhone());
        statement.setString(5, expert.getProfessionalLicense());
        statement.setString(6, expert.getSpecialty());
        if (expert.getCertificationStatus() == null) {
            statement.setNull(7, Types.VARCHAR);
        } else {
            statement.setString(7, expert.getCertificationStatus().name());
        }
        statement.setDate(8, expert.getCertificationExpiry() == null ? null
            : Date.valueOf(expert.getCertificationExpiry()));
    }

    private static void insertSubjects(Connection connection, long expertId, List<Subject> subjects)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                 "INSERT INTO expert_subjects (expert_id, subject_code) VALUES (?, ?)")) {
            for (Subject subject : subjects) {
                statement.setLong(1, expertId);
                statement.setString(2, subject.name());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private static RuntimeException duplicateOrFailure(SQLIntegrityConstraintViolationException e, Expert expert) {
        if (e.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
            boolean licenseClashed = e.getMessage() != null && e.getMessage().contains("professional_license");
            return licenseClashed
                ? new DuplicateExpertException(DuplicateExpertException.Field.PROFESSIONAL_LICENSE,
                    expert.getProfessionalLicense(), e)
                : new DuplicateExpertException(DuplicateExpertException.Field.EMAIL, expert.getEmail(), e);
        }
        return new DataAccessException("Could not save the expert " + expert.getEmail(), e);
    }

    private static Expert toExpert(ResultSet row, List<Subject> subjects) throws SQLException {
        String status = row.getString("certification_status");
        Date expiry = row.getDate("certification_expiry");
        LocalDate expiryDate = expiry == null ? null : expiry.toLocalDate();
        return new Expert(row.getLong("id"), row.getString("first_name"), row.getString("last_name"),
            row.getString("email"), row.getString("phone"), row.getString("professional_license"),
            row.getString("specialty"), subjects, status == null ? null : CertificationStatus.valueOf(status),
            expiryDate, row.getBoolean("active"));
    }
}
