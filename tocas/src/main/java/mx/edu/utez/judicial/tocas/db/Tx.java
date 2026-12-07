package mx.edu.utez.judicial.tocas.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;

/** JDBC helpers: PreparedStatement only, explicit transactions. */
public final class Tx {
    private Tx() {}

    @FunctionalInterface public interface Work<T> { T run(Connection c) throws SQLException; }
    @FunctionalInterface public interface Binder { void bind(PreparedStatement ps) throws SQLException; }
    @FunctionalInterface public interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }

    public static final Binder NONE = ps -> { };

    public static <T> T read(Database db, Work<T> work) {
        try (Connection c = db.getConnection()) {
            return work.run(c);
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    public static <T> T write(Database db, Work<T> work) {
        try (Connection c = db.getConnection()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    public static <T> List<T> list(Connection c, String sql, Binder b, RowMapper<T> m) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            b.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(m.map(rs));
                }
                return out;
            }
        }
    }

    public static <T> Optional<T> one(Connection c, String sql, Binder b, RowMapper<T> m) throws SQLException {
        List<T> rows = list(c, sql, b, m);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public static int exec(Connection c, String sql, Binder b) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            b.bind(ps);
            return ps.executeUpdate();
        }
    }

    public static int insert(Connection c, String sql, Binder b) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            b.bind(ps);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                return k.next() ? k.getInt(1) : 0;
            }
        }
    }

    public static <T> List<T> list(Database db, String sql, Binder b, RowMapper<T> m) {
        return read(db, c -> list(c, sql, b, m));
    }

    public static <T> Optional<T> one(Database db, String sql, Binder b, RowMapper<T> m) {
        return read(db, c -> one(c, sql, b, m));
    }

    public static int update(Database db, String sql, Binder b) {
        return read(db, c -> exec(c, sql, b));
    }
}
