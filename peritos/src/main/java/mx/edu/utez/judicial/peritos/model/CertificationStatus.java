package mx.edu.utez.judicial.peritos.model;

public enum CertificationStatus {
    VALID("Vigente"),
    IN_REVIEW("En revisión"),
    EXPIRED("Vencida");

    private final String label;

    CertificationStatus(String label) {
        this.label = label;
    }

    public String getCode() {
        return name();
    }

    public String getLabel() {
        return label;
    }
}
