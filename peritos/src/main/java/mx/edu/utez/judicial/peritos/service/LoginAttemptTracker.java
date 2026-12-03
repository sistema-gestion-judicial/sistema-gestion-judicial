package mx.edu.utez.judicial.peritos.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import mx.edu.utez.judicial.peritos.config.AuthSettings;
import mx.edu.utez.judicial.peritos.dao.UserDao;

public class LoginAttemptTracker {

    private static final Duration ENTRY_LIFETIME = Duration.ofMinutes(AuthSettings.LOCK_MINUTES);
    private static final LoginAttemptTracker INSTANCE = new LoginAttemptTracker(Instant::now);

    private final Map<String, Attempts> attemptsByEmail = new ConcurrentHashMap<>();
    private final Supplier<Instant> clock;

    public LoginAttemptTracker(Supplier<Instant> clock) {
        this.clock = clock;
    }

    public static LoginAttemptTracker getInstance() {
        return INSTANCE;
    }

    public Optional<Duration> remainingLock(String email) {
        Instant now = clock.get();
        Attempts attempts = attemptsByEmail.get(UserDao.normalize(email));
        if (attempts == null || !attempts.isLocked() || attempts.isExpired(now)) {
            return Optional.empty();
        }
        return Optional.of(Duration.between(now, attempts.expiresAt()));
    }

    public void recordFailure(String email) {
        Instant now = clock.get();
        attemptsByEmail.values().removeIf(attempts -> attempts.isExpired(now));
        attemptsByEmail.compute(UserDao.normalize(email), (key, current) -> {
            boolean alive = current != null && !current.isExpired(now);
            if (alive && current.isLocked()) {
                return current;
            }
            return new Attempts((alive ? current.failures() : 0) + 1, now.plus(ENTRY_LIFETIME));
        });
    }

    public void reset(String email) {
        attemptsByEmail.remove(UserDao.normalize(email));
    }

    private record Attempts(int failures, Instant expiresAt) {

        boolean isLocked() {
            return failures >= AuthSettings.MAX_FAILED_ATTEMPTS;
        }

        boolean isExpired(Instant now) {
            return !now.isBefore(expiresAt);
        }
    }
}
