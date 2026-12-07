package mx.edu.utez.judicial.oficialia.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import mx.edu.utez.judicial.oficialia.model.SystemAdminForm;
import org.junit.jupiter.api.Test;

class SystemAdminClientTest {

    @Test
    void aSystemNotDeployedYetIsSimulatedAndRefusesARepeatedEmail() {
        SystemAdminClient client = new SystemAdminClient(Optional.empty(), Optional.empty(), Optional.empty());
        SystemAdminForm form = new SystemAdminForm();
        form.setSystem("TOCAS");
        form.setFirstName("Marta");
        form.setLastName("Ríos");
        form.setEmail("mrios@utez.edu.mx");

        assertFalse(client.isConfigured("TOCAS"));
        assertFalse(client.register(form).isEmpty());
        ServiceRefusedException repeat = assertThrows(ServiceRefusedException.class, () -> client.register(form));
        assertEquals(409, repeat.getStatus());
    }
}
