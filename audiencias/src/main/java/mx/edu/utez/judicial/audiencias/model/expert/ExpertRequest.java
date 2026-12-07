package mx.edu.utez.judicial.audiencias.model.expert;

import java.time.LocalDateTime;

/**
 * An expert request (peritaje) of a case, as Audiencias keeps it. It is saved before it goes to Peritos, so a
 * request survives when Peritos is down; the idempotency key lets a retry never create two requests there.
 *
 * <p>Status is NOT_SENT until Peritos takes it (or SEND_ERROR after a failed try); after that it is the status
 * Peritos reports (RECEIVED, PENDING, ASSIGNED, IN_PROGRESS, CONCLUDED, ...).
 */
public record ExpertRequest(Integer id, int caseId, String caseNumber, String matter, String idempotencyKey,
                            String specialty, String justification, String requestedBy, LocalDateTime createdAt,
                            String folio, String status, String statusLabel, String lastError,
                            ExpertReport report, boolean reportConfirmed) {

    public static final String NOT_SENT = "NOT_SENT";
    public static final String SEND_ERROR = "SEND_ERROR";

    public boolean isSent() {
        return folio != null;
    }

    public boolean hasReport() {
        return report != null;
    }

    /** The report Peritos sent back once the expert issued it. */
    public record ExpertReport(LocalDateTime issuedAt, String methodology, String answers, String conclusion) {
    }
}
