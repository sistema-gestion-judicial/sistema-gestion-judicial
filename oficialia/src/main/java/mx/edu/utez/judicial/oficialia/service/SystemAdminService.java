package mx.edu.utez.judicial.oficialia.service;

import java.util.Map;
import mx.edu.utez.judicial.oficialia.client.ServiceRefusedException;
import mx.edu.utez.judicial.oficialia.client.SystemAdminClient;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;
import mx.edu.utez.judicial.oficialia.model.SystemAdminForm;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.model.UserRole;

/**
 * The administrator of the judicial body registers the administrators of Audiencias, Tocas and Peritos; each of
 * them then registers the staff of their own system.
 */
public class SystemAdminService {

    /** The temporary password, or the field errors, or a message when the other system could not do it. */
    public record Outcome(String temporaryPassword, Map<String, String> errors, String problem) {

        public boolean isRegistered() {
            return temporaryPassword != null;
        }
    }

    private final SystemAdminClient client;

    public SystemAdminService(SystemAdminClient client) {
        this.client = client;
    }

    public void requireAccess(User user) {
        if (user == null || user.getRole() != UserRole.JUDICIAL_BODY_ADMIN) {
            throw new AccessDeniedException("Solo el administrador del órgano judicial registra a los administradores "
                + "de los otros sistemas.");
        }
    }

    public Outcome register(User user, SystemAdminForm form) {
        requireAccess(user);
        Map<String, String> errors = form.validate();
        if (!errors.isEmpty()) {
            return new Outcome(null, errors, null);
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
}
