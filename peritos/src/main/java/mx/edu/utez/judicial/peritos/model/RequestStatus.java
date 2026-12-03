package mx.edu.utez.judicial.peritos.model;

public enum RequestStatus {
    RECEIVED("Recibida", false),
    RETURNED("Devuelta", false),
    PENDING("Pendiente", false),
    ASSIGNED("Asignada", true),
    IN_PROGRESS("En proceso", true),
    CONCLUDED("Resuelta", false),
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
            case RECEIVED, PENDING, RETURNED -> "is-received";
            case ASSIGNED -> "is-assigned";
            case IN_PROGRESS -> "is-in-progress";
            case CONCLUDED -> "is-resolved";
            case CANCELLED -> "is-neutral";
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
