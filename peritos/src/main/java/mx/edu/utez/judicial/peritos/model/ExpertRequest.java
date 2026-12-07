package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ExpertRequest {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] MONTHS = {"ENE", "FEB", "MAR", "ABR", "MAY", "JUN", "JUL", "AGO", "SEP", "OCT",
        "NOV", "DIC"};

    private final Long id;
    private final String folio;
    private final String sourceRequestId;
    private final String idempotencyKey;
    private final String caseFileNumber;
    private final Subject subject;
    private final String specialty;
    private final String justification;
    private final RequestStatus status;
    private final Long expertId;
    private final LocalDateTime nextHearingAt;
    private final String returnReason;
    private final LocalDateTime receivedAt;
    private final List<RequestAnnex> annexes;

    public ExpertRequest(Long id, String folio, String sourceRequestId, String idempotencyKey,
                         String caseFileNumber, Subject subject, String specialty, String justification,
                         RequestStatus status, Long expertId, LocalDateTime nextHearingAt, String returnReason,
                         LocalDateTime receivedAt, List<RequestAnnex> annexes) {
        this.id = id;
        this.folio = folio;
        this.sourceRequestId = sourceRequestId;
        this.idempotencyKey = idempotencyKey;
        this.caseFileNumber = caseFileNumber;
        this.subject = subject;
        this.specialty = specialty;
        this.justification = justification;
        this.status = status;
        this.expertId = expertId;
        this.nextHearingAt = nextHearingAt;
        this.returnReason = returnReason;
        this.receivedAt = receivedAt;
        this.annexes = annexes == null ? List.of() : List.copyOf(annexes);
    }

    public ExpertRequest withSaved(Long newId, String newFolio, List<RequestAnnex> newAnnexes) {
        return new ExpertRequest(newId, newFolio, sourceRequestId, idempotencyKey, caseFileNumber, subject,
            specialty, justification, status, expertId, nextHearingAt, returnReason, receivedAt, newAnnexes);
    }

    public ExpertRequest withAssignment(RequestStatus newStatus, Long newExpertId) {
        return new ExpertRequest(id, folio, sourceRequestId, idempotencyKey, caseFileNumber, subject, specialty,
            justification, newStatus, newExpertId, nextHearingAt, returnReason, receivedAt, annexes);
    }

    public Long getId() {
        return id;
    }

    public String getFolio() {
        return folio;
    }

    public String getSourceRequestId() {
        return sourceRequestId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getCaseFileNumber() {
        return caseFileNumber;
    }

    public Subject getSubject() {
        return subject;
    }

    public String getSpecialty() {
        return specialty;
    }

    public String getJustification() {
        return justification;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public Long getExpertId() {
        return expertId;
    }

    public boolean isAssigned() {
        return expertId != null;
    }

    public LocalDateTime getNextHearingAt() {
        return nextHearingAt;
    }

    public String getNextHearingText() {
        return nextHearingAt == null ? null : nextHearingAt.format(DATE_TIME);
    }

    public String getNextHearingDateText() {
        return nextHearingAt == null ? null : nextHearingAt.format(DATE);
    }

    public String getNextHearingDay() {
        return nextHearingAt == null ? null : String.valueOf(nextHearingAt.getDayOfMonth());
    }

    public String getNextHearingMonth() {
        return nextHearingAt == null ? null : MONTHS[nextHearingAt.getMonthValue() - 1];
    }

    public String getNextHearingTime() {
        return nextHearingAt == null ? null : nextHearingAt.format(TIME);
    }

    public String getReturnReason() {
        return returnReason;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public String getReceivedDateText() {
        return receivedAt.format(DATE);
    }

    public String getReceivedAtText() {
        return receivedAt.format(DATE_TIME);
    }

    public List<RequestAnnex> getAnnexes() {
        return annexes;
    }
}
