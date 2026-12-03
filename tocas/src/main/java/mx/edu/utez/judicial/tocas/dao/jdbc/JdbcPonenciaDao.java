package mx.edu.utez.judicial.tocas.dao.jdbc;

import java.time.LocalDate;
import java.util.List;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.tocas.db.Rs;
import mx.edu.utez.judicial.tocas.db.Tx;
import mx.edu.utez.judicial.tocas.domain.Domain.Ponencia;

public class JdbcPonenciaDao {
    private static final String SEL = "SELECT id, toca_id, magistrado_id, fecha_ponencia, anotacion, created_at FROM ponencias";
    private final Database db;

    public JdbcPonenciaDao(Database db) { this.db = db; }

    public List<Ponencia> listByToca(int tocaId) {
        return Tx.list(db, SEL + " WHERE toca_id = ? ORDER BY created_at DESC, id DESC", ps -> ps.setInt(1, tocaId),
            rs -> new Ponencia(rs.getInt("id"), rs.getInt("toca_id"), rs.getInt("magistrado_id"), Rs.date(rs, "fecha_ponencia"),
                rs.getString("anotacion"), Rs.dateTime(rs, "created_at")));
    }

    /** Inserts the ponencia; a NUEVA toca with a scheduled date becomes PROXIMA (same transaction). */
    public Ponencia create(int tocaId, int magistradoId, LocalDate fecha, String anotacion) {
        int id = Tx.write(db, c -> {
            int pid = Tx.insert(c, "INSERT INTO ponencias (toca_id, magistrado_id, fecha_ponencia, anotacion) VALUES (?, ?, ?, ?)", ps -> {
                ps.setInt(1, tocaId);
                ps.setInt(2, magistradoId);
                Rs.setDate(ps, 3, fecha);
                ps.setString(4, anotacion);
            });
            if (fecha != null) {
                Tx.exec(c, "UPDATE tocas SET estado = 'PROXIMA' WHERE id = ? AND estado = 'NUEVA'", ps -> ps.setInt(1, tocaId));
            }
            JdbcAuditDao.log(c, magistradoId, "CREAR_PONENCIA", "ponencias", "toca " + tocaId + (fecha == null ? "" : " · fecha " + fecha));
            return pid;
        });
        return Tx.one(db, SEL + " WHERE id = ?", ps -> ps.setInt(1, id),
            rs -> new Ponencia(rs.getInt("id"), rs.getInt("toca_id"), rs.getInt("magistrado_id"), Rs.date(rs, "fecha_ponencia"),
                rs.getString("anotacion"), Rs.dateTime(rs, "created_at"))).orElseThrow();
    }
}
