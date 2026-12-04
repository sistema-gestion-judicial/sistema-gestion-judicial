package mx.edu.utez.judicial.peritos.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class AdminApiServletTest {

    @Test
    void asksForFirstNameLastNameAndAValidEmail() {
        assertEquals(List.of("firstName", "lastName", "email"),
            List.copyOf(AdminApiServlet.validate(" ", null, "sin-arroba").keySet()));
        assertTrue(AdminApiServlet.validate("Ana", "Pérez López", "ana@utez.edu.mx").isEmpty());
    }

    @Test
    void theTemporaryPasswordHasEveryKindOfCharacter() {
        String password = AdminApiServlet.temporaryPassword();
        assertEquals(12, password.length());
        assertTrue(password.matches(".*[A-Z].*") && password.matches(".*[a-z].*") && password.matches(".*[2-9].*")
            && password.matches(".*[!#$%&*?].*"), password);
    }
}
