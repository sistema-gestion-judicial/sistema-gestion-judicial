package mx.edu.utez.judicial.peritos.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.peritos.model.AuditEntry;

public class JdbcAuditLogDao implements AuditLogDao {

    private final Database database;

    public JdbcAuditLogDao(Database database) {
        this.database = database;
    }

    static void record(Connection connection, AuditEntry entry) throws SQLException {
        String sql = "INSERT INTO audit_log (occurred_at, actor_type, actor_name, action, entity_type, entity_id, "
            + "entity_label, folio, status, reason) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.valueOf(entry.getOccurredAt()));
            statement.setString(2, entry.getActorType());
            statement.setString(3, entry.getActorName());
            statement.setString(4, entry.getAction());
            statement.setString(5, entry.getEntityType());
            statement.setString(6, entry.getEntityId());
            statement.setString(7, entry.getEntityLabel());
            statement.setString(8, entry.getFolio());
            statement.setString(9, entry.getStatus());
            statement.setString(10, entry.getReason());
            statement.executeUpdate();
        }
    }

    @Override
    public List<AuditEntry> findAll() {
        String sql = "SELECT id, occurred_at, actor_type, actor_name, action, entity_type, entity_id, entity_label, "
            + "folio, status, reason FROM audit_log ORDER BY occurred_at DESC, id DESC";
        List<AuditEntry> entries = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                entries.add(new AuditEntry(rows.getLong("id"), rows.getTimestamp("occurred_at").toLocalDateTime(),
                    rows.getString("actor_type"), rows.getString("actor_name"), rows.getString("action"),
                    rows.getString("entity_type"), rows.getString("entity_id"), rows.getString("entity_label"),
                    rows.getString("folio"), rows.getString("status"), rows.getString("reason")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the audit log", e);
        }
        return entries;
    }
}
