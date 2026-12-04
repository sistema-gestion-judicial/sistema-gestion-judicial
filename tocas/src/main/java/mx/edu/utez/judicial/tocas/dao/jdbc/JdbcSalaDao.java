package mx.edu.utez.judicial.tocas.dao.jdbc;

import java.util.HashMap;
import java.util.Map;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.tocas.db.Rs;
import mx.edu.utez.judicial.tocas.db.Tx;
import mx.edu.utez.judicial.tocas.domain.Domain.Sala;

public class JdbcSalaDao {
    private static final String SEL = "SELECT s.id, s.nombre, s.ubicacion, s.materia, s.magistrado_titular_id, "
        + "u.full_name AS titular_nombre, s.estado, s.fecha_libre, s.distrito FROM salas s "
        + "LEFT JOIN users u ON u.id = s.magistrado_titular_id";
    private final Database db;

    public JdbcSalaDao(Database db) { this.db = db; }

    static Sala map(ResultSet rs) throws SQLException {
        return new Sala(rs.getInt("id"), rs.getString("nombre"), rs.getString("ubicacion"), rs.getString("materia"),
            Rs.intOrNull(rs, "magistrado_titular_id"), rs.getString("titular_nombre"), rs.getString("estado"),
            Rs.date(rs, "fecha_libre"), rs.getString("distrito"));
    }

    public List<Sala> list() {
        return Tx.list(db, SEL + " ORDER BY s.nombre", Tx.NONE, JdbcSalaDao::map);
    }

    public Optional<Sala> findById(int id) {
        return Tx.one(db, SEL + " WHERE s.id = ?", ps -> ps.setInt(1, id), JdbcSalaDao::map);
    }

    public Optional<Sala> findForMateria(String materia) {
        return Tx.one(db, SEL + " WHERE s.materia = ? ORDER BY (s.magistrado_titular_id IS NOT NULL) DESC, "
            + "(s.estado = 'DISPONIBLE') DESC, s.id LIMIT 1", ps -> ps.setString(1, materia), JdbcSalaDao::map);
    }

    public int insert(String nombre, String ubicacion, String materia, Integer titularId, String estado, LocalDate fechaLibre,
                      String distrito) {
        return Tx.read(db, c -> Tx.insert(c, "INSERT INTO salas (nombre, ubicacion, materia, magistrado_titular_id, estado, fecha_libre, "
            + "distrito) VALUES (?, ?, ?, ?, ?, ?, ?)", ps -> {
                ps.setString(1, nombre);
                ps.setString(2, ubicacion);
                ps.setString(3, materia);
                Rs.setInt(ps, 4, titularId);
                ps.setString(5, estado);
                Rs.setDate(ps, 6, fechaLibre);
                ps.setString(7, distrito);
            }));
    }

    public void update(int id, String nombre, String ubicacion, String materia, Integer titularId, String estado, LocalDate fechaLibre,
                       String distrito) {
        Tx.update(db, "UPDATE salas SET nombre = ?, ubicacion = ?, materia = ?, magistrado_titular_id = ?, estado = ?, "
            + "fecha_libre = ?, distrito = ? WHERE id = ?", ps -> {
                ps.setString(1, nombre);
                ps.setString(2, ubicacion);
                ps.setString(3, materia);
                Rs.setInt(ps, 4, titularId);
                ps.setString(5, estado);
                Rs.setDate(ps, 6, fechaLibre);
                ps.setString(7, distrito);
                ps.setInt(8, id);
            });
    }

    /** Road km from the seat of a district to the seat of every other district it knows. */
    public Map<String, Integer> distancesFrom(String distrito) {
        Map<String, Integer> km = new HashMap<>();
        for (Object[] row : Tx.list(db, "SELECT destino, km FROM distancias_distritos WHERE origen = ?",
                ps -> ps.setString(1, distrito), rs -> new Object[]{rs.getString(1), rs.getInt(2)})) {
            km.put((String) row[0], (Integer) row[1]);
        }
        return km;
    }

    public void delete(int id) {
        Tx.update(db, "DELETE FROM salas WHERE id = ?", ps -> ps.setInt(1, id));
    }

    /** Makes the magistrate titular of the sala (and frees any other sala he held), in one transaction. */
    public void setTitular(int salaId, int magistradoId) {
        Tx.write(db, c -> {
            Tx.exec(c, "UPDATE salas SET magistrado_titular_id = NULL WHERE magistrado_titular_id = ?", ps -> ps.setInt(1, magistradoId));
            Tx.exec(c, "UPDATE salas SET magistrado_titular_id = ? WHERE id = ?", ps -> {
                ps.setInt(1, magistradoId);
                ps.setInt(2, salaId);
            });
            return null;
        });
    }

    public void clearTitular(int magistradoId) {
        Tx.update(db, "UPDATE salas SET magistrado_titular_id = NULL WHERE magistrado_titular_id = ?", ps -> ps.setInt(1, magistradoId));
    }
}
