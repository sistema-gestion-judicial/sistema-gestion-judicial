package mx.edu.utez.judicial.audiencias.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class NamedApiKeysTest {

    @Test
    void readsKeysWithTheNameOfTheirSystemAndPlainKeys() {
        ApiCredentials credentials = new ApiCredentials("oficialia=k-ofi, peritos=k-per ,k-plain");

        assertEquals(Optional.of("oficialia"), credentials.systemFor("k-ofi"));
        assertEquals(Optional.of("peritos"), credentials.systemFor(" k-per "));
        assertEquals(Optional.of(""), credentials.systemFor("k-plain"));
        assertTrue(credentials.isValid("k-plain"));
        assertFalse(credentials.isValid("oficialia"));
        assertFalse(credentials.isValid(null));
    }
}
