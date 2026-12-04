package mx.edu.utez.judicial.oficialia.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The administrator of another system that the administrator of the judicial body registers: the administrator
 * of Audiencias of a court, the administrator of Tocas or the administrator of Peritos. The court administrators
 * of Oficialía are registered in Usuarios.
 */
public class SystemAdminForm {

    public static final List<String> SYSTEMS = List.of("AUDIENCIAS", "TOCAS", "PERITOS");
    public static final int MAX_NAME_LENGTH = 80;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private String system = "";
    private String firstName = "";
    private String lastName = "";
    private String email = "";
    private String courtCode = "";

    /** Field to message in Spanish; empty when it can be sent. */
    public Map<String, String> validate() {
        Map<String, String> errors = new LinkedHashMap<>();
        if (!SYSTEMS.contains(system)) {
            errors.put("system", "Seleccione el sistema.");
        }
        if (firstName.isEmpty() || firstName.length() > MAX_NAME_LENGTH) {
            errors.put("firstName", "Escriba el nombre (hasta " + MAX_NAME_LENGTH + " caracteres).");
        }
        if (lastName.isEmpty() || lastName.length() > MAX_NAME_LENGTH) {
            errors.put("lastName", "Escriba los apellidos (hasta " + MAX_NAME_LENGTH + " caracteres).");
        }
        if (!EMAIL.matcher(email).matches() || email.length() > 150) {
            errors.put("email", "Escriba un correo válido.");
        }
        if ("AUDIENCIAS".equals(system) && courtCode.isEmpty()) {
            errors.put("courtCode", "Seleccione el juzgado: el administrador de Audiencias trabaja en uno.");
        }
        return errors;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    /** Only Audiencias ties its administrator to a court; Tocas and Peritos serve the whole judicial body. */
    public boolean needsCourt() {
        return "AUDIENCIAS".equals(system);
    }

    public String getSystemLabel() {
        return switch (system) {
            case "AUDIENCIAS" -> "Audiencias";
            case "TOCAS" -> "Tocas (magistrados)";
            case "PERITOS" -> "Peritos";
            default -> system;
        };
    }

    public String getSystem() {
        return system;
    }

    public void setSystem(String system) {
        this.system = system == null ? "" : system.trim().toUpperCase();
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName == null ? "" : firstName.trim().replaceAll("\\s+", " ");
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName == null ? "" : lastName.trim().replaceAll("\\s+", " ");
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? "" : email.trim().toLowerCase();
    }

    public String getCourtCode() {
        return courtCode;
    }

    public void setCourtCode(String courtCode) {
        this.courtCode = courtCode == null ? "" : courtCode.trim();
    }
}
