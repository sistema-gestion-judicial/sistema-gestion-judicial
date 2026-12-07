package mx.edu.utez.judicial.tocas.service;

import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.Domain.UserRow;
import mx.edu.utez.judicial.tocas.domain.TocasException;

import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Map;

/** User accounts of Tocas (administrator and magistrates): registration, changes, deactivation and passwords. */
public class AccountService {
    private static final String PW_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuditService auditService = new AuditService();

    public UserRow find(int id) {
        return TocasDaos.users().findById(id)
            .orElseThrow(() -> new TocasException(404, "USER_NOT_FOUND", "Usuario no encontrado."));
    }

    /**
     * Registers an account. Without a password a temporary one is generated, returned as "temporaryPassword",
     * and the account must change it at the first sign in.
     */
    public Map<String, Object> create(String email, String fullName, String password, String role, SessionUser actor) {
        boolean generated = password == null;
        String pw = generated ? generatePassword() : password;
        if (!generated) checkPassword(pw);
        String salt = PasswordHasher.newSalt();
        int id = TocasDaos.users().insert(email, fullName, role, PasswordHasher.hash(pw, salt), salt);
        if (generated) TocasDaos.users().requirePasswordChange(id);
        auditService.log(actor.id(), "CREAR_USUARIO", "users", "id " + id + " · " + email + " · " + role);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("user", find(id));
        if (generated) out.put("temporaryPassword", pw);
        return out;
    }

    /**
     * Changes an account; a null value keeps the current one. With forcedRole the account must have that role.
     * A deactivated magistrate leaves the sala they held.
     */
    public UserRow update(int id, String forcedRole, String email, String fullName, Boolean active, SessionUser actor) {
        UserRow cur = find(id);
        if (forcedRole != null && !forcedRole.equals(cur.role())) {
            throw new TocasException(404, "USER_NOT_FOUND", "Usuario no encontrado.");
        }
        String newEmail = email != null ? email : cur.email();
        String newName = fullName != null ? fullName : cur.fullName();
        boolean newActive = active != null ? active : cur.active();
        if (!newActive && id == actor.id()) {
            throw new TocasException(409, "CANNOT_DEACTIVATE_SELF", "No puede darse de baja a sí mismo.");
        }
        TocasDaos.users().update(id, newEmail, newName, cur.role(), newActive);
        if (!newActive && Domain.MAGISTRADO.equals(cur.role())) TocasDaos.salas().clearTitular(id);
        auditService.log(actor.id(), newActive ? "ACTUALIZAR_USUARIO" : "BAJA_USUARIO", "users", "id " + id + " · " + newEmail);
        return find(id);
    }

    /**
     * Oficialía (the administrator of the judicial body) registers the administrator of Tocas. Returns the
     * temporary password, which must be changed at the first sign in.
     */
    public String provisionAdmin(String email, String fullName) {
        if (TocasDaos.users().findCredentials(email).isPresent()) {
            throw new TocasException(409, "EMAIL_TAKEN", "Ya existe una cuenta con ese correo.");
        }
        String password = generatePassword();
        String salt = PasswordHasher.newSalt();
        int id = TocasDaos.users().insert(email, fullName, Domain.ADMIN_TOCAS, PasswordHasher.hash(password, salt), salt);
        TocasDaos.users().requirePasswordChange(id);
        auditService.log(null, "CREAR_USUARIO", "users",
            "id " + id + " · " + email + " · " + Domain.ADMIN_TOCAS + " · registrado desde Oficialía");
        return password;
    }

    /** At least 8 characters, with letters and digits. */
    public static void checkPassword(String pw) {
        String problem = passwordProblem(pw);
        if (problem != null) throw new TocasException(400, "VALIDATION_ERROR", problem);
    }

    /** What is wrong with a password, in Spanish; null when it can be used. */
    public static String passwordProblem(String pw) {
        if (pw == null || pw.length() < 8 || pw.chars().noneMatch(Character::isLetter) || pw.chars().noneMatch(Character::isDigit)) {
            return "La contraseña debe tener 8 caracteres o más, con letras y números.";
        }
        return null;
    }

    static String generatePassword() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) sb.append(PW_CHARS.charAt(RANDOM.nextInt(PW_CHARS.length())));
        sb.append(RANDOM.nextInt(10)).append(RANDOM.nextInt(10));
        return sb.toString();
    }
}
