package mx.edu.utez.judicial.peritos.service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.dao.UserDao;
import mx.edu.utez.judicial.peritos.model.PasswordChangeForm;
import mx.edu.utez.judicial.peritos.model.SignInResult;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.model.UserAccount;

public class AuthService {

    private static final String PLACEHOLDER_HASH = PasswordHasher.hash("placeholder");
    private static final long SECONDS_PER_MINUTE = 60;

    private final UserDao userDao;
    private final LoginAttemptTracker attemptTracker;

    public AuthService() {
        this(PeritosDaos.users(), LoginAttemptTracker.getInstance());
    }

    public AuthService(UserDao userDao, LoginAttemptTracker attemptTracker) {
        this.userDao = userDao;
        this.attemptTracker = attemptTracker;
    }

    public SignInResult signIn(String email, String password) {
        if (email == null || password == null) {
            return SignInResult.invalidCredentials();
        }
        Optional<Duration> lock = attemptTracker.remainingLock(email);
        if (lock.isPresent()) {
            return locked(lock.get());
        }
        Optional<UserAccount> account = userDao.findByEmail(email);
        String storedHash = account.map(UserAccount::passwordHash).orElse(PLACEHOLDER_HASH);
        if (!PasswordHasher.matches(password, storedHash) || account.isEmpty()) {
            attemptTracker.recordFailure(email);
            return attemptTracker.remainingLock(email)
                .map(AuthService::locked)
                .orElseGet(SignInResult::invalidCredentials);
        }
        attemptTracker.reset(email);
        if (!account.get().active()) {
            return SignInResult.inactiveAccount();
        }
        return SignInResult.signedIn(account.get().user());
    }

    public Map<String, String> changePassword(User user, PasswordChangeForm form) {
        Map<String, String> errors = new LinkedHashMap<>(form.validate());
        Optional<UserAccount> account = userDao.findById(user.getId());
        if (account.isEmpty()) {
            errors.put("currentPassword", "No se encontró su cuenta.");
            return errors;
        }
        String storedHash = account.get().passwordHash();
        if (!errors.containsKey("currentPassword") && !PasswordHasher.matches(form.getCurrentPassword(), storedHash)) {
            errors.put("currentPassword", "La contraseña actual no es correcta.");
        }
        if (!errors.containsKey("newPassword") && form.getNewPassword().equals(form.getCurrentPassword())) {
            errors.put("newPassword", "La nueva contraseña debe ser distinta de la actual.");
        }
        if (errors.isEmpty()) {
            userDao.updatePassword(user.getId(), PasswordHasher.hash(form.getNewPassword()), false);
        }
        return errors;
    }

    public boolean isActive(long userId) {
        return userDao.findById(userId).map(UserAccount::active).orElse(false);
    }

    private static SignInResult locked(Duration remaining) {
        return SignInResult.locked(Math.ceilDiv(remaining.toSeconds(), SECONDS_PER_MINUTE));
    }
}
