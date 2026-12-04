package mx.edu.utez.judicial.oficialia.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Runs without a database: a listed script that is missing stops the startup in every environment. */
class MigrationListTest {

    @Test
    void everyListedMigrationIsOnTheClasspath() {
        for (String script : DatabaseStartupListener.MIGRATIONS) {
            assertNotNull(getClass().getClassLoader().getResource("db/migration/" + script), script);
        }
    }

    @Test
    void migrationsAreListedInOrderAndOnlyOnce() {
        List<String> scripts = DatabaseStartupListener.MIGRATIONS;
        assertEquals(scripts.stream().sorted().distinct().toList(), scripts);
    }
}
