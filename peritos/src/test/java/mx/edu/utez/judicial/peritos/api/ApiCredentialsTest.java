package mx.edu.utez.judicial.peritos.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class ApiCredentialsTest {

    @Test
    void findsTheSystemThatOwnsTheKey() {
        ApiCredentials credentials = new ApiCredentials("audiencias=abc; tocas=xyz;roto");

        assertEquals(Optional.of("audiencias"), credentials.systemFor("abc"));
        assertEquals(Optional.of("tocas"), credentials.systemFor(" xyz "));
        assertTrue(credentials.systemFor("nope").isEmpty());
        assertTrue(credentials.systemFor(null).isEmpty());
    }

    @Test
    void withoutDefinitionNoKeyIsValid() {
        assertTrue(new ApiCredentials(null).isEmpty());
        assertTrue(new ApiCredentials(null).systemFor("abc").isEmpty());
    }
}
