package mx.edu.utez.judicial.peritos.model;

public enum UserRole {
    ADMIN("Administrador"),
    EXPERT("Perito");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    public String getCode() {
        return name();
    }

    public String getLabel() {
        return label;
    }
}
