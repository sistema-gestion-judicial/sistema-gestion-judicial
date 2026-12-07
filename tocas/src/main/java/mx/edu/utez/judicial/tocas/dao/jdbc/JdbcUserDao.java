package mx.edu.utez.judicial.tocas.dao.jdbc;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.tocas.db.Rs;
import mx.edu.utez.judicial.tocas.db.Tx;
import mx.edu.utez.judicial.tocas.domain.Domain.Credentials;
import mx.edu.utez.judicial.tocas.domain.Domain.UserRow;

public class JdbcUserDao {
    private static final String SEL = "SELECT id, email, full_name, role, active, created_at FROM users";
    private final Database db;

    public JdbcUserDao(Database db) { this.db = db; }

    static UserRow map(ResultSet rs) throws SQLException {
        return new UserRow(rs.getInt("id"), rs.getString("email"), rs.getString("full_name"),
            rs.getString("role"), rs.getBoolean("active"), Rs.dateTime(rs, "created_at"));
    }

    public long count() {
        return Tx.one(db, "SELECT COUNT(*) AS n FROM users", Tx.NONE, rs -> rs.getLong("n")).orElse(0L);
    }

    public Optional<Credentials> findCredentials(String email) {
        return Tx.one(db, "SELECT id, email, full_name, role, active, created_at, password_hash, salt FROM users WHERE email = ?",
            ps -> ps.setString(1, email),
            rs -> new Credentials(map(rs), rs.getString("password_hash"), rs.getString("salt")));
    }

    public Optional<UserRow> findById(int id) {
        return Tx.one(db, SEL + " WHERE id = ?", ps -> ps.setInt(1, id), JdbcUserDao::map);
    }

    public List<UserRow> list(String role) {
        if (role == null) {
            return Tx.list(db, SEL + " ORDER BY full_name", Tx.NONE, JdbcUserDao::map);
        }
        return Tx.list(db, SEL + " WHERE role = ? ORDER BY full_name", ps -> ps.setString(1, role), JdbcUserDao::map);
    }

    public static int insert(Connection c, String email, String fullName, String role, String hash, String salt) throws SQLException {
        return Tx.insert(c, "INSERT INTO users (email, full_name, role, password_hash, salt) VALUES (?, ?, ?, ?, ?)", ps -> {
            ps.setString(1, email);
            ps.setString(2, fullName);
            ps.setString(3, role);
            ps.setString(4, hash);
            ps.setString(5, salt);
        });
    }

    public int insert(String email, String fullName, String role, String hash, String salt) {
        return Tx.read(db, c -> insert(c, email, fullName, role, hash, salt));
    }

    public void update(int id, String email, String fullName, String role, boolean active) {
        Tx.update(db, "UPDATE users SET email = ?, full_name = ?, role = ?, active = ? WHERE id = ?", ps -> {
            ps.setString(1, email);
            ps.setString(2, fullName);
            ps.setString(3, role);
            ps.setBoolean(4, active);
            ps.setInt(5, id);
        });
    }

    public void updatePassword(int id, String hash, String salt) {
        updatePassword(id, hash, salt, false);
    }

    /** mustChange = true for a generated password, which the user must replace at the next sign in. */
    public void updatePassword(int id, String hash, String salt, boolean mustChange) {
        Tx.update(db, "UPDATE users SET password_hash = ?, salt = ?, must_change_password = ? WHERE id = ?", ps -> {
            ps.setString(1, hash);
            ps.setString(2, salt);
            ps.setBoolean(3, mustChange);
            ps.setInt(4, id);
        });
    }

    /** Whether the account still has a generated password; false when it does not exist. */
    public boolean mustChangePassword(int id) {
        return Tx.one(db, "SELECT must_change_password FROM users WHERE id = ?", ps -> ps.setInt(1, id),
            rs -> rs.getBoolean("must_change_password")).orElse(false);
    }

    public void requirePasswordChange(int id) {
        Tx.update(db, "UPDATE users SET must_change_password = 1 WHERE id = ?", ps -> ps.setInt(1, id));
    }
}
