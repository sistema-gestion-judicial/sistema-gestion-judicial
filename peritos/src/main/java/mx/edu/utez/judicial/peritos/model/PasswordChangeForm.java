package mx.edu.utez.judicial.peritos.model;

import java.util.LinkedHashMap;
import java.util.Map;
import mx.edu.utez.judicial.peritos.config.AuthSettings;

public class PasswordChangeForm {

    private final String currentPassword;
    private final String newPassword;
    private final String confirmation;

    public PasswordChangeForm(String currentPassword, String newPassword, String confirmation) {
        this.currentPassword = currentPassword == null ? "" : currentPassword;
        this.newPassword = newPassword == null ? "" : newPassword;
        this.confirmation = confirmation == null ? "" : confirmation;
    }

    public String getCurrentPassword() {
        return currentPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public Map<String, String> validate() {
        Map<String, String> errors = new LinkedHashMap<>();
        if (currentPassword.isEmpty()) {
            errors.put("currentPassword", ExpertForm.REQUIRED);
        }
        if (newPassword.isEmpty()) {
            errors.put("newPassword", ExpertForm.REQUIRED);
        } else if (newPassword.length() < AuthSettings.PASSWORD_MIN_LENGTH) {
            errors.put("newPassword", "La nueva contraseña debe tener al menos "
                + AuthSettings.PASSWORD_MIN_LENGTH + " caracteres.");
        }
        if (confirmation.isEmpty()) {
            errors.put("confirmation", ExpertForm.REQUIRED);
        } else if (!confirmation.equals(newPassword)) {
            errors.put("confirmation", "Las contraseñas no coinciden.");
        }
        return errors;
    }
}
