package mx.edu.utez.judicial.peritos.client;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** A hearing of a case file as Audiencias shares it (GET /api/v1/hearings); the date is null until scheduled. */
public final class AudienciasHearing {

    private static final DateTimeFormatter TEXT =
        DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, HH:mm", Locale.forLanguageTag("es-MX"));

    private final LocalDateTime scheduledAt;
    private final String status;
    private final String courtroom;
    private final String deskName;

    public AudienciasHearing(LocalDateTime scheduledAt, String status, String courtroom, String deskName) {
        this.scheduledAt = scheduledAt;
        this.status = status;
        this.courtroom = courtroom;
        this.deskName = deskName;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public String getScheduledText() {
        return scheduledAt == null ? "Sin fecha todavía" : scheduledAt.format(TEXT);
    }

    public String getStatusLabel() {
        return switch (status == null ? "" : status) {
            case "PENDING" -> "Programada";
            case "IN_PROGRESS" -> "En curso";
            case "COMPLETED" -> "Celebrada";
            default -> status;
        };
    }

    public String getCourtroom() {
        return courtroom;
    }

    public String getDeskName() {
        return deskName;
    }
}
