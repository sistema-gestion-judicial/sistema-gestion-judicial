package mx.edu.utez.judicial.peritos.listener;

import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.logging.Logger;
import mx.edu.utez.judicial.peritos.config.AuthSettings;
import mx.edu.utez.judicial.peritos.dao.UserDao;
import mx.edu.utez.judicial.peritos.model.UserRole;
import mx.edu.utez.judicial.peritos.service.PasswordHasher;

public final class InitialAccounts {

    private static final Logger LOG = Logger.getLogger(InitialAccounts.class.getName());
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserDao users;
    private final Function<String, String> environment;

    public InitialAccounts(UserDao users, Function<String, String> environment) {
        this.users = users;
        this.environment = environment;
    }

    public void createIfEmpty() {
        if (users.count() > 0) {
            return;
        }
        if (!createAdministrator()) {
            LOG.warning("There are no user accounts and nobody can sign in: set PERITOS_ADMIN_EMAIL and "
                + "PERITOS_ADMIN_PASSWORD and restart to create the administrator");
        }
    }

    private boolean createAdministrator() {
        String email = read("PERITOS_ADMIN_EMAIL");
        String password = read("PERITOS_ADMIN_PASSWORD");
        if (email == null && password == null) {
            return false;
        }
        Optional<String> problem = problemWith(email, password);
        if (problem.isPresent()) {
            LOG.warning("The administrator was not created: " + problem.get());
            return false;
        }
        String firstName = Optional.ofNullable(read("PERITOS_ADMIN_FIRST_NAME")).orElse("Administrador");
        String lastName = Optional.ofNullable(read("PERITOS_ADMIN_LAST_NAME")).orElse("del sistema");
        users.insert(firstName, lastName, email, UserRole.ADMIN, null, PasswordHasher.hash(password), false);
        LOG.info("Created the administrator " + UserDao.normalize(email));
        return true;
    }

    static Optional<String> problemWith(String email, String password) {
        if (email == null || !EMAIL.matcher(email).matches()) {
            return Optional.of("PERITOS_ADMIN_EMAIL is missing or is not a valid e-mail");
        }
        if (password == null || password.length() < AuthSettings.PASSWORD_MIN_LENGTH
            || password.chars().noneMatch(Character::isLetter) || password.chars().noneMatch(Character::isDigit)) {
            return Optional.of("PERITOS_ADMIN_PASSWORD must have at least " + AuthSettings.PASSWORD_MIN_LENGTH
                + " characters, with letters and numbers");
        }
        return Optional.empty();
    }

    private String read(String name) {
        String value = environment.apply(name);
        return value == null || value.isBlank() ? null : value.trim();
    }
}
