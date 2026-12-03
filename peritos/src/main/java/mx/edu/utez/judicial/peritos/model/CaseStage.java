package mx.edu.utez.judicial.peritos.model;

public enum CaseStage {
    IN_PROGRESS("En elaboración", "is-assigned"),
    DELIVERED("Entregado", "is-resolved");

    private final String label;
    private final String badgeClass;

    CaseStage(String label, String badgeClass) {
        this.label = label;
        this.badgeClass = badgeClass;
    }

    public static CaseStage of(RequestStatus status) {
        return status == RequestStatus.CONCLUDED ? DELIVERED : IN_PROGRESS;
    }

    public String getCode() {
        return name();
    }

    public String getLabel() {
        return label;
    }

    public String getBadgeClass() {
        return badgeClass;
    }
}
