package mx.edu.utez.judicial.audiencias.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AdminProvisioningServiceTest {

    @Test
    void asksForNameEmailAndTheTwoDigitsOfTheCourt() {
        assertEquals(List.of("fullName", "email", "courtCode"),
            List.copyOf(AdminProvisioningService.validate(" ", "sin-arroba", "123").keySet()));
        assertTrue(AdminProvisioningService.validate("Ana Pérez", "ana@utez.edu.mx", "12").isEmpty());
    }

    @Test
    void theTemporaryPasswordHasEveryKindOfCharacterAndChangesEachTime() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            String password = AdminProvisioningService.temporaryPassword();
            assertEquals(12, password.length());
            assertTrue(password.matches(".*[A-Z].*") && password.matches(".*[a-z].*")
                && password.matches(".*[2-9].*") && password.matches(".*[!#$%&*?].*"), password);
            seen.add(password);
        }
        assertEquals(50, seen.size());
    }
}
