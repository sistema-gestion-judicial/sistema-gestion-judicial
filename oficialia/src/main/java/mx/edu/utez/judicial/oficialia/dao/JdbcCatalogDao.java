package mx.edu.utez.judicial.oficialia.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.oficialia.model.Court;
import mx.edu.utez.judicial.oficialia.model.CourtAddress;
import mx.edu.utez.judicial.oficialia.model.JudicialDistrict;
import mx.edu.utez.judicial.oficialia.model.NewUserAccount;
import mx.edu.utez.judicial.oficialia.model.SubjectMatter;
import mx.edu.utez.judicial.oficialia.util.EmailValidator;

/**
 * Reads the catalogs from the sgj_oficialia database.
 */
public class JdbcCatalogDao implements CatalogDao {

    /** ER_DUP_ENTRY: a UNIQUE key already has the value. */
    private static final int MYSQL_DUPLICATE_ENTRY = 1062;

    private static final String SELECT_DISTRICTS = "SELECT code, name, seat_municipality, active FROM judicial_districts";

    private static final String SELECT_COURTS = "SELECT c.code, c.number, c.name, c.active, c.street, "
        + "c.neighborhood, c.postal_code, c.municipality, c.phone, d.code AS district_code, "
        + "d.name AS district_name FROM courts c JOIN judicial_districts d ON d.code = c.district_code";

    private static final String SELECT_MATTERS = "SELECT id, code, name, description, active FROM subject_matters";

    private final Database database;

    public JdbcCatalogDao(Database database) {
        this.database = database;
    }

    @Override
    public List<JudicialDistrict> findJudicialDistricts() {
        return queryDistricts(SELECT_DISTRICTS + " ORDER BY name", null);
    }

    @Override
    public Optional<JudicialDistrict> findJudicialDistrict(String code) {
        return queryDistricts(SELECT_DISTRICTS + " WHERE code = ?", code).stream().findFirst();
    }

