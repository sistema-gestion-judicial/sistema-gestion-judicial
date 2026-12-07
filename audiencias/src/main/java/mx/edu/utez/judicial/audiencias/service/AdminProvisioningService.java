package mx.edu.utez.judicial.audiencias.service;

import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.audiencias.dao.user.UserDao;
import mx.edu.utez.judicial.audiencias.model.user.Role;
import mx.edu.utez.judicial.audiencias.model.user.User;
import mx.edu.utez.judicial.audiencias.security.PasswordHasher;

/**
 * The administrator of the judicial body (in Oficialía) registers the administrator of Audiencias of each court.
 * The account gets a temporary password, returned once to Oficialía, that must be changed at the first sign in.
 */
public class AdminProvisioningService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern COURT = Pattern.compile("^\\d{2}$");
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnpqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "!#$%&*?";
    private static final SecureRandom RANDOM = new SecureRandom();

    /** The account created, or the field errors in Spanish; emailTaken when the email already has an account. */
    public record Outcome(String email, String temporaryPassword, Map<String, String> errors, boolean emailTaken) {

        public boolean isCreated() {
            return temporaryPassword != null;
        }
    }

    private final UserDao users;

    public AdminProvisioningService(UserDao users) {
        this.users = users;
    }

    public Outcome create(String fullName, String email, String courtCode) {
        Map<String, String> errors = validate(fullName, email, courtCode);
        if (!errors.isEmpty()) {
            return new Outcome(null, null, errors, false);
        }
        String normalized = email.trim().toLowerCase();
        if (users.findByEmail(normalized).isPresent()) {
            return new Outcome(normalized, null, Map.of("email", "Ya existe una cuenta con ese correo."), true);
        }
        User admin = new User(null, Role.ADMINISTRATOR, true, normalized, fullName.trim());
        admin.setMustChangePassword(true);
        String password = temporaryPassword();
        int id = users.insert(admin, PasswordHasher.hash(password));
        users.assignCourt(id, courtCode.trim());
        return new Outcome(normalized, password, Map.of(), false);
    }

    static Map<String, String> validate(String fullName, String email, String courtCode) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (fullName == null || fullName.isBlank()) {
            errors.put("fullName", "Escriba el nombre completo.");
        } else if (fullName.trim().length() > 150) {
            errors.put("fullName", "No puede pasar de 150 caracteres.");
        }
        if (email == null || !EMAIL.matcher(email.trim()).matches() || email.trim().length() > 150) {
            errors.put("email", "Escriba un correo válido.");
        }
        if (courtCode == null || !COURT.matcher(courtCode.trim()).matches()) {
            errors.put("courtCode", "Indique la clave de dos dígitos del juzgado.");
        }
        return errors;
    }

    /** 12 characters with upper and lower case letters, digits and a symbol, without look-alikes (0/O, 1/l). */
    public static String temporaryPassword() {
        String all = UPPER + LOWER + DIGITS + SYMBOLS;
        StringBuilder password = new StringBuilder();
        password.append(pick(UPPER)).append(pick(LOWER)).append(pick(DIGITS)).append(pick(SYMBOLS));
        while (password.length() < 12) {
            password.append(pick(all));
        }
        for (int i = password.length() - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char swap = password.charAt(i);
            password.setCharAt(i, password.charAt(j));
            password.setCharAt(j, swap);
        }
        return password.toString();
    }

    private static char pick(String from) {
        return from.charAt(RANDOM.nextInt(from.length()));
    }
}
