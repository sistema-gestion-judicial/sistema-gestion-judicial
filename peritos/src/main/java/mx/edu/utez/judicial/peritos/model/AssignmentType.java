package mx.edu.utez.judicial.peritos.model;

public enum AssignmentType {
    AUTOMATIC("Automática"),
    MANUAL("Manual");

    private final String label;

    AssignmentType(String label) {
        this.label = label;
    }

    public String getCode() {
        return name();
    }

    public String getLabel() {
        return label;
    }
}
