package mx.edu.utez.judicial.tocas.dao.jdbc;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.tocas.db.Rs;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.db.Tx;
import mx.edu.utez.judicial.tocas.model.Appeal;
import mx.edu.utez.judicial.tocas.model.AuditEntry;
import mx.edu.utez.judicial.tocas.model.CaseDocument;
import mx.edu.utez.judicial.tocas.model.Hearing;
import mx.edu.utez.judicial.tocas.model.HearingEntry;
import mx.edu.utez.judicial.tocas.model.Notification;
import mx.edu.utez.judicial.tocas.model.Resolution;
import mx.edu.utez.judicial.tocas.model.User;

/**
 * MySQL implementation of what the existing screens need, expressed with the existing model classes
 * (User, Appeal, Hearing, ...). Same tables as the /api/v1 servlets: toca = Appeal, sala = room.
 * Only the hybrid DAOs in the dao package call this class.
 */
public final class JdbcLegacyStore {
    private JdbcLegacyStore() {}

    private static Database db() {
        return TocasDaos.configured().orElseThrow(() -> new IllegalStateException("La base de datos de Tocas no está configurada."));
    }

    private static String marks(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append(',');
            sb.append('?');
        }
        return sb.toString();
    }

    private static Tx.Binder ints(List<Integer> ids) {
        return ps -> {
            for (int i = 0; i < ids.size(); i++) ps.setInt(i + 1, ids.get(i));
        };
    }

    private static String nz(String s) { return s == null ? "" : s; }

    // ---------------------------------------------------------------- users

    private static final String USER_SEL = "SELECT u.id, u.email, u.full_name, u.username, u.role_title, u.password_hash, u.salt, "
        + "(SELECT s.nombre FROM salas s WHERE s.magistrado_titular_id = u.id ORDER BY s.id LIMIT 1) AS sala_nombre FROM users u";

    private static User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        String email = rs.getString("email");
        u.setEmail(email);
        u.setFullName(rs.getString("full_name"));
        String username = rs.getString("username");
        int at = email.indexOf('@');
        u.setUsername(username != null ? username : email.substring(0, at > 0 ? at : email.length()));
        String title = rs.getString("role_title");
        u.setRoleTitle(title != null ? title : "Magistrado");
        u.setRoomName(rs.getString("sala_nombre"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setSalt(rs.getString("salt"));
        return u;
    }

    /** The screens are the magistrate flow: only active MAGISTRADO accounts sign in there. */
    public static Optional<User> userByEmail(String email) {
        return Tx.one(db(), USER_SEL + " WHERE LOWER(u.email) = LOWER(?) AND u.active = TRUE AND u.role = 'MAGISTRADO' LIMIT 1",
            ps -> ps.setString(1, email), JdbcLegacyStore::mapUser);
    }

    public static Optional<User> userById(int id) {
        return Tx.one(db(), USER_SEL + " WHERE u.id = ?", ps -> ps.setInt(1, id), JdbcLegacyStore::mapUser);
    }

    // ---------------------------------------------------------------- appeals (tocas)

    private static final String APPEAL_SEL = "SELECT t.id, t.folio, t.actor, t.demandado, t.juzgado_origen, t.fecha_recepcion, "
        + "t.expediente_origen, s.nombre AS sala_nombre, t.estado, t.magistrado_id, t.fecha_conclusion "
        + "FROM tocas t JOIN salas s ON s.id = t.sala_id";

    private static Appeal mapAppeal(ResultSet rs) throws SQLException {
        Appeal a = new Appeal();
        a.setId(rs.getInt("id"));
        a.setNumber(rs.getString("folio"));
        a.setPlaintiff(rs.getString("actor"));
        a.setDefendant(rs.getString("demandado"));
        a.setOriginCourt(rs.getString("juzgado_origen"));
        a.setReceivedDate(Rs.date(rs, "fecha_recepcion"));
        a.setAppealType("Apelación");
        a.setOriginFile(rs.getString("expediente_origen"));
        a.setRoomName(rs.getString("sala_nombre"));
        a.setStatus("CONCLUIDA".equals(rs.getString("estado")) ? "CONCLUDED" : "NEW");
        Integer owner = Rs.intOrNull(rs, "magistrado_id");
        a.setOwnerId(owner == null ? 0 : owner);
        a.setConcludedDate(Rs.date(rs, "fecha_conclusion"));
        return a;
    }

    public static List<Appeal> appealsByOwner(int ownerId) {
        return Tx.list(db(), APPEAL_SEL + " WHERE t.magistrado_id = ? ORDER BY t.fecha_recepcion DESC, t.id DESC",
            ps -> ps.setInt(1, ownerId), JdbcLegacyStore::mapAppeal);
    }

    public static Optional<Appeal> appealById(int id) {
        return Tx.one(db(), APPEAL_SEL + " WHERE t.id = ?", ps -> ps.setInt(1, id), JdbcLegacyStore::mapAppeal);
    }

    public static List<String> concludedOriginFiles() {
        return Tx.list(db(), "SELECT DISTINCT expediente_origen FROM tocas WHERE estado = 'CONCLUIDA'", Tx.NONE,
            rs -> rs.getString(1));
    }

    /** The only change the screens make to a toca is concluding it. */
    public static void concludeAppeal(Appeal a) {
        if (!a.isConcluded()) return;
        Tx.update(db(), "UPDATE tocas SET estado = 'CONCLUIDA', fecha_conclusion = ? WHERE id = ?", ps -> {
            ps.setObject(1, a.getConcludedDate());
            ps.setInt(2, a.getId());
        });
    }

    // ---------------------------------------------------------------- documents

    public static List<CaseDocument> documents(int tocaId) {
        return Tx.list(db(), "SELECT d.id, d.instancia, d.titulo, d.paginas, d.url_pdf, COALESCE(d.fecha, t.fecha_recepcion) AS doc_fecha, "
            + "t.juzgado_origen, s.nombre AS sala_nombre FROM toca_documents d JOIN tocas t ON t.id = d.toca_id "
            + "JOIN salas s ON s.id = t.sala_id WHERE d.toca_id = ? ORDER BY doc_fecha, d.id",
            ps -> ps.setInt(1, tocaId), rs -> {
                CaseDocument d = new CaseDocument();
                d.setId(rs.getInt("id"));
                d.setAppealId(tocaId);
                d.setName(rs.getString("titulo"));
                d.setPages(rs.getInt("paginas"));
                d.setDate(Rs.date(rs, "doc_fecha"));
                boolean first = "PRIMERA_INSTANCIA".equals(rs.getString("instancia"));
                d.setInstance(first ? "FIRST" : "APPEAL");
                d.setCourt(first ? rs.getString("juzgado_origen") : rs.getString("sala_nombre"));
                String url = rs.getString("url_pdf");
                // only web links: never javascript:, data: or file paths coming from another system
                if (url != null && url.trim().matches("(?i)https?://[^\\s]+")) d.setUrl(url.trim());
                java.util.regex.Matcher act = url == null ? null : SIGNED_ACT.matcher(url.trim());
                if (act != null && act.matches()) {
                    d.setHearingId(Integer.parseInt(act.group(1)));
                    d.setLocalFile("hearing/" + act.group(1) + "/" + act.group(2));
                }
                return d;
            });
    }

    /** url_pdf of a signed hearing record uploaded in Tocas: local:hearing/{hearingId}/{uuid}.pdf */
    private static final java.util.regex.Pattern SIGNED_ACT =
        java.util.regex.Pattern.compile("local:hearing/(\\d+)/([0-9a-f-]{36}\\.pdf)");

    /** Adds a second instance document to the toca (the signed hearing record). */
    public static void addDocument(int tocaId, String title, int pages, String url, java.time.LocalDate date) {
        Tx.read(db(), c -> Tx.insert(c, "INSERT INTO toca_documents (toca_id, instancia, titulo, paginas, url_pdf, fecha) "
            + "VALUES (?, 'SEGUNDA_INSTANCIA', ?, ?, ?, ?)", ps -> {
                ps.setInt(1, tocaId);
                ps.setString(2, title);
                ps.setInt(3, pages);
                ps.setString(4, url);
                ps.setObject(5, date);
            }));
    }

    // ---------------------------------------------------------------- hearings

    private static final String HEARING_SEL = "SELECT h.id, h.toca_id, h.judge_id, h.hearing_date, h.hearing_time, h.hearing_type, "
        + "h.hearing_status, h.judge_name, h.room_name, h.auto_assigned, h.started_at, h.finished_at FROM hearings h";

    private static Hearing mapHearing(ResultSet rs) throws SQLException {
        Hearing h = new Hearing();
        h.setId(rs.getInt("id"));
        h.setAppealId(rs.getInt("toca_id"));
        h.setJudgeId(rs.getInt("judge_id"));
        h.setDate(Rs.date(rs, "hearing_date"));
        h.setTime(rs.getObject("hearing_time", LocalTime.class));
        h.setType(rs.getString("hearing_type"));
        h.setStatus(rs.getString("hearing_status"));
        h.setJudgeName(rs.getString("judge_name"));
        h.setRoomName(rs.getString("room_name"));
        h.setAutoAssigned(rs.getBoolean("auto_assigned"));
        h.setStartedAt(Rs.dateTime(rs, "started_at"));
        h.setFinishedAt(Rs.dateTime(rs, "finished_at"));
        return h;
    }

    private static HearingEntry mapEntry(ResultSet rs) throws SQLException {
        HearingEntry e = new HearingEntry();
        e.setId(rs.getInt("id"));
        e.setHearingId(rs.getInt("hearing_id"));
        e.setTimestamp(Rs.dateTime(rs, "entry_ts"));
        e.setType(rs.getString("entry_type"));
        e.setText(rs.getString("entry_text"));
        e.setEdited(rs.getBoolean("edited"));
        return e;
    }

    /** Loads the annotations and the toca (Hearing.getAppeal) of each hearing, in two queries. */
    private static void hydrate(Connection c, List<Hearing> list) throws SQLException {
        if (list.isEmpty()) return;
        Map<Integer, Hearing> byId = new LinkedHashMap<>();
        Set<Integer> appealIds = new LinkedHashSet<>();
        for (Hearing h : list) {
            byId.put(h.getId(), h);
            appealIds.add(h.getAppealId());
        }
        List<Integer> hearingIds = new ArrayList<>(byId.keySet());
        for (HearingEntry e : Tx.list(c, "SELECT id, hearing_id, entry_ts, entry_type, entry_text, edited FROM hearing_entries "
            + "WHERE hearing_id IN (" + marks(hearingIds.size()) + ") ORDER BY entry_ts, id", ints(hearingIds), JdbcLegacyStore::mapEntry)) {
            Hearing owner = byId.get(e.getHearingId());
            if (owner != null) owner.getEntries().add(e);
        }
        List<Integer> ids = new ArrayList<>(appealIds);
        Map<Integer, Appeal> appeals = new HashMap<>();
        for (Appeal a : Tx.list(c, APPEAL_SEL + " WHERE t.id IN (" + marks(ids.size()) + ")", ints(ids), JdbcLegacyStore::mapAppeal)) {
            appeals.put(a.getId(), a);
        }
        for (Hearing h : list) h.setAppeal(appeals.get(h.getAppealId()));
    }

    public static List<Hearing> hearingsByAppeal(int appealId) {
        return Tx.read(db(), c -> {
            List<Hearing> list = Tx.list(c, HEARING_SEL + " WHERE h.toca_id = ? ORDER BY h.hearing_date, h.hearing_time, h.id",
                ps -> ps.setInt(1, appealId), JdbcLegacyStore::mapHearing);
            hydrate(c, list);
            return list;
        });
    }

    public static List<Hearing> hearingsByJudge(int judgeId) {
        return Tx.read(db(), c -> {
            List<Hearing> list = Tx.list(c, HEARING_SEL + " WHERE h.judge_id = ? ORDER BY h.hearing_date, h.hearing_time, h.id",
                ps -> ps.setInt(1, judgeId), JdbcLegacyStore::mapHearing);
            hydrate(c, list);
            return list;
        });
    }

    public static Optional<Hearing> hearingById(int id) {
        return Tx.read(db(), c -> {
            Optional<Hearing> found = Tx.one(c, HEARING_SEL + " WHERE h.id = ?", ps -> ps.setInt(1, id), JdbcLegacyStore::mapHearing);
            if (found.isPresent()) hydrate(c, List.of(found.get()));
            return found;
        });
    }

    /** Light bulk read for list pages (no annotations, no toca attached). */
    public static Map<Integer, List<Hearing>> hearingsByAppeals(List<Integer> ids) {
        Map<Integer, List<Hearing>> out = new HashMap<>();
        if (ids.isEmpty()) return out;
        for (Hearing h : Tx.list(db(), HEARING_SEL + " WHERE h.toca_id IN (" + marks(ids.size()) + ")", ints(ids), JdbcLegacyStore::mapHearing)) {
            out.computeIfAbsent(h.getAppealId(), k -> new ArrayList<>()).add(h);
        }
        return out;
    }

    public static void addHearing(Hearing h) {
        int id = Tx.write(db(), c -> {
            int hid = Tx.insert(c, "INSERT INTO hearings (toca_id, judge_id, hearing_date, hearing_time, hearing_type, hearing_status, "
                + "judge_name, room_name, auto_assigned, started_at, finished_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", ps -> {
                    ps.setInt(1, h.getAppealId());
                    ps.setInt(2, h.getJudgeId());
                    ps.setObject(3, h.getDate());
                    ps.setObject(4, h.getTime());
                    ps.setString(5, h.getType());
                    ps.setString(6, h.getStatus());
                    ps.setString(7, h.getJudgeName());
                    ps.setString(8, h.getRoomName());
                    ps.setBoolean(9, h.isAutoAssigned());
                    ps.setObject(10, h.getStartedAt());
                    ps.setObject(11, h.getFinishedAt());
                });
            Tx.exec(c, "UPDATE tocas SET estado = 'PROXIMA' WHERE id = ? AND estado = 'NUEVA'", ps -> ps.setInt(1, h.getAppealId()));
            return hid;
        });
        h.setId(id);
    }

    public static void saveHearing(Hearing h) {
        Tx.update(db(), "UPDATE hearings SET hearing_date = ?, hearing_time = ?, hearing_type = ?, hearing_status = ?, "
            + "started_at = ?, finished_at = ? WHERE id = ?", ps -> {
                ps.setObject(1, h.getDate());
                ps.setObject(2, h.getTime());
                ps.setString(3, h.getType());
                ps.setString(4, h.getStatus());
                ps.setObject(5, h.getStartedAt());
                ps.setObject(6, h.getFinishedAt());
                ps.setInt(7, h.getId());
            });
    }

    public static HearingEntry addEntry(Hearing h, HearingEntry e) {
        int id = Tx.read(db(), c -> Tx.insert(c, "INSERT INTO hearing_entries (hearing_id, entry_ts, entry_type, entry_text, edited) "
            + "VALUES (?, ?, ?, ?, ?)", ps -> {
                ps.setInt(1, h.getId());
                ps.setObject(2, e.getTimestamp());
                ps.setString(3, e.getType());
                ps.setString(4, e.getText());
                ps.setBoolean(5, e.isEdited());
            }));
        e.setId(id);
        e.setHearingId(h.getId());
        h.getEntries().add(e);
        return e;
    }

    // ---------------------------------------------------------------- audit trail of a toca (bitácora)

    public static List<AuditEntry> auditByAppeal(int appealId) {
        List<AuditEntry> list = new ArrayList<>(auditRows(appealId));
        boolean received = list.stream().anyMatch(e -> "Recibir toca".equals(e.getAction()));
        if (!received) {
            // A toca received through POST /api/v1/appeals is logged in the general audit_log (folio · expediente);
            // show that reception, with its real time, as the first entry of the toca's own trail
            Tx.list(db(), "SELECT a.id, a.fecha_hora, t.expediente_origen, s.nombre AS sala FROM audit_log a "
                + "JOIN tocas t ON t.id = ? JOIN salas s ON s.id = t.sala_id "
                + "WHERE a.accion = 'RECIBIR_TOCA' AND a.detalle LIKE CONCAT(t.folio, ' ·%') ORDER BY a.fecha_hora LIMIT 1",
                ps -> ps.setInt(1, appealId), rs -> {
                    AuditEntry e = new AuditEntry();
                    e.setId(-rs.getInt("id"));
                    e.setAppealId(appealId);
                    e.setTimestamp(Rs.dateTime(rs, "fecha_hora"));
                    e.setUsername("Oficialía de Partes");
                    e.setAction("Recibir toca");
                    e.setDetail("Recibida en " + rs.getString("sala") + " · expediente " + rs.getString("expediente_origen"));
                    return e;
                }).forEach(list::add);
        }
        return list;
    }

    /** The trail of every toca (what magistrates did), newest first, for the general audit log of the administrator. */
    public static List<java.util.Map<String, Object>> appealAuditAll(int limit) {
        return Tx.list(db(), "SELECT a.occurred_at, a.username, a.accion, a.detalle, t.folio FROM appeal_audit a "
            + "JOIN tocas t ON t.id = a.toca_id ORDER BY a.occurred_at DESC, a.id DESC LIMIT ?", ps -> ps.setInt(1, limit), rs -> {
                java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
                java.time.LocalDateTime at = Rs.dateTime(rs, "occurred_at");
                m.put("fechaHora", at == null ? null : at.toString());
                m.put("userEmail", rs.getString("username"));
                m.put("accion", rs.getString("accion"));
                m.put("entidad", "tocas");
                m.put("toca", rs.getString("folio"));
                m.put("detalle", rs.getString("detalle"));
                return m;
            });
    }

    private static List<AuditEntry> auditRows(int appealId) {
        return Tx.list(db(), "SELECT id, toca_id, occurred_at, username, accion, detalle FROM appeal_audit WHERE toca_id = ? "
            + "ORDER BY occurred_at DESC, id DESC", ps -> ps.setInt(1, appealId), rs -> {
                AuditEntry e = new AuditEntry();
                e.setId(rs.getInt("id"));
                e.setAppealId(rs.getInt("toca_id"));
                e.setTimestamp(Rs.dateTime(rs, "occurred_at"));
                e.setUsername(rs.getString("username"));
                e.setAction(rs.getString("accion"));
                e.setDetail(rs.getString("detalle"));
                return e;
            });
    }

    public static void addAudit(AuditEntry e) {
        int id = Tx.read(db(), c -> Tx.insert(c, "INSERT INTO appeal_audit (toca_id, occurred_at, username, accion, detalle) VALUES (?, ?, ?, ?, ?)", ps -> {
            ps.setInt(1, e.getAppealId());
            ps.setObject(2, e.getTimestamp());
            ps.setString(3, e.getUsername() == null ? "Sistema" : e.getUsername());
            ps.setString(4, e.getAction());
            ps.setString(5, e.getDetail());
        }));
        e.setId(id);
    }

    // ---------------------------------------------------------------- notifications

    private static final String NOTIF_SEL = "SELECT id, user_id, toca_id, notif_type, title, message, created_at, is_read FROM notifications";

    private static Notification mapNotification(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setId(rs.getInt("id"));
        n.setUserId(rs.getInt("user_id"));
        Integer toca = Rs.intOrNull(rs, "toca_id");
        n.setAppealId(toca == null ? 0 : toca);
        n.setType(rs.getString("notif_type"));
        n.setTitle(rs.getString("title"));
        n.setMessage(rs.getString("message"));
        n.setCreatedAt(Rs.dateTime(rs, "created_at"));
        n.setRead(rs.getBoolean("is_read"));
        return n;
    }

    public static List<Notification> notificationsByUser(int userId) {
        return Tx.list(db(), NOTIF_SEL + " WHERE user_id = ? ORDER BY created_at DESC, id DESC", ps -> ps.setInt(1, userId),
            JdbcLegacyStore::mapNotification);
    }

    public static Optional<Notification> notificationById(int id) {
        return Tx.one(db(), NOTIF_SEL + " WHERE id = ?", ps -> ps.setInt(1, id), JdbcLegacyStore::mapNotification);
    }

    public static void addNotification(Notification n) {
        int id = Tx.read(db(), c -> Tx.insert(c, "INSERT INTO notifications (user_id, toca_id, notif_type, title, message, created_at, is_read) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)", ps -> {
                ps.setInt(1, n.getUserId());
                ps.setObject(2, n.getAppealId() > 0 ? Integer.valueOf(n.getAppealId()) : null);
                ps.setString(3, n.getType());
                ps.setString(4, n.getTitle());
                ps.setString(5, n.getMessage());
                ps.setObject(6, n.getCreatedAt());
                ps.setBoolean(7, n.isRead());
            }));
        n.setId(id);
    }

    public static void markNotificationRead(int id) {
        Tx.update(db(), "UPDATE notifications SET is_read = TRUE WHERE id = ?", ps -> ps.setInt(1, id));
    }

    public static void markAllNotificationsRead(int userId) {
        Tx.update(db(), "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE", ps -> ps.setInt(1, userId));
    }

    // ---------------------------------------------------------------- resolutions

    private static final String RES_SEL = "SELECT toca_id, resultando, considerando, puntos_resolutivos, estado, fecha_guardado, res_version, "
        + "started_date, finalized_at, pages, signed_file_name, signed_pages, signed_size, signed_uploaded_at, signed_path FROM resolutions";

    private static Resolution mapResolution(ResultSet rs) throws SQLException {
        Resolution r = new Resolution();
        r.setAppealId(rs.getInt("toca_id"));
        boolean finalized = "FINALIZADA".equals(rs.getString("estado"));
        r.setStatus(finalized ? "FINALIZED" : "DRAFT");
        r.setVersion(rs.getInt("res_version"));
        r.setResultando(nz(rs.getString("resultando")));
        r.setConsiderando(nz(rs.getString("considerando")));
        r.setResuelve(nz(rs.getString("puntos_resolutivos")));
        LocalDateTime saved = Rs.dateTime(rs, "fecha_guardado");
        r.setLastModified(saved);
        LocalDate started = Rs.date(rs, "started_date");
        r.setStartedDate(started != null ? started : saved != null ? saved.toLocalDate() : LocalDate.now());
        LocalDateTime finalizedAt = Rs.dateTime(rs, "finalized_at");
        r.setFinalizedAt(finalized && finalizedAt == null ? saved : finalizedAt);
        r.setPages(Math.max(1, rs.getInt("pages")));
        r.setSignedFileName(rs.getString("signed_file_name"));
        r.setSignedPages(rs.getInt("signed_pages"));
        r.setSignedSize(rs.getLong("signed_size"));
        r.setSignedUploadedAt(Rs.dateTime(rs, "signed_uploaded_at"));
        r.setSignedPath(rs.getString("signed_path"));
        return r;
    }

    public static Optional<Resolution> resolutionByAppeal(int appealId) {
        return Tx.one(db(), RES_SEL + " WHERE toca_id = ?", ps -> ps.setInt(1, appealId), JdbcLegacyStore::mapResolution);
    }

    public static Map<Integer, Resolution> resolutionsByAppeals(List<Integer> ids) {
        Map<Integer, Resolution> out = new HashMap<>();
        if (ids.isEmpty()) return out;
        for (Resolution r : Tx.list(db(), RES_SEL + " WHERE toca_id IN (" + marks(ids.size()) + ")", ints(ids), JdbcLegacyStore::mapResolution)) {
            out.put(r.getAppealId(), r);
        }
        return out;
    }

    public static void saveResolution(Resolution r) {
        LocalDateTime saved = r.getLastModified() != null ? r.getLastModified() : LocalDateTime.now().withNano(0);
        Tx.update(db(), "INSERT INTO resolutions (toca_id, resultando, considerando, puntos_resolutivos, estado, fecha_guardado, res_version, "
            + "started_date, finalized_at, pages, signed_file_name, signed_pages, signed_size, signed_uploaded_at, signed_path) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE resultando = VALUES(resultando), "
            + "considerando = VALUES(considerando), puntos_resolutivos = VALUES(puntos_resolutivos), estado = VALUES(estado), "
            + "fecha_guardado = VALUES(fecha_guardado), res_version = VALUES(res_version), started_date = VALUES(started_date), "
            + "finalized_at = VALUES(finalized_at), pages = VALUES(pages), signed_file_name = VALUES(signed_file_name), "
            + "signed_pages = VALUES(signed_pages), signed_size = VALUES(signed_size), "
            + "signed_uploaded_at = VALUES(signed_uploaded_at), signed_path = VALUES(signed_path)", ps -> {
                ps.setInt(1, r.getAppealId());
                ps.setString(2, nz(r.getResultando()));
                ps.setString(3, nz(r.getConsiderando()));
                ps.setString(4, nz(r.getResuelve()));
                ps.setString(5, r.isFinalized() ? "FINALIZADA" : "BORRADOR");
                ps.setObject(6, saved);
                ps.setInt(7, r.getVersion());
                ps.setObject(8, r.getStartedDate());
                ps.setObject(9, r.getFinalizedAt());
                ps.setInt(10, r.getPages());
                ps.setString(11, r.getSignedFileName());
                ps.setInt(12, r.getSignedPages());
                ps.setLong(13, r.getSignedSize());
                ps.setObject(14, r.getSignedUploadedAt());
                ps.setString(15, r.getSignedPath());
            });
    }
}
