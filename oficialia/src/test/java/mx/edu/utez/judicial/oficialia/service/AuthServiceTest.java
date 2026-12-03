package mx.edu.utez.judicial.oficialia.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import mx.edu.utez.judicial.oficialia.config.AuthSettings;
import mx.edu.utez.judicial.oficialia.dao.InMemoryUserDao;
import mx.edu.utez.judicial.oficialia.dao.UserDao;
import mx.edu.utez.judicial.oficialia.model.NewUserAccount;
import mx.edu.utez.judicial.oficialia.model.SignInResult;
import mx.edu.utez.judicial.oficialia.model.SignInResult.Status;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.model.UserAccount;
import mx.edu.utez.judicial.oficialia.model.UserRole;
import mx.edu.utez.judicial.oficialia.model.UserSummary;
import org.junit.jupiter.api.Test;

class AuthServiceTest {

    private static final String EMAIL = "ana@utez.edu.mx";
    private static final String INACTIVE_EMAIL = "beto@utez.edu.mx";
    private static final String PASSWORD = "test-password";
    private static final String WRONG_PASSWORD = "other-password";
    private static final String HASH = PasswordHasher.hash(PASSWORD);

    private final AuthService service = new AuthService(
            new InMemoryUserDao(List.of(account(EMAIL, true), account(INACTIVE_EMAIL, false))),
            new LoginAttemptTracker(() -> Instant.parse("2026-11-09T10:00:00Z")));

    @Test
    void acceptsTheRightPasswordIgnoringEmailCase() {
        SignInResult result = service.signIn(" ANA@utez.edu.mx ", PASSWORD);

        assertEquals(Status.SIGNED_IN, result.status());
        assertEquals(EMAIL, result.user().getEmail());
    }

    @Test
    void rejectsAWrongPassword() {
        assertEquals(Status.INVALID_CREDENTIALS, service.signIn(EMAIL, WRONG_PASSWORD).status());
    }

    @Test
    void rejectsAnUnknownEmail() {
        assertEquals(Status.INVALID_CREDENTIALS, service.signIn("nobody@utez.edu.mx", PASSWORD).status());
    }

    @Test
    void treatsANullPasswordAsInvalidCredentials() {
        assertEquals(Status.INVALID_CREDENTIALS, service.signIn(EMAIL, null).status());
    }

    @Test
    void reportsAnInactiveAccountOnlyAfterTheRightPassword() {
        assertEquals(Status.INACTIVE_ACCOUNT, service.signIn(INACTIVE_EMAIL, PASSWORD).status());
        assertEquals(Status.INVALID_CREDENTIALS, service.signIn(INACTIVE_EMAIL, WRONG_PASSWORD).status());
    }

    @Test
    void locksOnTheLastAllowedFailureAndReportsTheMinutes() {
        failAttempts(EMAIL, AuthSettings.MAX_FAILED_ATTEMPTS - 1);

        SignInResult result = service.signIn(EMAIL, WRONG_PASSWORD);

        assertEquals(Status.LOCKED, result.status());
        assertEquals(AuthSettings.LOCK_MINUTES, result.lockedMinutes());
    }

    @Test
    void keepsTheLockEvenWithTheRightPassword() {
        failAttempts(EMAIL, AuthSettings.MAX_FAILED_ATTEMPTS);

        assertEquals(Status.LOCKED, service.signIn(EMAIL, PASSWORD).status());
    }

    @Test
    void locksUnknownEmailsLikeRealOnes() {
        failAttempts("nobody@utez.edu.mx", AuthSettings.MAX_FAILED_ATTEMPTS - 1);

        assertEquals(Status.LOCKED, service.signIn("nobody@utez.edu.mx", WRONG_PASSWORD).status());
    }

    @Test
    void aSuccessfulSignInRestartsTheCount() {
        failAttempts(EMAIL, AuthSettings.MAX_FAILED_ATTEMPTS - 1);
        service.signIn(EMAIL, PASSWORD);

        assertEquals(Status.INVALID_CREDENTIALS, service.signIn(EMAIL, WRONG_PASSWORD).status());
    }

    @Test
    void tellsWhetherAnAccountCanKeepUsingTheSystem() {
        assertTrue(service.isActive(EMAIL));
        assertFalse(service.isActive(INACTIVE_EMAIL));
        assertFalse(service.isActive("nobody@utez.edu.mx"));
    }

    @Test
    void doesNotReadTheAccountOnEveryPageAfterSigningIn() {
        AtomicInteger reads = new AtomicInteger();
        InMemoryUserDao accounts = new InMemoryUserDao(List.of(account(EMAIL, true)));
        UserDao countingDao = new UserDao() {
            @Override
            public Optional<UserAccount> findByEmail(String email) {
                reads.incrementAndGet();
                return accounts.findByEmail(email);
            }

            @Override
            public List<UserSummary> findByCourt(String courtName) {
                return accounts.findByCourt(courtName);
            }

            @Override
            public void insert(NewUserAccount account) {
                accounts.insert(account);
            }

            @Override
            public void updatePasswordHash(String email, String passwordHash) {
                accounts.updatePasswordHash(email, passwordHash);
            }
        };
        AuthService cached = new AuthService(countingDao,
            new LoginAttemptTracker(() -> Instant.parse("2026-11-09T10:00:00Z")),
            new ActiveAccountCache(() -> Instant.parse("2026-11-09T10:00:00Z"), Duration.ofSeconds(60)));

        assertEquals(Status.SIGNED_IN, cached.signIn(EMAIL, PASSWORD).status());
        for (int page = 0; page < 10; page++) {
            assertTrue(cached.isActive(EMAIL));
        }

        assertEquals(1, reads.get(), "only the sign in reads the account");
    }

    private void failAttempts(String email, int times) {
        for (int i = 0; i < times; i++) {
            service.signIn(email, WRONG_PASSWORD);
        }
    }

    private static UserAccount account(String email, boolean active) {
        return new UserAccount(new User(email, "Test User", UserRole.CLERK, "Juzgado de Cuautla"), HASH, active);
    }

    @Test
    void tellsWhenTheAccountCannotBeUsedBecauseItsCourtIsInactive() {
        User clerk = new User("carla@utez.edu.mx", "Carla Díaz", UserRole.CLERK, "Juzgado de Cuautla");
        AuthService withInactiveCourt = new AuthService(
            new InMemoryUserDao(List.of(new UserAccount(clerk, HASH, false, false))),
            new LoginAttemptTracker(() -> Instant.parse("2026-11-09T10:00:00Z")));

        assertEquals(Status.INACTIVE_COURT, withInactiveCourt.signIn("carla@utez.edu.mx", PASSWORD).status());
        assertFalse(withInactiveCourt.isActive("carla@utez.edu.mx"));
    }
}
