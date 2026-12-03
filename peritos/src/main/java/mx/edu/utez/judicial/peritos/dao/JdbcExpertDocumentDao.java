package mx.edu.utez.judicial.peritos.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.DocumentKind;
import mx.edu.utez.judicial.peritos.model.ExpertDocument;

public class JdbcExpertDocumentDao implements ExpertDocumentDao {

    private final Database database;

    public JdbcExpertDocumentDao(Database database) {
        this.database = database;
    }

    @Override
    public List<ExpertDocument> findByExpert(long expertId) {
        String sql = "SELECT id, expert_id, kind, file_name, size_bytes, stored_path, uploaded_at FROM expert_documents "
            + "WHERE expert_id = ? ORDER BY uploaded_at, id";
        List<ExpertDocument> documents = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, expertId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    documents.add(new ExpertDocument(rows.getLong("id"), rows.getLong("expert_id"),
                        DocumentKind.fromCode(rows.getString("kind")), rows.getString("file_name"), rows.getInt("size_bytes"), rows.getString("stored_path"),
                        rows.getTimestamp("uploaded_at").toLocalDateTime()));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the documents of the expert " + expertId, e);
        }
        return documents;
    }

    @Override
    public long insert(ExpertDocument document) {
        String sql = "INSERT INTO expert_documents (expert_id, kind, file_name, size_bytes, stored_path, uploaded_at) "
            + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long id;
                try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1, document.getExpertId());
                    statement.setString(2, document.getKind() == null ? null : document.getKind().name());
                    statement.setString(3, document.getFileName());
                    statement.setInt(4, document.getSizeBytes());
                    statement.setString(5, document.getStoredPath());
                    statement.setTimestamp(6, Timestamp.valueOf(document.getUploadedAt()));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        keys.next();
                        id = keys.getLong(1);
                    }
                }
                Expert expert = JdbcExpertDao.findById(connection, document.getExpertId());
                if (expert != null) {
                    JdbcAuditLogDao.record(connection,
                        AuditEntry.ofExpert(AuditAction.DOCUMENT_UPLOADED, expert, document.getFileName()));
                }
                connection.commit();
                return id;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the document " + document.getFileName(), e);
        }
    }
}
