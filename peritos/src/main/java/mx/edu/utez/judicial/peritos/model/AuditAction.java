package mx.edu.utez.judicial.peritos.model;

public enum AuditAction {
    EXPERT_REGISTERED("Registró al perito"),
    EXPERT_UPDATED("Editó los datos del perito"),
    DOCUMENT_UPLOADED("Subió un documento del perito"),
    EXPERT_DEACTIVATED("Desactivó al perito"),
    EXPERT_ACTIVATED("Activó al perito"),
    EXPERT_PASSWORD_ISSUED("Generó una contraseña temporal para el perito"),
    REQUEST_RECEIVED("Recibió la solicitud de peritaje"),
    REQUEST_PENDING("Dejó la solicitud pendiente de asignación"),
    REQUEST_AUTO_ASSIGNED("Asignó al perito automáticamente"),
    REQUEST_ASSIGNED("Asignó al perito"),
    REQUEST_REASSIGNED("Reasignó al perito"),
    REQUEST_NOTIFIED("Notificó al perito asignado"),
    REPORT_DRAFT_SAVED("Guardó el borrador del dictamen"),
    REPORT_ISSUED("Envió el dictamen"),
    REPORT_DELIVERED("Audiencias recibió el dictamen");

    private final String label;

    AuditAction(String label) {
        this.label = label;
    }

    public String getCode() {
        return name();
    }

    public String getLabel() {
        return label;
    }

    public static String labelOf(String code) {
        for (AuditAction action : values()) {
            if (action.name().equals(code)) {
                return action.label;
            }
        }
        return code;
    }
}
