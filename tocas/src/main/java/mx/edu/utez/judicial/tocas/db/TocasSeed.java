package mx.edu.utez.judicial.tocas.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.tocas.dao.DocumentDao;
import mx.edu.utez.judicial.tocas.dao.SeedSnapshot;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.model.Appeal;
import mx.edu.utez.judicial.tocas.model.AuditEntry;
import mx.edu.utez.judicial.tocas.model.CaseDocument;
import mx.edu.utez.judicial.tocas.model.Hearing;
import mx.edu.utez.judicial.tocas.model.HearingEntry;
import mx.edu.utez.judicial.tocas.model.Notification;
import mx.edu.utez.judicial.tocas.model.Resolution;
import mx.edu.utez.judicial.tocas.model.User;
import mx.edu.utez.judicial.tocas.service.HearingService;
import mx.edu.utez.judicial.tocas.service.PasswordHasher;

/**
 * Loads MySQL with the very same records as MemoryStore (users, salas, tocas, documents, hearings, annotations,
 * audit trail, notifications, resolutions) so both modes behave identically, plus the two API admin accounts.
 *
 * Full replace (upsert by id, legacy test rows renamed/removed) happens the first time, when SEED_VERSION changes
 * or when TOCAS_SEED_RESET=true. On the other boots only missing seed rows are inserted, so changes made from the
 * screens stay permanent.
 */
public final class TocasSeed {
    private static final Logger LOG = Logger.getLogger(TocasSeed.class.getName());

    public static final String SEED_VERSION = "memorystore-2026-12-02";

    public static final String ADMIN_EMAIL = "admin@tocas.test";
    public static final String ADMIN_PASSWORD = "Admin2026!";
    public static final String ADMIN_TOCAS_EMAIL = "admintocas@tocas.test";
    public static final String ADMIN_TOCAS_PASSWORD = "AdminTocas2026!";
    public static final String MAGISTRADO_EMAIL = "rsalgado@utez.edu.mx";
    public static final String MAGISTRADO_PASSWORD = "Magistrado2026!";

    private TocasSeed() {}

    /**
     * The demo users (with the passwords above), salas and tocas go into MySQL only with TOCAS_SAMPLE_DATA=true, for
     * development and demos. Production leaves it unset: its administrator is registered from Oficialía.
     */
    public static boolean sampleDataWanted(java.util.function.Function<String, String> env) {
        return "true".equalsIgnoreCase(env.apply("TOCAS_SAMPLE_DATA"));
    }

    /** Kept for compatibility: now syncs the MemoryStore seed. */
    public static void seedIfEmpty(Database db) {
        syncFromMemoryStore(db);
    }

