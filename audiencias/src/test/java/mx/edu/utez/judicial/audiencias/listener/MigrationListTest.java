package mx.edu.utez.judicial.audiencias.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/** Runs without a database: a listed script that is missing stops the startup in every environment. */
class MigrationListTest {

    @Test
    void everyListedMigrationIsOnTheClasspathInOrder() {
        for (String script : DatabaseStartupListener.MIGRATIONS) {
            assertNotNull(getClass().getClassLoader().getResource("db/migration/" + script), script);
        }
        assertEquals(DatabaseStartupListener.MIGRATIONS.stream().sorted().distinct().toList(),
            DatabaseStartupListener.MIGRATIONS);
    }
}
