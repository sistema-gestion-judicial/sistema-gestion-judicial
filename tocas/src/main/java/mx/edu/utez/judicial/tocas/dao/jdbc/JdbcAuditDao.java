package mx.edu.utez.judicial.tocas.dao.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.tocas.db.Rs;
import mx.edu.utez.judicial.tocas.db.Tx;
import mx.edu.utez.judicial.tocas.domain.Domain.AuditRow;

public class JdbcAuditDao {
    private static final Logger LOG = Logger.getLogger(JdbcAuditDao.class.getName());
    private final Database db;

    public JdbcAuditDao(Database db) { this.db = db; }

    public static void log(Connection c, Integer userId, String accion, String entidad, String detalle) throws SQLException {
        Tx.exec(c, "INSERT INTO audit_log (user_id, accion, entidad, detalle) VALUES (?, ?, ?, ?)", ps -> {
            Rs.setInt(ps, 1, userId);
            ps.setString(2, accion);
            ps.setString(3, entidad);
            ps.setString(4, detalle);
        });
    }

    /** Never throws: an audit failure must not break the operation being audited. */
    public void log(Integer userId, String accion, String entidad, String detalle) {
        try {
            Tx.read(db, c -> {
                log(c, userId, accion, entidad, detalle);
                return null;
            });
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "No se pudo registrar en audit_log: " + e.getMessage());
        }
    }

    public List<AuditRow> list(String accion, String entidad, Integer userId, int limit, int offset) {
        StringBuilder sql = new StringBuilder("SELECT a.id, a.user_id, u.email, a.accion, a.entidad, a.detalle, a.fecha_hora "
            + "FROM audit_log a LEFT JOIN users u ON u.id = a.user_id WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (accion != null) { sql.append(" AND a.accion = ?"); params.add(accion); }
        if (entidad != null) { sql.append(" AND a.entidad = ?"); params.add(entidad); }
        if (userId != null) { sql.append(" AND a.user_id = ?"); params.add(userId); }
        sql.append(" ORDER BY a.fecha_hora DESC, a.id DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);
        return Tx.list(db, sql.toString(), ps -> {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
        }, rs -> new AuditRow(rs.getLong("id"), Rs.intOrNull(rs, "user_id"), rs.getString("email"),
            rs.getString("accion"), rs.getString("entidad"), rs.getString("detalle"), Rs.dateTime(rs, "fecha_hora")));
    }
}