    public static void syncFromMemoryStore(Database db) {
        final boolean overwrite = needsOverwrite(db);
        List<User> users = SeedSnapshot.users();
        List<Appeal> appeals = SeedSnapshot.appeals();
        List<Hearing> hearings = SeedSnapshot.hearings();
        List<AuditEntry> audit = SeedSnapshot.audit();
        List<Notification> notifications = SeedSnapshot.notifications();
        List<Resolution> resolutions = SeedSnapshot.resolutions();

        // users: magistrates of MemoryStore keep their ids, the two API admins come right after
        List<Object[]> userRows = new ArrayList<>();
        int maxId = 0;
        for (User u : users) {
            maxId = Math.max(maxId, u.getId());
            userRows.add(new Object[]{u.getId(), u.getEmail().toLowerCase(), u.getFullName(), Domain.MAGISTRADO,
                u.getPasswordHash(), u.getSalt(), true, u.getUsername(), u.getRoleTitle()});
        }
        userRows.add(adminRow(maxId + 1, ADMIN_EMAIL, "Administrador del Sistema", Domain.ADMINISTRADOR, ADMIN_PASSWORD, "admin"));
        userRows.add(adminRow(maxId + 2, ADMIN_TOCAS_EMAIL, "Administrador de Tocas", Domain.ADMIN_TOCAS, ADMIN_TOCAS_PASSWORD, "admintocas"));

        // salas: one per room of MemoryStore (titular = its magistrate) plus a familiar one for the API
        Map<String, Integer> salaIds = new LinkedHashMap<>();
        List<Object[]> salaRows = new ArrayList<>();
        for (User u : users) {
            String room = u.getRoomName();
            if (room == null || room.isBlank() || salaIds.containsKey(room)) continue;
            int id = salaIds.size() + 1;
            salaIds.put(room, id);
            salaRows.add(new Object[]{id, room, HearingService.location(room), "CIV", u.getId(), "OCUPADA", null, "CVA"});
        }
        // Two family salas in different districts, so a case file of Cuautla and one of Jojutla get different ones first
        salaRows.add(new Object[]{salaIds.size() + 1, "Primera Sala Familiar", "Edificio A, piso 1", "FAM", null, "DISPONIBLE", LocalDate.of(2026, 12, 15), "CUA"});
        salaRows.add(new Object[]{salaIds.size() + 2, "Segunda Sala Familiar", "Edificio B, planta baja", "FAM", null, "DISPONIBLE", null, "CVA"});

        // tocas + documents
        Set<Integer> withUpcoming = new HashSet<>();
        for (Hearing h : hearings) {
            if ("UPCOMING".equals(h.getStatus())) withUpcoming.add(h.getAppealId());
        }
        List<Object[]> tocaRows = new ArrayList<>();
        List<Object[]> docRows = new ArrayList<>();
        List<Object[]> tocaKeys = new ArrayList<>();
        for (Appeal a : appeals) {
            String estado = a.isConcluded() ? "CONCLUIDA" : withUpcoming.contains(a.getId()) ? "PROXIMA" : "NUEVA";
            Integer salaId = salaIds.get(a.getRoomName());
            tocaRows.add(new Object[]{a.getId(), a.getNumber(), a.getId(), folioYear(a), a.getOriginFile(), "CIV", a.getOriginCourt(),
                a.getPlaintiff(), a.getDefendant(), salaId == null ? 1 : salaId, a.getOwnerId(), estado, a.getReceivedDate(), a.getConcludedDate()});
            tocaKeys.add(new Object[]{a.getId(), a.getNumber(), a.getOriginFile()});
            for (CaseDocument d : DocumentDao.template(a)) {
                docRows.add(new Object[]{d.getId(), a.getId(), "FIRST".equals(d.getInstance()) ? "PRIMERA_INSTANCIA" : "SEGUNDA_INSTANCIA",
                    d.getName(), d.getPages(), null, d.getDate()});
            }
        }

        List<Object[]> resolutionRows = new ArrayList<>();
        for (Resolution r : resolutions) {
            resolutionRows.add(new Object[]{r.getAppealId(), nz(r.getResultando()), nz(r.getConsiderando()), nz(r.getResuelve()),
                r.isFinalized() ? "FINALIZADA" : "BORRADOR",
                r.getLastModified() != null ? r.getLastModified() : LocalDateTime.now().withNano(0),
                r.getVersion(), r.getStartedDate(), r.getFinalizedAt(), r.getPages(), r.getSignedFileName(), r.getSignedPages(),
                r.getSignedSize(), r.getSignedUploadedAt(), r.getSignedPath()});
        }

        List<Object[]> hearingRows = new ArrayList<>();
        List<Object[]> entryRows = new ArrayList<>();
        for (Hearing h : hearings) {
            hearingRows.add(new Object[]{h.getId(), h.getAppealId(), h.getJudgeId(), h.getDate(), h.getTime(), h.getType(), h.getStatus(),
                h.getJudgeName(), h.getRoomName(), h.isAutoAssigned(), h.getStartedAt(), h.getFinishedAt()});
            for (HearingEntry e : h.getEntries()) {
                entryRows.add(new Object[]{e.getId(), h.getId(), e.getTimestamp(), e.getType(), e.getText(), e.isEdited()});
            }
        }

        List<Object[]> auditRows = new ArrayList<>();
        for (AuditEntry e : audit) {
            auditRows.add(new Object[]{e.getId(), e.getAppealId(), e.getTimestamp(), e.getUsername(), e.getAction(), e.getDetail()});
        }

        List<Object[]> notificationRows = new ArrayList<>();
        for (Notification n : notifications) {
            notificationRows.add(new Object[]{n.getId(), n.getUserId(), n.getAppealId() > 0 ? Integer.valueOf(n.getAppealId()) : null,
                n.getType(), n.getTitle(), n.getMessage(), n.getCreatedAt(), n.isRead()});
        }

        Tx.write(db, c -> {
            if (overwrite) clearLegacy(c, userRows, salaRows, tocaKeys);
            upsert(c, "INSERT INTO users (id, email, full_name, role, password_hash, salt, active, username, role_title) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                "email = VALUES(email), full_name = VALUES(full_name), role = VALUES(role), password_hash = VALUES(password_hash), "
                + "salt = VALUES(salt), active = VALUES(active), username = VALUES(username), role_title = VALUES(role_title)",
                overwrite, userRows);
            upsert(c, "INSERT INTO salas (id, nombre, ubicacion, materia, magistrado_titular_id, estado, fecha_libre, distrito) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                "nombre = VALUES(nombre), ubicacion = VALUES(ubicacion), materia = VALUES(materia), "
                + "magistrado_titular_id = VALUES(magistrado_titular_id), estado = VALUES(estado), fecha_libre = VALUES(fecha_libre), "
                + "distrito = VALUES(distrito)",
                overwrite, salaRows);
            upsert(c, "INSERT INTO tocas (id, folio, folio_num, folio_anio, expediente_origen, materia, juzgado_origen, actor, demandado, "
                + "sala_id, magistrado_id, estado, fecha_recepcion, fecha_conclusion) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                "folio = VALUES(folio), folio_num = VALUES(folio_num), folio_anio = VALUES(folio_anio), "
                + "expediente_origen = VALUES(expediente_origen), materia = VALUES(materia), juzgado_origen = VALUES(juzgado_origen), "
                + "actor = VALUES(actor), demandado = VALUES(demandado), sala_id = VALUES(sala_id), magistrado_id = VALUES(magistrado_id), "
                + "estado = VALUES(estado), fecha_recepcion = VALUES(fecha_recepcion), fecha_conclusion = VALUES(fecha_conclusion)",
                overwrite, tocaRows);
            upsert(c, "INSERT INTO toca_documents (id, toca_id, instancia, titulo, paginas, url_pdf, fecha) VALUES (?, ?, ?, ?, ?, ?, ?)",
                "toca_id = VALUES(toca_id), instancia = VALUES(instancia), titulo = VALUES(titulo), paginas = VALUES(paginas), "
                + "url_pdf = VALUES(url_pdf), fecha = VALUES(fecha)",
                overwrite, docRows);
            upsert(c, "INSERT INTO resolutions (toca_id, resultando, considerando, puntos_resolutivos, estado, fecha_guardado, res_version, "
                + "started_date, finalized_at, pages, signed_file_name, signed_pages, signed_size, signed_uploaded_at, signed_path) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                "resultando = VALUES(resultando), considerando = VALUES(considerando), puntos_resolutivos = VALUES(puntos_resolutivos), "
                + "estado = VALUES(estado), fecha_guardado = VALUES(fecha_guardado), res_version = VALUES(res_version), "
                + "started_date = VALUES(started_date), finalized_at = VALUES(finalized_at), pages = VALUES(pages), "
                + "signed_file_name = VALUES(signed_file_name), signed_pages = VALUES(signed_pages), signed_size = VALUES(signed_size), "
                + "signed_uploaded_at = VALUES(signed_uploaded_at), signed_path = VALUES(signed_path)",
                overwrite, resolutionRows);
            upsert(c, "INSERT INTO hearings (id, toca_id, judge_id, hearing_date, hearing_time, hearing_type, hearing_status, judge_name, "
                + "room_name, auto_assigned, started_at, finished_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                "toca_id = VALUES(toca_id), judge_id = VALUES(judge_id), hearing_date = VALUES(hearing_date), hearing_time = VALUES(hearing_time), "
                + "hearing_type = VALUES(hearing_type), hearing_status = VALUES(hearing_status), judge_name = VALUES(judge_name), "
                + "room_name = VALUES(room_name), auto_assigned = VALUES(auto_assigned), started_at = VALUES(started_at), "
                + "finished_at = VALUES(finished_at)",
                overwrite, hearingRows);
            upsert(c, "INSERT INTO hearing_entries (id, hearing_id, entry_ts, entry_type, entry_text, edited) VALUES (?, ?, ?, ?, ?, ?)",
                "hearing_id = VALUES(hearing_id), entry_ts = VALUES(entry_ts), entry_type = VALUES(entry_type), "
                + "entry_text = VALUES(entry_text), edited = VALUES(edited)",
                overwrite, entryRows);
            upsert(c, "INSERT INTO appeal_audit (id, toca_id, occurred_at, username, accion, detalle) VALUES (?, ?, ?, ?, ?, ?)",
                "toca_id = VALUES(toca_id), occurred_at = VALUES(occurred_at), username = VALUES(username), "
                + "accion = VALUES(accion), detalle = VALUES(detalle)",
                overwrite, auditRows);
            upsert(c, "INSERT INTO notifications (id, user_id, toca_id, notif_type, title, message, created_at, is_read) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                "user_id = VALUES(user_id), toca_id = VALUES(toca_id), notif_type = VALUES(notif_type), title = VALUES(title), "
                + "message = VALUES(message), created_at = VALUES(created_at), is_read = VALUES(is_read)",
                overwrite, notificationRows);
            Tx.exec(c, "INSERT INTO tocas_seed_state (id, seed_version, applied_at) VALUES (1, ?, NOW()) "
                + "ON DUPLICATE KEY UPDATE seed_version = VALUES(seed_version), applied_at = NOW()", ps -> ps.setString(1, SEED_VERSION));
            return null;
        });
        LOG.info("Datos semilla de MemoryStore sincronizados en MySQL (" + (overwrite ? "reemplazo completo" : "solo registros faltantes") + ").");
    }

