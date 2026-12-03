package mx.edu.utez.judicial.peritos.model;

public enum DeliveryStatus {
    NOT_GENERATED("No generada"),
    PENDING_DELIVERY("Pendiente de entrega"),
    SENDING("Enviando"),
    DELIVERED("Entregada"),
    RETRY_ERROR("Error, se reintentará");

    private final String label;

    DeliveryStatus(String label) {
        this.label = label;
    }

    public String getCode() {
        return name();
    }

    public String getLabel() {
        return label;
    }
}
