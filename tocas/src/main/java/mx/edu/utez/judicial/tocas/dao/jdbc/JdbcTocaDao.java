package mx.edu.utez.judicial.tocas.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.tocas.db.Rs;
import mx.edu.utez.judicial.tocas.db.Tx;
import mx.edu.utez.judicial.tocas.domain.Domain.NewDocument;
import mx.edu.utez.judicial.tocas.domain.Domain.NewToca;
import mx.edu.utez.judicial.tocas.domain.Domain.ReportRow;
import mx.edu.utez.judicial.tocas.domain.Domain.Toca;
import mx.edu.utez.judicial.tocas.domain.Domain.TocaDocument;

public class JdbcTocaDao {
    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger(JdbcTocaDao.class.getName());
    private static final String SEL = "SELECT t.id, t.folio, t.expediente_origen, t.materia, t.juzgado_origen, t.actor, "
        + "t.demandado, t.sala_id, s.nombre AS sala_nombre, t.magistrado_id, u.full_name AS magistrado_nombre, t.estado, "
        + "t.fecha_recepcion, t.fecha_conclusion FROM tocas t JOIN salas s ON s.id = t.sala_id "
        + "LEFT JOIN users u ON u.id = t.magistrado_id";
    private final Database db;

    public JdbcTocaDao(Database db) { this.db = db; }

    static Toca map(ResultSet rs) throws SQLException {
        return new Toca(rs.getInt("id"), rs.getString("folio"), rs.getString("expediente_origen"), rs.getString("materia"),
            rs.getString("juzgado_origen"), rs.getString("actor"), rs.getString("demandado"), rs.getInt("sala_id"),
            rs.getString("sala_nombre"), Rs.intOrNull(rs, "magistrado_id"), rs.getString("magistrado_nombre"),
            rs.getString("estado"), Rs.date(rs, "fecha_recepcion"), Rs.date(rs, "fecha_conclusion"));
    }

    public List<Toca> listByMagistrado(int magistradoId, String estado) {
        List<Object> p = new ArrayList<>();
        p.add(magistradoId);
        String sql = SEL + " WHERE t.magistrado_id = ?";
        if (estado != null) { sql += " AND t.estado = ?"; p.add(estado); }
        return Tx.list(db, sql + " ORDER BY t.fecha_recepcion DESC, t.id DESC", bind(p), JdbcTocaDao::map);
    }

    public List<Toca> listAll(String estado, Integer salaId) {
        List<Object> p = new ArrayList<>();
        String sql = SEL + " WHERE 1 = 1";
        if (estado != null) { sql += " AND t.estado = ?"; p.add(estado); }
        if (salaId != null) { sql += " AND t.sala_id = ?"; p.add(salaId); }
        return Tx.list(db, sql + " ORDER BY t.fecha_recepcion DESC, t.id DESC", bind(p), JdbcTocaDao::map);
    }

    private static Tx.Binder bind(List<Object> p) {
        return ps -> {
            for (int i = 0; i < p.size(); i++) ps.setObject(i + 1, p.get(i));
        };
    }

    public Optional<Toca> findById(int id) {
        return Tx.one(db, SEL + " WHERE t.id = ?", ps -> ps.setInt(1, id), JdbcTocaDao::map);
    }

    public boolean existsExpediente(String expediente) {
        return Tx.one(db, "SELECT id FROM tocas WHERE expediente_origen = ?", ps -> ps.setString(1, expediente),
            rs -> rs.getInt("id")).isPresent();
    }

    /** The sala of the latest toca of that case file: it is forewarned and must hear the case file again. */
    /** Active tocas (not concluded) per sala id; salas with none are absent. */
    public java.util.Map<Integer, Integer> activeCountBySala() {
        java.util.Map<Integer, Integer> counts = new java.util.HashMap<>();
        for (int[] row : Tx.list(db, "SELECT sala_id, COUNT(*) AS n FROM tocas WHERE estado <> 'CONCLUIDA' GROUP BY sala_id",
                Tx.NONE, rs -> new int[]{rs.getInt("sala_id"), rs.getInt("n")})) {
            counts.put(row[0], row[1]);
        }
        return counts;
    }

    public Optional<Integer> salaOfExpediente(String expediente) {
        return Tx.one(db, "SELECT sala_id FROM tocas WHERE expediente_origen = ? ORDER BY id DESC LIMIT 1",
            ps -> ps.setString(1, expediente), rs -> rs.getInt("sala_id"));
    }

