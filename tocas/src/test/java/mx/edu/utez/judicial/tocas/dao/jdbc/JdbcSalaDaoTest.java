package mx.edu.utez.judicial.tocas.dao.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;
import mx.edu.utez.judicial.common.db.Database;
import mx.edu.utez.judicial.common.db.DatabaseConfig;
import mx.edu.utez.judicial.tocas.domain.TocasException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Sala and magistrate rules on a real MySQL. Runs only when TOCAS_TEST_DB_URL points to a server where the test may
 * create and drop its own schema, e.g. jdbc:mysql://127.0.0.1:3307/ (with TOCAS_TEST_DB_USER / TOCAS_TEST_DB_PASSWORD);
 * otherwise it is skipped.
 */
class JdbcSalaDaoTest {
    private static final String SCHEMA = "sgj_tocas_it";
    private static String server;
    private static String user;
    private static String password;
    private static Database db;

    @BeforeAll
    static void createSchema() throws Exception {
        server = System.getenv("TOCAS_TEST_DB_URL");
        assumeTrue(server != null && !server.isBlank(), "TOCAS_TEST_DB_URL not set: MySQL integration test skipped");
        user = env("TOCAS_TEST_DB_USER", "root");
        password = env("TOCAS_TEST_DB_PASSWORD", "");
        try (Connection c = DriverManager.getConnection(server, user, password); Statement st = c.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + SCHEMA);
            st.execute("CREATE DATABASE " + SCHEMA + " CHARACTER SET utf8mb4");
        }
        String url = server.endsWith("/") ? server + SCHEMA : server + "/" + SCHEMA;
        db = new Database(new DatabaseConfig(url, user, password, "com.mysql.cj.jdbc.Driver"));
        exec("CREATE TABLE users (id INT PRIMARY KEY, email VARCHAR(150), full_name VARCHAR(150), active BOOLEAN NOT NULL DEFAULT TRUE)");
        exec("CREATE TABLE salas (id INT PRIMARY KEY, nombre VARCHAR(150), ubicacion VARCHAR(255), materia VARCHAR(3), "
            + "magistrado_titular_id INT NULL, estado VARCHAR(12) NOT NULL DEFAULT 'DISPONIBLE', fecha_libre DATE NULL, distrito VARCHAR(5))");
        exec("CREATE TABLE tocas (id INT PRIMARY KEY, sala_id INT NOT NULL, magistrado_id INT NULL, estado VARCHAR(10) NOT NULL)");
    }

    @AfterAll
    static void dropSchema() throws Exception {
        if (server == null || server.isBlank()) return;
        try (Connection c = DriverManager.getConnection(server, user, password); Statement st = c.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + SCHEMA);
        }
    }

    @BeforeEach
    void data() throws Exception {
        exec("DELETE FROM tocas");
        exec("DELETE FROM salas");
        exec("DELETE FROM users");
        exec("INSERT INTO users (id, email, full_name, active) VALUES (1, 'ana@x.mx', 'Ana', TRUE), (2, 'beto@x.mx', 'Beto', TRUE), "
            + "(3, 'carla@x.mx', 'Carla', FALSE), (4, 'dora@x.mx', 'Dora', TRUE)");
        exec("INSERT INTO salas (id, nombre, materia, magistrado_titular_id, distrito) VALUES "
            + "(10, 'Sala con Ana', 'CIV', 1, 'CVA'), (20, 'Sala libre', 'PEN', NULL, 'CUA')");
        exec("INSERT INTO tocas (id, sala_id, magistrado_id, estado) VALUES (100, 20, NULL, 'NUEVA'), (101, 20, 3, 'PROXIMA'), "
            + "(102, 20, NULL, 'CONCLUIDA'), (103, 10, 1, 'NUEVA'), (104, 10, 1, 'CONCLUIDA')");
    }

    @Test
    void aNewTitularTakesTheOpenTocasWithoutAnActiveMagistrate() throws Exception {
        new JdbcSalaDao(db).setTitular(20, 2);

        assertEquals(2, titular(20));
        assertEquals(2, magistrateOf(100), "toca received while the sala had no titular");
        assertEquals(2, magistrateOf(101), "toca of the magistrate given a baja");
        assertNull(magistrateOf(102), "a concluded toca keeps its history");
        assertEquals(1, magistrateOf(103), "the tocas of other salas do not move");
    }

    @Test
    void aMagistrateDoesNotChangeSala() {
        TocasException e = assertThrows(TocasException.class, () -> new JdbcSalaDao(db).setTitular(20, 1));
        assertEquals(409, e.status());
        assertEquals("MAGISTRATE_FIXED", e.code());
    }

    @Test
    void aSalaWithTitularIsNotGivenAnother() throws Exception {
        JdbcSalaDao salas = new JdbcSalaDao(db);
        assertEquals("MAGISTRATE_FIXED", assertThrows(TocasException.class, () -> salas.setTitular(10, 4)).code());
        assertEquals("MAGISTRATE_FIXED", assertThrows(TocasException.class,
            () -> salas.update(10, "Sala con Ana", null, "CIV", null, "DISPONIBLE", null, "CVA")).code());
        assertEquals(1, titular(10));
    }

    @Test
    void editingASalaKeepsItsTitularAndAssigningTheSameOneAgainDoesNothing() throws Exception {
        JdbcSalaDao salas = new JdbcSalaDao(db);
        salas.update(10, "Sala con Ana (renombrada)", "Edificio B", "CIV", 1, "OCUPADA", null, "CVA");
        salas.setTitular(10, 1);

        assertEquals(1, titular(10));
        assertEquals("Sala con Ana (renombrada)", salas.findById(10).orElseThrow().nombre());
    }

    @Test
    void theFormCanGiveAFreeSalaItsFirstTitular() throws Exception {
        new JdbcSalaDao(db).update(20, "Sala libre", null, "PEN", 4, "DISPONIBLE", null, "CUA");

        assertEquals(4, titular(20));
        assertEquals(4, magistrateOf(100));
    }

    @Test
    void countsOnlyTheActiveTocasOfEachSala() {
        assertEquals(Map.of(10, 1, 20, 2), new JdbcTocaDao(db).activeCountBySala());
    }

    private static Integer titular(int salaId) throws Exception {
        return single("SELECT magistrado_titular_id FROM salas WHERE id = " + salaId);
    }

    private static Integer magistrateOf(int tocaId) throws Exception {
        return single("SELECT magistrado_id FROM tocas WHERE id = " + tocaId);
    }

    private static Integer single(String sql) throws Exception {
        try (Connection c = db.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            int v = rs.getInt(1);
            return rs.wasNull() ? null : v;
        }
    }

    private static void exec(String sql) throws Exception {
        try (Connection c = db.getConnection(); Statement st = c.createStatement()) {
            st.execute(sql);
        }
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return v == null ? fallback : v;
    }
}
