package mx.edu.utez.judicial.peritos.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import mx.edu.utez.judicial.peritos.dao.InMemoryUserDao;
import mx.edu.utez.judicial.peritos.model.UserAccount;
import mx.edu.utez.judicial.peritos.model.UserRole;
import mx.edu.utez.judicial.peritos.service.PasswordHasher;
import org.junit.jupiter.api.Test;

class InitialAccountsTest {

    private final InMemoryUserDao users = new InMemoryUserDao();

    @Test
    void createsTheAdministratorFromTheEnvironment() {
        Map<String, String> environment = Map.of("PERITOS_ADMIN_EMAIL", " Admin@Peritos.mx ",
            "PERITOS_ADMIN_PASSWORD", "Peritos2026");

        new InitialAccounts(users, environment::get).createIfEmpty();

        UserAccount account = users.findByEmail("admin@peritos.mx").orElseThrow();
        assertEquals(UserRole.ADMIN, account.user().getRole());
        assertFalse(account.user().isMustChangePassword());
        assertTrue(PasswordHasher.matches("Peritos2026", account.passwordHash()));
    }

    @Test
    void rejectsAWeakPassword() {
        Map<String, String> environment = Map.of("PERITOS_ADMIN_EMAIL", "admin@peritos.mx",
            "PERITOS_ADMIN_PASSWORD", "corta");

        new InitialAccounts(users, environment::get).createIfEmpty();

        assertEquals(0, users.count());
    }

    @Test
    void doesNothingWhenThereAreAccounts() {
        users.insert("Ana", "Ruiz", "ana@peritos.mx", UserRole.ADMIN, null, PasswordHasher.hash("Clave2026"), false);
        Map<String, String> environment = Map.of("PERITOS_ADMIN_EMAIL", "admin@peritos.mx",
            "PERITOS_ADMIN_PASSWORD", "Peritos2026");

        new InitialAccounts(users, environment::get).createIfEmpty();

        assertEquals(1, users.count());
    }
}
