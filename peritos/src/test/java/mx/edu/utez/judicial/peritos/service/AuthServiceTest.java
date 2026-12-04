package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Map;
import mx.edu.utez.judicial.peritos.dao.InMemoryUserDao;
import mx.edu.utez.judicial.peritos.model.PasswordChangeForm;
import mx.edu.utez.judicial.peritos.model.SignInResult;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.model.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthServiceTest {

    private final InMemoryUserDao users = new InMemoryUserDao();
    private final AuthService service = new AuthService(users, new LoginAttemptTracker(Instant::now));
    private long id;

    @BeforeEach
    void setUp() {
        id = users.insert("Laura", "Méndez", "laura@peritos.mx", UserRole.ADMIN, null,
            PasswordHasher.hash("Clave2026"), false);
    }

    @Test
    void signsInWithTheRightPassword() {
        SignInResult result = service.signIn("LAURA@peritos.mx", "Clave2026");

        assertEquals(SignInResult.Status.SIGNED_IN, result.status());
        assertEquals("LM", result.user().getInitials());
    }

    @Test
    void locksTheEmailAfterThreeFailures() {
        service.signIn("laura@peritos.mx", "mala");
        service.signIn("laura@peritos.mx", "mala");
        SignInResult third = service.signIn("laura@peritos.mx", "mala");

        assertEquals(SignInResult.Status.LOCKED, third.status());
        assertEquals(SignInResult.Status.LOCKED, service.signIn("laura@peritos.mx", "Clave2026").status());
    }

    @Test
    void unknownEmailsGetTheSameAnswer() {
        assertEquals(SignInResult.Status.INVALID_CREDENTIALS, service.signIn("nadie@peritos.mx", "Clave2026").status());
    }

    @Test
    void changesThePasswordOnlyWithTheCurrentOne() {
        User user = users.findById(id).orElseThrow().user();

        Map<String, String> wrong = service.changePassword(user, new PasswordChangeForm("mala", "Nueva2026", "Nueva2026"));
        assertTrue(wrong.containsKey("currentPassword"));

        assertTrue(service.changePassword(user, new PasswordChangeForm("Clave2026", "Nueva2026", "Nueva2026")).isEmpty());
        assertEquals(SignInResult.Status.SIGNED_IN, service.signIn("laura@peritos.mx", "Nueva2026").status());
        assertFalse(users.findById(id).orElseThrow().user().isMustChangePassword());
    }

    @Test
    void theNewPasswordMustBeLongEnoughAndConfirmed() {
        Map<String, String> errors = new PasswordChangeForm("Clave2026", "corta", "otra").validate();

        assertTrue(errors.containsKey("newPassword"));
        assertTrue(errors.containsKey("confirmation"));
    }
}