    /** The primary key is the code and the other UNIQUE key the name, so the message tells which one clashed. */
    @Override
    public void insertJudicialDistrict(JudicialDistrict district) {
        String sql = "INSERT INTO judicial_districts (code, name, seat_municipality, active) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, district.getCode());
            statement.setString(2, district.getName());
            statement.setString(3, district.getSeatMunicipality());
            statement.setBoolean(4, district.isActive());
            statement.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
                boolean codeClashed = e.getMessage() != null && e.getMessage().contains("PRIMARY");
                throw codeClashed ? new DuplicateCodeException(district.getCode(), e)
                    : new DuplicateNameException(district.getName(), e);
            }
            throw new DataAccessException("Could not save the judicial district " + district.getCode(), e);
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the judicial district " + district.getCode(), e);
        }
    }

    /**
     * Courts keep a text copy of the district name (courts.judicial_district, from V001), so it is renamed in
     * the same transaction and no court is left with the old name.
     */
    @Override
    public void updateJudicialDistrict(String code, String name, String seatMunicipality) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(
                         "UPDATE judicial_districts SET name = ?, seat_municipality = ? WHERE code = ?")) {
                    statement.setString(1, name);
                    statement.setString(2, seatMunicipality);
                    statement.setString(3, code);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                         "UPDATE courts SET judicial_district = ? WHERE district_code = ?")) {
                    statement.setString(1, name);
                    statement.setString(2, code);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
                throw new DuplicateNameException(name, e);
            }
            throw new DataAccessException("Could not update the judicial district " + code, e);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the judicial district " + code, e);
        }
    }

    @Override
    public void updateJudicialDistrictStatus(String code, boolean active) {
        updateStatus("UPDATE judicial_districts SET active = ? WHERE code = ?", code, active, "judicial district");
    }

    @Override
    public void updateCourtStatus(String code, boolean active) {
        updateStatus("UPDATE courts SET active = ? WHERE code = ?", code, active, "court");
    }

    private void updateStatus(String sql, String code, boolean active, String what) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, active);
            statement.setString(2, code);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not change the status of the " + what + " " + code, e);
        }
    }

    @Override
    public List<Court> findCourts() {
        return queryCourts(SELECT_COURTS + " ORDER BY c.name", null);
    }

    @Override
    public Optional<Court> findCourt(String code) {
        return queryCourts(SELECT_COURTS + " WHERE c.code = ?", code).stream().findFirst();
    }

    /**
     * The court, its subject matters and its administrator are written in one transaction: a failure on any
     * of them, such as an e-mail that is already registered, leaves no court behind.
     */
    @Override
    public void insertCourt(Court court, NewUserAccount administrator) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                insertCourtRow(connection, court);
                insertCourtMatters(connection, court);
                insertAdministrator(connection, administrator);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
                throw duplicate(court, administrator, e);
            }
            throw new DataAccessException("Could not register the court " + court.getCode(), e);
        } catch (SQLException e) {
            throw new DataAccessException("Could not register the court " + court.getCode(), e);
        }
    }

    private static void insertCourtRow(Connection connection, Court court) throws SQLException {
        // judicial_district is the text copy of the district name that V001 left in the table
        String sql = "INSERT INTO courts (code, number, name, district_code, judicial_district, street, "
            + "neighborhood, postal_code, municipality, phone, active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        CourtAddress address = court.getAddress();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, court.getCode());
            statement.setInt(2, court.getNumber());
            statement.setString(3, court.getName());
            statement.setString(4, court.getDistrictCode());
            statement.setString(5, court.getJudicialDistrict());
            setNullable(statement, 6, address.street());
            setNullable(statement, 7, address.neighborhood());
            setNullable(statement, 8, address.postalCode());
            setNullable(statement, 9, address.municipality());
            setNullable(statement, 10, address.phone());
            statement.setBoolean(11, court.isActive());
            statement.executeUpdate();
        }
    }

    private static void insertCourtMatters(Connection connection, Court court) throws SQLException {
        String sql = "INSERT INTO court_subject_matters (court_code, matter_id) "
            + "SELECT ?, id FROM subject_matters WHERE code = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (String matterCode : court.getSubjectMatterCodes()) {
                statement.setString(1, court.getCode());
                statement.setString(2, matterCode);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Unknown subject matter " + matterCode);
                }
            }
        }
    }

    private static void insertAdministrator(Connection connection, NewUserAccount account) throws SQLException {
        String sql = "INSERT INTO users (first_name, last_name, email, phone, role, court_code, password_hash, "
            + "must_change_password, active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, account.firstName());
            statement.setString(2, account.lastName());
            statement.setString(3, EmailValidator.normalize(account.email()));
            setNullable(statement, 4, account.phone());
            statement.setString(5, account.role().name());
            statement.setString(6, account.courtCode());
            statement.setString(7, account.passwordHash());
            statement.setBoolean(8, account.mustChangePassword());
            statement.setBoolean(9, account.active());
            statement.executeUpdate();
        }
    }

    /** MySQL names the UNIQUE key that clashed: the primary key is the code, uq_courts_number the number. */
    private static DataAccessException duplicate(Court court, NewUserAccount administrator,
                                                 SQLIntegrityConstraintViolationException e) {
        String message = e.getMessage() == null ? "" : e.getMessage();
        if (message.contains("uq_courts_number")) {
            return new DuplicateNumberException(court.getNumber(), e);
        }
        if (message.contains("PRIMARY")) {
            return new DuplicateCodeException(court.getCode(), e);
        }
        if (message.contains("email")) {
            return new DuplicateEmailException(administrator.email(), e);
        }
        return new DuplicateNameException(court.getName(), e);
    }

    private static void setNullable(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    @Override
    public List<SubjectMatter> findSubjectMatters() {
        return querySubjectMatters(SELECT_MATTERS + " ORDER BY name", null);
    }

    @Override
    public Optional<SubjectMatter> findSubjectMatter(String code) {
        return querySubjectMatters(SELECT_MATTERS + " WHERE code = ?", code).stream().findFirst();
    }

    /** The code and the name are both UNIQUE keys, so the key in the message tells which one clashed. */
    @Override
    public void insertSubjectMatter(SubjectMatter matter) {
        String sql = "INSERT INTO subject_matters (code, name, description, active) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, matter.getCode());
            statement.setString(2, matter.getName());
            statement.setString(3, matter.getDescription());
            statement.setBoolean(4, matter.isActive());
            statement.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
                boolean codeClashed = e.getMessage() != null && e.getMessage().contains("uq_subject_matters_code");
                throw codeClashed ? new DuplicateCodeException(matter.getCode(), e)
                    : new DuplicateNameException(matter.getName(), e);
            }
            throw new DataAccessException("Could not save the subject matter " + matter.getCode(), e);
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the subject matter " + matter.getCode(), e);
        }
    }

    /** demand_requests.matter follows the name with ON UPDATE CASCADE (V008), so the requests keep it. */
    @Override
    public void updateSubjectMatter(String code, String name, String description) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "UPDATE subject_matters SET name = ?, description = ? WHERE code = ?")) {
            statement.setString(1, name);
            statement.setString(2, description);
            statement.setString(3, code);
            statement.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
                throw new DuplicateNameException(name, e);
            }
            throw new DataAccessException("Could not update the subject matter " + code, e);
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the subject matter " + code, e);
        }
    }

    @Override
    public void updateSubjectMatterStatus(String code, boolean active) {
        updateStatus("UPDATE subject_matters SET active = ? WHERE code = ?", code, active, "subject matter");
    }

    private List<SubjectMatter> querySubjectMatters(String sql, String code) {
        List<SubjectMatter> matters = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (code != null) {
                statement.setString(1, code);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    matters.add(new SubjectMatter(rows.getInt("id"), rows.getString("code"), rows.getString("name"),
                        rows.getString("description"), rows.getBoolean("active")));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read subject matters", e);
        }
        return matters;
    }

    private List<JudicialDistrict> queryDistricts(String sql, String code) {
        List<JudicialDistrict> districts = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (code != null) {
                statement.setString(1, code);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    districts.add(new JudicialDistrict(rows.getString("code"), rows.getString("name"),
                        rows.getString("seat_municipality"), rows.getBoolean("active")));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read judicial districts", e);
        }
        return districts;
    }

    private List<Court> queryCourts(String sql, String code) {
        List<Court> courts = new ArrayList<>();
        try (Connection connection = database.getConnection()) {
            Map<String, List<String>> mattersByCourt = subjectMatterCodesByCourt(connection);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (code != null) {
                    statement.setString(1, code);
                }
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        String courtCode = rows.getString("code");
                        CourtAddress address = new CourtAddress(rows.getString("street"),
                            rows.getString("neighborhood"), rows.getString("postal_code"),
                            rows.getString("municipality"), rows.getString("phone"));
                        courts.add(new Court(courtCode, rows.getInt("number"), rows.getString("name"),
                            rows.getString("district_code"), rows.getString("district_name"), address,
                            mattersByCourt.getOrDefault(courtCode, List.of()), rows.getBoolean("active")));
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read courts", e);
        }
        return courts;
    }

    /** One query for every court, so listing the catalog does not cost one query per court. */
    private static Map<String, List<String>> subjectMatterCodesByCourt(Connection connection) throws SQLException {
        Map<String, List<String>> codes = new HashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(
                 "SELECT cm.court_code, m.code FROM court_subject_matters cm "
                     + "JOIN subject_matters m ON m.id = cm.matter_id ORDER BY m.code");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                codes.computeIfAbsent(rows.getString("court_code"), key -> new ArrayList<>()).add(rows.getString("code"));
            }
        }
        return codes;
    }
}
