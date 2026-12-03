package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public record ExpertCase(ExpertRequest request, LocalDateTime assignedAt) {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ExpertRequest getRequest() {
        return request;
    }

    public CaseStage getStage() {
        return CaseStage.of(request.getStatus());
    }

    public boolean isDelivered() {
        return getStage() == CaseStage.DELIVERED;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public String getAssignedDateText() {
        return assignedAt == null ? "" : assignedAt.format(DATE);
    }
}
