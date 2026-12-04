package mx.edu.utez.judicial.tocas.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.tocas.db.Rs;
import mx.edu.utez.judicial.tocas.db.Tx;
import mx.edu.utez.judicial.tocas.domain.Domain.TocaResolution;
import mx.edu.utez.judicial.tocas.domain.TocasException;

public class JdbcResolutionDao {
    private static final String SEL = "SELECT id, toca_id, resultando, considerando, puntos_resolutivos, estado, fecha_guardado "
        + "FROM resolutions WHERE toca_id = ?";
    private final Database db;

    public JdbcResolutionDao(Database db) { this.db = db; }

    private static TocaResolution map(ResultSet rs) throws SQLException {
        return new TocaResolution(rs.getInt("id"), rs.getInt("toca_id"), rs.getString("resultando"), rs.getString("considerando"),
            rs.getString("puntos_resolutivos"), rs.getString("estado"), Rs.dateTime(rs, "fecha_guardado"));
    }

    public Optional<TocaResolution> find(int tocaId) {
        return Tx.one(db, SEL, ps -> ps.setInt(1, tocaId), JdbcResolutionDao::map);
    }

    /** Upserts the BORRADOR; a FINALIZADA resolution is locked. */
    public TocaResolution saveDraft(int tocaId, int userId, String resultando, String considerando, String puntos) {
        Tx.write(db, c -> {
            Optional<String> estado = Tx.one(c, "SELECT estado FROM resolutions WHERE toca_id = ? FOR UPDATE",
                ps -> ps.setInt(1, tocaId), rs -> rs.getString("estado"));
            if (estado.isPresent() && "FINALIZADA".equals(estado.get())) {
                throw new TocasException(409, "RESOLUTION_LOCKED", "La resolución ya fue finalizada y no puede editarse.");
            }
            Tx.Binder b = ps -> {
                ps.setString(1, resultando);
                ps.setString(2, considerando);
                ps.setString(3, puntos);
                ps.setInt(4, tocaId);
            };
            if (estado.isPresent()) {
                Tx.exec(c, "UPDATE resolutions SET resultando = ?, considerando = ?, puntos_resolutivos = ?, "
                    + "fecha_guardado = NOW() WHERE toca_id = ?", b);
            } else {
                Tx.exec(c, "INSERT INTO resolutions (resultando, considerando, puntos_resolutivos, toca_id, estado, fecha_guardado) "
                    + "VALUES (?, ?, ?, ?, 'BORRADOR', NOW())", b);
            }
            JdbcAuditDao.log(c, userId, "GUARDAR_BORRADOR", "resolutions", "toca " + tocaId);
            return null;
        });
        return find(tocaId).orElseThrow();
    }

    /** Locks the resolution and concludes the toca, atomically. */
    public TocaResolution finalizeResolution(int tocaId, int userId) {
        Tx.write(db, c -> {
            Optional<TocaResolution> cur = Tx.one(c, SEL + " FOR UPDATE", ps -> ps.setInt(1, tocaId), JdbcResolutionDao::map);
            if (cur.isEmpty()) {
                throw new TocasException(409, "RESOLUTION_INCOMPLETE", "Guarde un borrador antes de finalizar.");
            }
            TocaResolution r = cur.get();
            if ("FINALIZADA".equals(r.estado())) {
                throw new TocasException(409, "RESOLUTION_LOCKED", "La resolución ya fue finalizada.");
            }
            if (blank(r.resultando()) || blank(r.considerando()) || blank(r.puntosResolutivos())) {
                throw new TocasException(422, "RESOLUTION_INCOMPLETE", "Complete resultando, considerando y puntos resolutivos.");
            }
            Tx.exec(c, "UPDATE resolutions SET estado = 'FINALIZADA', fecha_guardado = NOW() WHERE toca_id = ?", ps -> ps.setInt(1, tocaId));
            Tx.exec(c, "UPDATE tocas SET estado = 'CONCLUIDA', fecha_conclusion = CURRENT_DATE WHERE id = ?", ps -> ps.setInt(1, tocaId));
            JdbcAuditDao.log(c, userId, "FINALIZAR_RESOLUCION", "resolutions", "toca " + tocaId);
            return null;
        });
        return find(tocaId).orElseThrow();
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }
}
