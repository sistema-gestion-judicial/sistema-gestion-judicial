package mx.edu.utez.judicial.tocas.service;

import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;

import mx.edu.utez.judicial.tocas.dao.UserDao;
import mx.edu.utez.judicial.tocas.model.User;

import java.util.regex.Pattern;

public class AuthService {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String DUMMY_SALT = PasswordHasher.newSalt();

    private final UserDao userDao = new UserDao();
    private final AuditService auditService = new AuditService();

    /**
     * Validates the form and checks the credentials.
     *
     * @throws BusinessException with the message to show under the form
     */
    public User authenticate(String email, String password) {
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        if (cleanEmail.isEmpty()) {
            throw new BusinessException("Ingrese su correo electrónico.");
        }
        if (!EMAIL.matcher(cleanEmail).matches()) {
            throw new BusinessException("Ingrese un correo electrónico válido.");
        }
        if (password == null || password.isEmpty()) {
            throw new BusinessException("Ingrese su contraseña.");
        }
        User user = userDao.findByEmail(cleanEmail);
        if (user == null) {
            PasswordHasher.hash(password, DUMMY_SALT); // keep timing similar
            throw new BusinessException("Correo o contraseña incorrectos.");
        }
        if (!PasswordHasher.matches(password, user.getSalt(), user.getPasswordHash())) {
            throw new BusinessException("Correo o contraseña incorrectos.");
        }
        return user;
    }

    /**
     * One sign in for everybody: the account of the administrator of Tocas (ADMIN_TOCAS) opens the administration
     * screens. Null when the email is not an active administrator's or the password does not match (then the
     * magistrate check answers, with the same generic message). Records the sign in in the bitácora.
     */
    public SessionUser authenticateAdmin(String email, String password) {
        if (!Persistence.isMySql() || email == null || email.isBlank() || password == null || password.isEmpty()) return null;
        try {
            var found = TocasDaos.users().findCredentials(email.trim().toLowerCase());
            if (found.isEmpty()) return null;
            var c = found.get();
            if (!Domain.ADMIN_TOCAS.equals(c.user().role()) || !c.user().active()) return null;
            if (!PasswordHasher.matches(password, c.salt(), c.passwordHash())) return null;
            SessionUser admin = new SessionUser(c.user().id(), c.user().email(), c.user().fullName(), c.user().role());
            auditService.log(admin.id(), "LOGIN", "users", admin.email());
            return admin;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** True while the account still has the temporary password it was registered with. */
    public boolean mustChangePassword(int userId) {
        return Persistence.isMySql() && TocasDaos.users().mustChangePassword(userId);
    }

    /**
     * Replaces the temporary password with the one the user chose.
     *
     * @throws BusinessException with the message to show under the form
     */
    public void changePassword(int userId, String email, String password, String confirmation) {
        String problem = AccountService.passwordProblem(password);
        if (problem == null && !password.equals(confirmation)) problem = "Las dos contraseñas no coinciden.";
        if (problem != null) throw new BusinessException(problem);
        String salt = PasswordHasher.newSalt();
        TocasDaos.users().updatePassword(userId, PasswordHasher.hash(password, salt), salt, false);
        auditService.log(userId, "CAMBIAR_CONTRASENA", "users", email);
    }
}
