package mx.edu.utez.judicial.peritos.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.model.UserAccount;
import mx.edu.utez.judicial.peritos.model.UserRole;

public class JdbcUserDao implements UserDao {

    private static final String SELECT_ACCOUNTS = "SELECT u.id, u.role, u.expert_id, u.password_hash, "
        + "u.must_change_password, u.email, "
        + "COALESCE(e.first_name, u.first_name) AS first_name, COALESCE(e.last_name, u.last_name) AS last_name, "
        + "(u.active AND (e.id IS NULL OR e.active)) AS usable "
        + "FROM users u LEFT JOIN experts e ON e.id = u.expert_id ";

    private final Database database;

    public JdbcUserDao(Database database) {
        this.database = database;
    }

    @Override
    public long count() {
        try (Connection connection = database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM users")) {
            rows.next();
            return rows.getLong(1);
        } catch (SQLException e) {
            throw new DataAccessException("Could not count the user accounts", e);
        }
    }

    @Override
    public Optional<UserAccount> findByEmail(String email) {
        return findOne(SELECT_ACCOUNTS + "WHERE u.email = ?", UserDao.normalize(email));
    }

    @Override
    public Optional<UserAccount> findById(long id) {
        return findOne(SELECT_ACCOUNTS + "WHERE u.id = ?", id);
    }

    @Override
    public boolean emailTaken(String email, Long ownExpertId) {
        String sql = "SELECT COUNT(*) FROM users WHERE email = ? AND (expert_id IS NULL OR expert_id <> ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, UserDao.normalize(email));
            statement.setLong(2, ownExpertId == null ? -1 : ownExpertId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check the e-mail of a user account", e);
        }
    }

    @Override
    public long insert(String firstName, String lastName, String email, UserRole role, Long expertId,
                       String passwordHash, boolean mustChangePassword) {
        try (Connection connection = database.getConnection()) {
            return insert(connection, firstName, lastName, email, role, expertId, passwordHash, mustChangePassword);
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the user account " + UserDao.normalize(email), e);
        }
    }

    static long insertExpertAccount(Connection connection, Expert expert, String passwordHash) throws SQLException {
        return insert(connection, expert.getFirstName(), expert.getLastName(), expert.getEmail(), UserRole.EXPERT,
            expert.getId(), passwordHash, true);
    }

    static void issueExpertPassword(Connection connection, Expert expert, String passwordHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ?, must_change_password = TRUE WHERE expert_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, passwordHash);
            statement.setLong(2, expert.getId());
            if (statement.executeUpdate() > 0) {
                return;
            }
        }
        insertExpertAccount(connection, expert, passwordHash);
    }

    static void updateExpertAccount(Connection connection, Expert expert) throws SQLException {
        String sql = "UPDATE users SET first_name = ?, last_name = ?, email = ? WHERE expert_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, expert.getFirstName());
            statement.setString(2, expert.getLastName());
            statement.setString(3, UserDao.normalize(expert.getEmail()));
            statement.setLong(4, expert.getId());
            statement.executeUpdate();
        }
    }

    @Override
    public void updatePassword(long id, String passwordHash, boolean mustChangePassword) {
        String sql = "UPDATE users SET password_hash = ?, must_change_password = ? WHERE id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, passwordHash);
            statement.setBoolean(2, mustChangePassword);
            statement.setLong(3, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not change the password of the user " + id, e);
        }
    }

    @Override
    public Optional<LocalDateTime> noticesSeenAt(long id) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "SELECT notices_seen_at FROM users WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet row = statement.executeQuery()) {
                Timestamp seen = row.next() ? row.getTimestamp(1) : null;
                return Optional.ofNullable(seen).map(Timestamp::toLocalDateTime);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the notices of the user " + id, e);
        }
    }

    @Override
    public void markNoticesSeen(long id, LocalDateTime at) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "UPDATE users SET notices_seen_at = ? WHERE id = ?")) {
            statement.setTimestamp(1, Timestamp.valueOf(at));
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not mark the notices of the user " + id, e);
        }
    }

    private static long insert(Connection connection, String firstName, String lastName, String email,
                               UserRole role, Long expertId, String passwordHash, boolean mustChangePassword)
            throws SQLException {
        String sql = "INSERT INTO users (first_name, last_name, email, role, expert_id, password_hash, "
            + "must_change_password) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, firstName);
            statement.setString(2, lastName);
            statement.setString(3, UserDao.normalize(email));
            statement.setString(4, role.name());
            if (expertId == null) {
                statement.setNull(5, Types.BIGINT);
            } else {
                statement.setLong(5, expertId);
            }
            statement.setString(6, passwordHash);
            statement.setBoolean(7, mustChangePassword);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private Optional<UserAccount> findOne(String sql, Object key) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, key);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(toAccount(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read a user account", e);
        }
    }

    private static UserAccount toAccount(ResultSet rows) throws SQLException {
        long expertId = rows.getLong("expert_id");
        Long expert = rows.wasNull() ? null : expertId;
        User user = new User(rows.getLong("id"), rows.getString("first_name"), rows.getString("last_name"),
            rows.getString("email"), UserRole.valueOf(rows.getString("role")), expert,
            rows.getBoolean("must_change_password"));
        return new UserAccount(user, rows.getString("password_hash"), rows.getBoolean("usable"));
    }
}
