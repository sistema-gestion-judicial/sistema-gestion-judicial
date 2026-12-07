package mx.edu.utez.judicial.audiencias.dao.board;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import mx.edu.utez.judicial.common.db.Database;

/**
 * What the screens of the lawyers and the administrator read and change: the case files imported from Oficialía
 * with their next hearing, the lawyers of a court, and the hearing a lawyer schedules.
 */
public class CaseBoardDao {

    /** A case file with its latest hearing (all hearing fields null when none was scheduled). */
    public record CaseRow(int caseId, String caseNumber, String courtCode, String matter, String deskName,
                          LocalDate receivedDate, boolean open, Integer hearingId, LocalDateTime hearingAt,
                          String hearingStatus, String courtroom, boolean reschedulePending) {
    }

    /** A lawyer of the court, as the administrator sees it. */
    public record LawyerRow(int id, String fullName, String email, String professionalLicense, String matter,
                            boolean active, Integer deskId, String deskName, boolean mustChangePassword) {
    }

    /** The user's court and matter, and the desk they attend; any of them may be null. */
    public record Scope(String courtCode, String matter, String deskName) {
    }

    private final Database database;

    public CaseBoardDao(Database database) {
        this.database = database;
    }

    public Scope scopeOf(int userId) {
        String sql = "SELECT u.court_code, u.matter, d.desk_name FROM users u "
            + "LEFT JOIN desks d ON d.user_id = u.id AND d.active = 1 WHERE u.id = ? LIMIT 1";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Scope(rs.getString(1), rs.getString(2), rs.getString(3)) : new Scope(null, null, null);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the court of user " + userId, e);
        }
    }

    /**
     * The case files a user works with: the ones of their desk when they attend one; otherwise the ones of their
     * court (and of their matter, for a lawyer). A user without a court sees every case file.
     */
    public List<CaseRow> casesFor(Scope scope, boolean admin) {
        StringBuilder sql = new StringBuilder("SELECT c.id, c.case_number, c.court_id, c.matter, c.desk_name, "
            + "c.received_date, c.status, h.id AS hearing_id, h.hearing_date, h.status AS hearing_status, h.courtroom, "
            + "EXISTS (SELECT 1 FROM reschedule_requests rr WHERE rr.case_id = c.id AND rr.status = 'PENDING') "
            + "AS reschedule_pending "
            + "FROM cases c LEFT JOIN hearings h ON h.id = (SELECT h2.id FROM hearings h2 WHERE h2.case_id = c.id "
            + "ORDER BY (h2.status = 'COMPLETED'), h2.hearing_date IS NULL, h2.hearing_date DESC, h2.id DESC LIMIT 1) WHERE 1 = 1");
        List<String> params = appendScopeFilter(sql, scope, admin);
        sql.append(" ORDER BY c.status DESC, c.received_date DESC, c.case_number DESC");
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            List<CaseRow> rows = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp at = rs.getTimestamp("hearing_date");
                    java.sql.Date received = rs.getDate("received_date");
                    int hearingId = rs.getInt("hearing_id");
                    Integer resolvedHearingId = rs.wasNull() || hearingId == 0 ? null : hearingId;
                    rows.add(new CaseRow(rs.getInt("id"), rs.getString("case_number"), rs.getString("court_id"),
                        rs.getString("matter"), rs.getString("desk_name"), received == null ? null : received.toLocalDate(),
                        rs.getBoolean("status"), resolvedHearingId,
                        at == null ? null : at.toLocalDateTime(), rs.getString("hearing_status"),
                        rs.getString("courtroom"), rs.getBoolean("reschedule_pending")));
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the case files", e);
        }
    }

    /** Open expert requests (report not yet issued) visible within the user's scope. */
    public int countOpenExpertRequests(Scope scope, boolean admin) {
        StringBuilder sql = new StringBuilder(
            "SELECT COUNT(*) FROM expert_requests er JOIN cases c ON c.id = er.case_id WHERE er.report_issued_at IS NULL");
        List<String> params = appendScopeFilter(sql, scope, admin);
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not count open expert requests", e);
        }
    }

    private static List<String> appendScopeFilter(StringBuilder sql, Scope scope, boolean admin) {
        List<String> params = new ArrayList<>();
        if (scope.courtCode() != null) {
            sql.append(" AND c.court_id = ?");
            params.add(scope.courtCode());
        }
        if (!admin && scope.deskName() != null) {
            sql.append(" AND c.desk_name = ?");
            params.add(scope.deskName());
        } else if (!admin && scope.matter() != null) {
            sql.append(" AND c.matter = ?");
            params.add(scope.matter());
        }
        return params;
    }

    public Optional<CaseRow> findCase(String caseNumber) {
        return casesFor(new Scope(null, null, null), true).stream()
            .filter(row -> row.caseNumber().equals(caseNumber)).findFirst();
    }

    /**
     * Schedules the hearing of a case file, or moves the one that is still pending. The desk is the one Oficialía
     * assigned to the case file (by name, in the same court).
     */
    public void schedule(CaseRow found, LocalDateTime at, String courtroom, int lawyerId) {
        try (Connection con = database.getConnection()) {
            if (found.hearingId() != null && !"COMPLETED".equals(found.hearingStatus())) {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE hearings SET hearing_date = ?, courtroom = COALESCE(?, courtroom), lawyer_id = ? WHERE id = ?")) {
                    ps.setTimestamp(1, Timestamp.valueOf(at));
                    ps.setString(2, courtroom);
                    ps.setInt(3, lawyerId);
                    ps.setInt(4, found.hearingId());
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = con.prepareStatement("INSERT INTO hearings (hearing_date, status, desk_id, case_id, "
                        + "lawyer_id, courtroom) VALUES (?, 'PENDING', (SELECT d.id FROM desks d WHERE d.desk_name = ? "
                        + "AND (d.court_id = ? OR d.court_id IS NULL) ORDER BY d.court_id IS NULL LIMIT 1), ?, ?, ?)")) {
                    ps.setTimestamp(1, Timestamp.valueOf(at));
                    ps.setString(2, found.deskName());
                    ps.setString(3, found.courtCode());
                    ps.setInt(4, found.caseId());
                    ps.setInt(5, lawyerId);
                    ps.setString(6, courtroom);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement fulfill = con.prepareStatement(
                    "UPDATE reschedule_requests SET status = 'FULFILLED', resolved_at = NOW() "
                    + "WHERE case_id = ? AND status = 'PENDING'")) {
                fulfill.setInt(1, found.caseId());
                fulfill.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not schedule the hearing of " + found.caseNumber(), e);
        }
    }

    /** The next pending hearing of a case file, if one is scheduled from now on. */
    public Optional<LocalDateTime> nextHearing(String caseNumber) {
        String sql = "SELECT MIN(h.hearing_date) FROM hearings h JOIN cases c ON c.id = h.case_id "
            + "WHERE c.case_number = ? AND h.status = 'PENDING' AND h.hearing_date >= ?";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, caseNumber);
            ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
            try (ResultSet rs = ps.executeQuery()) {
                Timestamp at = rs.next() ? rs.getTimestamp(1) : null;
                return Optional.ofNullable(at).map(Timestamp::toLocalDateTime);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the next hearing of " + caseNumber, e);
        }
    }

    /** The lawyers of a court (every lawyer when the administrator has no court). */
    public List<LawyerRow> lawyersOf(String courtCode) {
        String sql = "SELECT u.id, u.full_name, u.email, u.professional_license, u.matter, u.status, "
            + "u.must_change_password, d.id AS desk_id, d.desk_name FROM users u LEFT JOIN desks d ON d.user_id = u.id "
            + "WHERE u.role = 'LAWYER'" + (courtCode == null ? "" : " AND u.court_code = ?") + " ORDER BY u.full_name";
        try (Connection con = database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (courtCode != null) {
                ps.setString(1, courtCode);
            }
            List<LawyerRow> rows = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int rawDeskId = rs.getInt("desk_id");
                    Integer deskId = rs.wasNull() || rawDeskId == 0 ? null : rawDeskId;
                    rows.add(new LawyerRow(rs.getInt("id"), rs.getString("full_name"), rs.getString("email"),
                        rs.getString("professional_license"), rs.getString("matter"), rs.getBoolean("status"),
                        deskId, rs.getString("desk_name"), rs.getBoolean("must_change_password")));
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the lawyers", e);
        }
    }

    /** Whether the lawyer belongs to the court (any lawyer when courtCode is null). */
    public boolean isLawyerOf(int lawyerId, String courtCode) {
        return lawyersOf(courtCode).stream().anyMatch(row -> row.id() == lawyerId);
    }
}
