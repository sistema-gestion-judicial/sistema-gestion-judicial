package mx.edu.utez.judicial.peritos.model;

public class CaseFileSummary {

    private final int total;
    private final int inProgress;
    private final int unassigned;
    private final int concluded;
    private final int upcomingHearings;

    public CaseFileSummary(int total, int inProgress, int unassigned, int concluded, int upcomingHearings) {
        this.total = total;
        this.inProgress = inProgress;
        this.unassigned = unassigned;
        this.concluded = concluded;
        this.upcomingHearings = upcomingHearings;
    }

    public int getTotal() {
        return total;
    }

    public int getInProgress() {
        return inProgress;
    }

    public int getUnassigned() {
        return unassigned;
    }

    public int getConcluded() {
        return concluded;
    }

    public int getUpcomingHearings() {
        return upcomingHearings;
    }
}