    private static boolean needsOverwrite(Database db) {
        if ("true".equalsIgnoreCase(System.getenv("TOCAS_SEED_RESET"))) return true;
        Optional<String> version = Tx.one(db, "SELECT seed_version FROM tocas_seed_state WHERE id = 1", Tx.NONE, rs -> rs.getString("seed_version"));
        return version.isEmpty() || !SEED_VERSION.equals(version.get());
    }

    /** Test rows from the previous seed that would collide with the new ones (unique email, sala name, folio, expediente). */
    private static void clearLegacy(Connection c, List<Object[]> userRows, List<Object[]> salaRows, List<Object[]> tocaKeys) throws SQLException {
        List<Object[]> users = new ArrayList<>();
        for (Object[] r : userRows) users.add(new Object[]{r[1], r[0]});
        List<Object[]> salas = new ArrayList<>();
        for (Object[] r : salaRows) salas.add(new Object[]{r[1], r[0]});
        List<Object[]> tocas = new ArrayList<>();
        for (Object[] k : tocaKeys) tocas.add(new Object[]{k[0], k[1], k[2]});
        batch(c, "UPDATE users SET email = CONCAT('legacy-', id, '@tocas.invalid') WHERE email = ? AND id <> ?", users);
        batch(c, "UPDATE salas SET nombre = CONCAT('legacy-', id, '-', nombre) WHERE nombre = ? AND id <> ?", salas);
        batch(c, "DELETE FROM tocas WHERE id <> ? AND (folio = ? OR expediente_origen = ?)", tocas);
    }

    private static void upsert(Connection c, String insert, String update, boolean overwrite, List<Object[]> rows) throws SQLException {
        batch(c, insert + " ON DUPLICATE KEY UPDATE " + (overwrite ? update : "id = id"), rows);
    }

    private static void batch(Connection c, String sql, List<Object[]> rows) throws SQLException {
        if (rows.isEmpty()) return;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] row : rows) {
                for (int i = 0; i < row.length; i++) ps.setObject(i + 1, row[i]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static Object[] adminRow(int id, String email, String name, String role, String password, String username) {
        String salt = PasswordHasher.newSalt();
        return new Object[]{id, email, name, role, PasswordHasher.hash(password, salt), salt, true, username, name};
    }

    private static int folioYear(Appeal a) {
        String number = a.getNumber();
        int slash = number == null ? -1 : number.lastIndexOf('/');
        if (slash >= 0) {
            try {
                return Integer.parseInt(number.substring(slash + 1));
            } catch (NumberFormatException ignored) {
                // falls back to the reception year
            }
        }
        return a.getReceivedDate().getYear();
    }

    private static String nz(String s) { return s == null ? "" : s; }
}
