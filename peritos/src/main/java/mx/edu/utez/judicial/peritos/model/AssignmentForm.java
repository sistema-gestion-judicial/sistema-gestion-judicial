package mx.edu.utez.judicial.peritos.model;

import java.util.Map;

public class AssignmentForm {

    private final String expertId;
    private final String reason;
    private final Map<String, String> errors;

    public AssignmentForm(String expertId, String reason, Map<String, String> errors) {
        this.expertId = expertId == null ? "" : expertId;
        this.reason = reason == null ? "" : reason;
        this.errors = errors == null ? Map.of() : Map.copyOf(errors);
    }

    public String getExpertId() {
        return expertId;
    }

    public String getReason() {
        return reason;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
