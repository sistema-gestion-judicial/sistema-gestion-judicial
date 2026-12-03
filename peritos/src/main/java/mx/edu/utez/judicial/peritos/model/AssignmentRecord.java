package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AssignmentRecord {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Long id;
    private final long requestId;
    private final long expertId;
    private final AssignmentType type;
    private final String reason;
    private final LocalDateTime assignedAt;

    public AssignmentRecord(Long id, long requestId, long expertId, AssignmentType type, String reason,
                            LocalDateTime assignedAt) {
        this.id = id;
        this.requestId = requestId;
        this.expertId = expertId;
        this.type = type;
        this.reason = reason;
        this.assignedAt = assignedAt;
    }

    public AssignmentRecord withId(Long newId) {
        return new AssignmentRecord(newId, requestId, expertId, type, reason, assignedAt);
    }

    public Long getId() {
        return id;
    }

    public long getRequestId() {
        return requestId;
    }

    public long getExpertId() {
        return expertId;
    }

    public AssignmentType getType() {
        return type;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public String getAssignedDateText() {
        return assignedAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public String getAssignedAtText() {
        return assignedAt.format(DATE_TIME);
    }
}
