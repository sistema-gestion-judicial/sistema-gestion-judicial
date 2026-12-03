package mx.edu.utez.judicial.peritos.model;

public enum RequestStatus {
    RECEIVED("Recibida", false),
    RETURNED("Devuelta", false),
    PENDING("Pendiente", false),
    ASSIGNED("Asignada", true),
    IN_PROGRESS("En proceso", true),
    CONCLUDED("Concluida", false),
    CANCELLED("Cancelada", false);

    private final String label;
    private final boolean activeCase;

    RequestStatus(String label, boolean activeCase) {
        this.label = label;
        this.activeCase = activeCase;
    }

    public String getCode() {
        return name();
    }

    public String getLabel() {
        return label;
    }

    public boolean isActiveCase() {
        return activeCase;
    }

    public String getBadgeClass() {
        return switch (this) {
            case ASSIGNED, IN_PROGRESS -> "status-admissible";
            case CONCLUDED -> "is-neutral";
            case CANCELLED -> "status-inadmissible";
            default -> "status-pending";
        };
    }

    public boolean isAssignable() {
        return this == RECEIVED || this == PENDING || this == RETURNED || this == ASSIGNED;
    }

    public static String labelOf(String code) {
        for (RequestStatus status : values()) {
            if (status.name().equals(code)) {
                return status.label;
            }
        }
        return code;
    }
}
