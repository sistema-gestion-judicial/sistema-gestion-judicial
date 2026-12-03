package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;

public record ReportDelivery(DeliveryStatus status, int attempts, String receipt, LocalDateTime deliveredAt) {

    public static ReportDelivery notGenerated() {
        return new ReportDelivery(DeliveryStatus.NOT_GENERATED, 0, null, null);
    }

    public static ReportDelivery pending() {
        return new ReportDelivery(DeliveryStatus.PENDING_DELIVERY, 0, null, null);
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }
}
