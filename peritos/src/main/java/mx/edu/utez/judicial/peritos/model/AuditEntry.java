package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import mx.edu.utez.judicial.peritos.util.CurrentActor;

public class AuditEntry {

    public static final String ENTITY_EXPERT = "EXPERT";
    public static final String ENTITY_EXPERT_REQUEST = "EXPERT_REQUEST";
    public static final String ACTOR_USER = "USER";
    public static final String ACTOR_SYSTEM = "SYSTEM";
    public static final String ACTOR_API_CLIENT = "API_CLIENT";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final Long id;
    private final LocalDateTime occurredAt;
    private final String actorType;
    private final String actorName;
    private final String action;
    private final String entityType;
    private final String entityId;
    private final String entityLabel;
    private final String folio;
    private final String status;
    private final String reason;

    public AuditEntry(Long id, LocalDateTime occurredAt, String actorType, String actorName, String action,
                      String entityType, String entityId, String entityLabel, String folio, String status,
                      String reason) {
        this.id = id;
        this.occurredAt = occurredAt;
        this.actorType = actorType;
        this.actorName = actorName;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.entityLabel = entityLabel;
        this.folio = folio;
        this.status = status;
        this.reason = reason;
    }

    public static AuditEntry ofExpert(AuditAction action, Expert expert, String reason) {
        return new AuditEntry(null, LocalDateTime.now(), ACTOR_USER, CurrentActor.name(), action.name(),
            ENTITY_EXPERT, String.valueOf(expert.getId()), expert.getFullName(), null,
            expert.isActive() ? "ACTIVE" : "INACTIVE", reason);
    }

    public static AuditEntry ofRequest(AuditAction action, ExpertRequest request, String actorType,
                                       String actorName, String reason) {
        return new AuditEntry(null, LocalDateTime.now(), actorType, actorName, action.name(), ENTITY_EXPERT_REQUEST,
            String.valueOf(request.getId()), request.getCaseFileNumber(), request.getFolio(),
            request.getStatus().name(), reason);
    }

    public AuditEntry withId(Long newId) {
        return new AuditEntry(newId, occurredAt, actorType, actorName, action, entityType, entityId, entityLabel,
            folio, status, reason);
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public String getDateText() {
        return occurredAt.format(DATE);
    }

    public String getTimeText() {
        return occurredAt.format(TIME);
    }

    public String getActorType() {
        return actorType;
    }

    public String getActorName() {
        return actorName;
    }

    public String getAction() {
        return action;
    }

    public String getActionLabel() {
        return AuditAction.labelOf(action);
    }

    public String getEntityType() {
        return entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public String getEntityLabel() {
        return entityLabel;
    }

    public String getFolio() {
        return folio;
    }

    public String getStatus() {
        return status;
    }

    public String getStatusLabel() {
        if ("ACTIVE".equals(status)) {
            return "Activo";
        }
        if ("INACTIVE".equals(status)) {
            return "Inactivo";
        }
        return RequestStatus.labelOf(status);
    }

    public String getReason() {
        return reason;
    }
}