    /** Creates the toca (folio T-000418/2026) and its documents in one transaction. */
    public Toca receive(NewToca n, List<NewDocument> docs) {
        int id = Tx.write(db, c -> {
            int anio = n.fechaRecepcion().getYear();
            int num = Tx.one(c, "SELECT COALESCE(MAX(folio_num), 0) + 1 AS n FROM tocas WHERE folio_anio = ? FOR UPDATE",
                ps -> ps.setInt(1, anio), rs -> rs.getInt("n")).orElse(1);
            String folio = String.format("T-%06d/%d", num, anio);
            int tocaId = Tx.insert(c, "INSERT INTO tocas (folio, folio_num, folio_anio, expediente_origen, materia, juzgado_origen, "
                + "actor, demandado, sala_id, magistrado_id, estado, fecha_recepcion) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'NUEVA', ?)", ps -> {
                    ps.setString(1, folio);
                    ps.setInt(2, num);
                    ps.setInt(3, anio);
                    ps.setString(4, n.expedienteOrigen());
                    ps.setString(5, n.materia());
                    ps.setString(6, n.juzgadoOrigen());
                    ps.setString(7, n.actor());
                    ps.setString(8, n.demandado());
                    ps.setInt(9, n.salaId());
                    Rs.setInt(ps, 10, n.magistradoId());
                    Rs.setDate(ps, 11, n.fechaRecepcion());
                });
            for (NewDocument d : docs) {
                Tx.insert(c, "INSERT INTO toca_documents (toca_id, instancia, titulo, paginas, url_pdf, fecha) VALUES (?, ?, ?, ?, ?, ?)", ps -> {
                    ps.setInt(1, tocaId);
                    ps.setString(2, d.instancia());
                    ps.setString(3, d.titulo());
                    ps.setInt(4, d.paginas());
                    ps.setString(5, d.urlPdf());
                    Rs.setDate(ps, 6, d.fecha());
                });
            }
            JdbcAuditDao.log(c, null, "RECIBIR_TOCA", "tocas", folio + " · expediente " + n.expedienteOrigen());
            return tocaId;
        });
        Toca toca = findById(id).orElseThrow();
        notifyNewToca(toca, toca.magistradoId());
        return toca;
    }

    /**
     * "Nueva toca asignada a su sala" for the magistrate, as the screens show it (Notificaciones, top bar counter).
     * Written after the toca is saved and never throws: a failed notice must not undo or reject the reception.
     */
    private void notifyNewToca(Toca t, Integer magistradoId) {
        if (magistradoId == null) return; // nobody to tell yet: the notice goes out when the admin assigns one
        try {
            Tx.update(db, "INSERT INTO notifications (user_id, toca_id, notif_type, title, message, created_at, is_read) "
                + "VALUES (?, ?, 'NEW_APPEAL', 'Nueva toca asignada a su sala', ?, ?, FALSE)", ps -> {
                    ps.setInt(1, magistradoId);
                    ps.setInt(2, t.id());
                    ps.setString(3, "Toca " + t.folio() + " · " + t.actor() + " vs " + t.demandado() + " · " + t.juzgadoOrigen());
                    ps.setObject(4, mx.edu.utez.judicial.tocas.service.AppClock.now());
                });
        } catch (RuntimeException e) {
            LOG.log(java.util.logging.Level.WARNING, "No se pudo crear el aviso de la toca " + t.folio() + ": " + e.getMessage());
        }
    }

    public void assign(int id, int salaId, Integer magistradoId) {
        Integer before = findById(id).map(Toca::magistradoId).orElse(null);
        Tx.update(db, "UPDATE tocas SET sala_id = ?, magistrado_id = ? WHERE id = ?", ps -> {
            ps.setInt(1, salaId);
            Rs.setInt(ps, 2, magistradoId);
            ps.setInt(3, id);
        });
        // the newly assigned magistrate gets the same notice as on reception
        if (magistradoId != null && !magistradoId.equals(before)) findById(id).ifPresent(t -> notifyNewToca(t, magistradoId));
    }

    public List<TocaDocument> documents(int tocaId, String instancia) {
        String sql = "SELECT id, toca_id, instancia, titulo, paginas, url_pdf, fecha FROM toca_documents WHERE toca_id = ?"
            + (instancia == null ? "" : " AND instancia = ?") + " ORDER BY fecha, id";
        return Tx.list(db, sql, ps -> {
            ps.setInt(1, tocaId);
            if (instancia != null) ps.setString(2, instancia);
        }, rs -> new TocaDocument(rs.getInt("id"), rs.getInt("toca_id"), rs.getString("instancia"), rs.getString("titulo"),
            rs.getInt("paginas"), rs.getString("url_pdf"), Rs.date(rs, "fecha")));
    }

    /** Workload per sala and magistrate (Reporte a Oficialía). */
    public List<ReportRow> report() {
        return Tx.list(db, "SELECT s.id AS sala_id, s.nombre AS sala, u.id AS magistrado_id, u.full_name AS magistrado, "
            + "COUNT(t.id) AS total, COALESCE(SUM(t.estado = 'NUEVA'), 0) AS nuevas, "
            + "COALESCE(SUM(t.estado = 'PROXIMA'), 0) AS proximas, COALESCE(SUM(t.estado = 'CONCLUIDA'), 0) AS concluidas "
            + "FROM salas s LEFT JOIN tocas t ON t.sala_id = s.id "
            + "LEFT JOIN users u ON u.id = COALESCE(t.magistrado_id, s.magistrado_titular_id) "
            + "GROUP BY s.id, s.nombre, u.id, u.full_name ORDER BY s.nombre, u.full_name", Tx.NONE,
            rs -> new ReportRow(rs.getInt("sala_id"), rs.getString("sala"), Rs.intOrNull(rs, "magistrado_id"),
                rs.getString("magistrado"), rs.getLong("total"), rs.getLong("nuevas"), rs.getLong("proximas"),
                rs.getLong("concluidas")));
    }
}
