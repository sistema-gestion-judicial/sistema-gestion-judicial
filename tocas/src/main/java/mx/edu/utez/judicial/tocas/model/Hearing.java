package mx.edu.utez.judicial.tocas.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Hearing {
    private int id;
    private int appealId;
    private int judgeId;
    private LocalDate date;
    private LocalTime time;
    private String type;
    private String status;
    private String judgeName;
    private String roomName;
    private boolean autoAssigned;
    private Appeal appeal;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private final List<HearingEntry> entries = new CopyOnWriteArrayList<>();

    public Hearing() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getAppealId() { return appealId; }
    public void setAppealId(int appealId) { this.appealId = appealId; }
    public int getJudgeId() { return judgeId; }
    public void setJudgeId(int judgeId) { this.judgeId = judgeId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) { this.time = time; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getJudgeName() { return judgeName; }
    public void setJudgeName(String judgeName) { this.judgeName = judgeName; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public boolean isAutoAssigned() { return autoAssigned; }
    public void setAutoAssigned(boolean autoAssigned) { this.autoAssigned = autoAssigned; }
    public Appeal getAppeal() { return appeal; }
    public void setAppeal(Appeal appeal) { this.appeal = appeal; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }
    public List<HearingEntry> getEntries() { return entries; }

    /** Upcoming hearing that already has annotations. */
    public boolean isInProgress() { return "UPCOMING".equals(status) && !entries.isEmpty(); }
    /** Still pending although its date already passed: it stays open until the magistrate concludes or reschedules it. */
    public boolean isOverdue() { return "UPCOMING".equals(status) && date != null && date.isBefore(mx.edu.utez.judicial.tocas.service.AppClock.today()); }
    public String getStatusLabel() { return isDone() ? "Concluida" : isInProgress() ? "En curso" : isOverdue() ? "Atrasada" : "Próxima"; }

    public boolean isUpcoming() { return "UPCOMING".equals(status); }
    /** Scheduled for a later day: nothing can be recorded yet (the record opens on its day). */
    public boolean isBeforeItsDay() { return date != null && date.isAfter(mx.edu.utez.judicial.tocas.service.AppClock.today()); }
    public boolean isDone() { return "DONE".equals(status); }
}
