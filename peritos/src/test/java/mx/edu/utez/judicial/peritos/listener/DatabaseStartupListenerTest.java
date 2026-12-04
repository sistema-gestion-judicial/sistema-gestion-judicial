package mx.edu.utez.judicial.peritos.listener;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class DatabaseStartupListenerTest {

    @Test
    void everyMigrationIsOnTheClasspathAndNotEmpty() throws Exception {
        for (String script : DatabaseStartupListener.MIGRATIONS) {
            String path = "db/migration/" + script;
            try (InputStream stream = getClass().getClassLoader().getResourceAsStream(path)) {
                assertNotNull(stream, "Missing migration " + path);
                assertFalse(new String(stream.readAllBytes(), StandardCharsets.UTF_8).isBlank(),
                    "Empty migration " + path);
            }
        }
    }
}
