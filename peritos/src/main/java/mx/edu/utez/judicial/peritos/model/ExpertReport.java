package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ExpertReport {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final Long id;
    private final long requestId;
    private final long expertId;
    private final String methodology;
    private final String answers;
    private final String conclusion;
    private final boolean draft;
    private final LocalDateTime issuedAt;
    private final LocalDateTime updatedAt;
    private final List<ReportEvidence> evidence;
    private final ReportDelivery delivery;

    public ExpertReport(Long id, long requestId, long expertId, String methodology, String answers, String conclusion,
                        boolean draft, LocalDateTime issuedAt, LocalDateTime updatedAt, List<ReportEvidence> evidence,
                        ReportDelivery delivery) {
        this.id = id;
        this.requestId = requestId;
        this.expertId = expertId;
        this.methodology = methodology;
        this.answers = answers;
        this.conclusion = conclusion;
        this.draft = draft;
        this.issuedAt = issuedAt;
        this.updatedAt = updatedAt;
        this.evidence = evidence == null ? List.of() : List.copyOf(evidence);
        this.delivery = delivery == null ? ReportDelivery.notGenerated() : delivery;
    }

    public static ExpertReport draft(long requestId, long expertId, String methodology, String answers,
                                     String conclusion) {
        return new ExpertReport(null, requestId, expertId, methodology, answers, conclusion, true, null,
            LocalDateTime.now(), List.of(), ReportDelivery.notGenerated());
    }

    public ExpertReport issued(LocalDateTime at) {
        return new ExpertReport(id, requestId, expertId, methodology, answers, conclusion, false, at, at, evidence,
            ReportDelivery.pending());
    }

    /** The same issued report once Audiencias confirmed it has it. */
    public ExpertReport delivered(String receipt, LocalDateTime at) {
        return new ExpertReport(id, requestId, expertId, methodology, answers, conclusion, draft, issuedAt, updatedAt,
            evidence, new ReportDelivery(DeliveryStatus.DELIVERED, delivery.attempts() + 1, receipt, at));
    }

    public ExpertReport withContent(String newMethodology, String newAnswers, String newConclusion) {
        return new ExpertReport(id, requestId, expertId, newMethodology, newAnswers, newConclusion, draft,
            issuedAt, LocalDateTime.now(), evidence, delivery);
    }

    public ExpertReport withSaved(Long newId, List<ReportEvidence> added) {
        List<ReportEvidence> all = new ArrayList<>(evidence);
        all.addAll(added);
        return new ExpertReport(newId, requestId, expertId, methodology, answers, conclusion, draft, issuedAt,
            updatedAt, all, delivery);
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

    public String getMethodology() {
        return methodology;
    }

    public String getAnswers() {
        return answers;
    }

    public String getConclusion() {
        return conclusion;
    }

    public boolean isDraft() {
        return draft;
    }

    public boolean isLocked() {
        return !draft;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public String getIssuedDateText() {
        return issuedAt == null ? "" : issuedAt.format(DATE);
    }

    public String getIssuedTimeText() {
        return issuedAt == null ? "" : issuedAt.format(TIME);
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<ReportEvidence> getEvidence() {
        return evidence;
    }

    public ReportDelivery getDelivery() {
        return delivery;
    }
}
