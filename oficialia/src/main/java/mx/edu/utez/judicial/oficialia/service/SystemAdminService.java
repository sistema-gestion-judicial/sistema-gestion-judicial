package mx.edu.utez.judicial.oficialia.service;

import java.util.Map;
import mx.edu.utez.judicial.oficialia.client.ServiceRefusedException;
import mx.edu.utez.judicial.oficialia.client.SystemAdminClient;
import mx.edu.utez.judicial.oficialia.dao.CatalogDao;
import mx.edu.utez.judicial.oficialia.dao.DuplicateEmailException;
import mx.edu.utez.judicial.oficialia.dao.UserDao;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;
import mx.edu.utez.judicial.oficialia.model.NewUserAccount;
import mx.edu.utez.judicial.oficialia.model.SystemAdminForm;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.model.UserRole;

/**
 * The administrator of the judicial body registers the administrators of Oficialía (of a court), Audiencias,
 * Tocas and Peritos; each of them then registers the staff of their own system. The one of Oficialía is saved
 * here; the others are created by their system through its API.
 */
public class SystemAdminService {

    /** The temporary password, or the field errors, or a message when the other system could not do it. */
    public record Outcome(String temporaryPassword, Map<String, String> errors, String problem) {

        public boolean isRegistered() {
            return temporaryPassword != null;
        }
    }

    private final SystemAdminClient client;
    private final UserDao users;
    private final CatalogDao catalogs;

    public SystemAdminService(SystemAdminClient client, UserDao users, CatalogDao catalogs) {
        this.client = client;
        this.users = users;
        this.catalogs = catalogs;
    }

    public void requireAccess(User user) {
        if (user == null || user.getRole() != UserRole.JUDICIAL_BODY_ADMIN) {
            throw new AccessDeniedException("Solo el administrador del órgano judicial registra a los administradores "
                + "de los otros sistemas.");
        }
    }

    /** True when the other system is not deployed yet and its registration is only simulated. */
    public boolean isSimulated(String system) {
        return !"OFICIALIA".equals(system) && !client.isConfigured(system);
    }

    public Outcome register(User user, SystemAdminForm form) {
        requireAccess(user);
        Map<String, String> errors = form.validate();
        if (!errors.isEmpty()) {
            return new Outcome(null, errors, null);
        }
        if ("OFICIALIA".equals(form.getSystem())) {
            return registerCourtAdmin(form);
        }
        try {
            return new Outcome(client.register(form), Map.of(), null);
        } catch (ServiceRefusedException e) {
            if (e.getStatus() == 409) {
                return new Outcome(null, Map.of("email", "Ya existe una cuenta con ese correo en "
                    + form.getSystemLabel() + "."), null);
            }
            return new Outcome(null, Map.of(), form.getSystemLabel() + " rechazó el registro (" + e.getStatus()
                + (e.getErrorCode() == null || e.getErrorCode().isEmpty() ? "" : " " + e.getErrorCode())
                + "). Revise que la clave de Oficialía esté dada de alta en ese sistema con el nombre oficialia.");
        } catch (ServiceUnavailableException e) {
            return new Outcome(null, Map.of(), client.isConfigured(form.getSystem())
                ? form.getSystemLabel() + " no respondió. Intente de nuevo en unos minutos."
                : "Oficialía no tiene configurada la conexión con " + form.getSystemLabel() + ".");
        }
    }

    /** The administrator of Oficialía of a court: the clerks they register work in the same court. */
    private Outcome registerCourtAdmin(SystemAdminForm form) {
        boolean courtExists = catalogs.findCourts().stream()
            .anyMatch(court -> court.isActive() && court.getCode().equals(form.getCourtCode()));
        if (!courtExists) {
            return new Outcome(null, Map.of("courtCode", "Seleccione un juzgado activo."), null);
        }
        if (users.findByEmail(form.getEmail()).isPresent()) {
            return new Outcome(null, Map.of("email", "Ya existe una cuenta con ese correo en Oficialía."), null);
        }
        String temporaryPassword = TemporaryPassword.generate();
        try {
            users.insert(new NewUserAccount(form.getFirstName(), form.getLastName(), form.getEmail(),
                UserRole.COURT_ADMIN, form.getCourtCode(), PasswordHasher.hash(temporaryPassword), true, true));
        } catch (DuplicateEmailException e) {
            return new Outcome(null, Map.of("email", "Ya existe una cuenta con ese correo en Oficialía."), null);
        }
        return new Outcome(temporaryPassword, Map.of(), null);
    }
}
