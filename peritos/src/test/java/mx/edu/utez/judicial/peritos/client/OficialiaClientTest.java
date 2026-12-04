package mx.edu.utez.judicial.peritos.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OficialiaClientTest {

    @Test
    void withoutUrlOrKeyItDoesNotCallOficialia() {
        OficialiaClient client = new OficialiaClient(null, "key");

        assertFalse(client.isConfigured());
        assertTrue(client.find("DE-2026-12-00431").isEmpty());
    }
}
