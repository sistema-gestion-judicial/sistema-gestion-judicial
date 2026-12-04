package mx.edu.utez.judicial.oficialia.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SystemAdminFormTest {

    @Test
    void onlyTheAdministratorOfAudienciasNeedsACourt() {
        SystemAdminForm form = new SystemAdminForm();
        form.setSystem("audiencias");
        form.setFirstName(" Ana ");
        form.setLastName("Pérez   López");
        form.setEmail(" Ana@UTEZ.edu.mx ");
        assertEquals(List.of("courtCode"), List.copyOf(form.validate().keySet()));
        assertEquals("Ana Pérez López", form.getFullName());
        assertEquals("ana@utez.edu.mx", form.getEmail());

        form.setSystem("PERITOS");
        assertTrue(form.validate().isEmpty());
    }

    @Test
    void asksForTheSystemNameAndEmail() {
        assertEquals(List.of("system", "firstName", "lastName", "email"),
            List.copyOf(new SystemAdminForm().validate().keySet()));
    }
}
