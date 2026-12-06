package mx.edu.utez.judicial.tocas.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * What happened to the case file before it reached Tocas, read from the other systems:
 * the case file from Oficialía (GET /api/v1/case-files/{number}) and its first instance
 * hearings from Audiencias (GET /api/v1/hearings?caseFileNumber=).
 */
public class FirstInstanceHistory {
    /** OK, NOT_LINKED (no DE-AAAA-JJ-NNNNN number), NOT_CONFIGURED, NOT_FOUND or UNAVAILABLE. */
    private String status;
    /** Same values, for the Audiencias part. */
    private String hearingsStatus;

    private String caseFileNumber;
    private String courtName;
    private String subjectMatter;
    private LocalDate receivedDate;
    private LocalDateTime admittedAt;
    private String hearingDesk;
    private String plaintiff;
    private String defendant;
    private String legalRepresentative;
    private Integer annexCount;
    private LocalDateTime firstInstanceResolvedAt;
    private LocalDateTime secondInstanceAt;
    private String chamberName;
    private final List<Item> hearings = new ArrayList<>();

    /** One first instance hearing (Audiencias). */
    public static class Item {
        private LocalDateTime scheduledAt;
        private String status;
        private String courtroom;
        private String deskName;

        public LocalDateTime getScheduledAt() { return scheduledAt; }
        public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getCourtroom() { return courtroom; }
        public void setCourtroom(String courtroom) { this.courtroom = courtroom; }
        public String getDeskName() { return deskName; }
        public void setDeskName(String deskName) { this.deskName = deskName; }

        public String getStatusLabel() {
            return switch (status == null ? "" : status) {
                case "COMPLETED" -> "Concluida";
                case "IN_PROGRESS" -> "En curso";
                default -> "Pendiente";
            };
        }
    }

    public boolean isOk() { return "OK".equals(status); }
    public boolean isHearingsOk() { return "OK".equals(hearingsStatus); }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getHearingsStatus() { return hearingsStatus; }
    public void setHearingsStatus(String hearingsStatus) { this.hearingsStatus = hearingsStatus; }
    public String getCaseFileNumber() { return caseFileNumber; }
    public void setCaseFileNumber(String caseFileNumber) { this.caseFileNumber = caseFileNumber; }
    public String getCourtName() { return courtName; }
    public void setCourtName(String courtName) { this.courtName = courtName; }
    public String getSubjectMatter() { return subjectMatter; }
    public void setSubjectMatter(String subjectMatter) { this.subjectMatter = subjectMatter; }
    public LocalDate getReceivedDate() { return receivedDate; }
    public void setReceivedDate(LocalDate receivedDate) { this.receivedDate = receivedDate; }
    public LocalDateTime getAdmittedAt() { return admittedAt; }
    public void setAdmittedAt(LocalDateTime admittedAt) { this.admittedAt = admittedAt; }
    public String getHearingDesk() { return hearingDesk; }
    public void setHearingDesk(String hearingDesk) { this.hearingDesk = hearingDesk; }
    public String getPlaintiff() { return plaintiff; }
    public void setPlaintiff(String plaintiff) { this.plaintiff = plaintiff; }
    public String getDefendant() { return defendant; }
    public void setDefendant(String defendant) { this.defendant = defendant; }
    public String getLegalRepresentative() { return legalRepresentative; }
    public void setLegalRepresentative(String legalRepresentative) { this.legalRepresentative = legalRepresentative; }
    public Integer getAnnexCount() { return annexCount; }
    public void setAnnexCount(Integer annexCount) { this.annexCount = annexCount; }
    public LocalDateTime getFirstInstanceResolvedAt() { return firstInstanceResolvedAt; }
    public void setFirstInstanceResolvedAt(LocalDateTime firstInstanceResolvedAt) { this.firstInstanceResolvedAt = firstInstanceResolvedAt; }
    public LocalDateTime getSecondInstanceAt() { return secondInstanceAt; }
    public void setSecondInstanceAt(LocalDateTime secondInstanceAt) { this.secondInstanceAt = secondInstanceAt; }
    public String getChamberName() { return chamberName; }
    public void setChamberName(String chamberName) { this.chamberName = chamberName; }
    public List<Item> getHearings() { return hearings; }
}
