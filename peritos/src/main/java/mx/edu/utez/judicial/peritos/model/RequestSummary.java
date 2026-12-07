package mx.edu.utez.judicial.peritos.model;

import java.util.List;

public class RequestSummary {

    private final int total;
    private final int unassigned;
    private final int assigned;
    private final int inProgress;
    private final int concluded;

    public RequestSummary(int total, int unassigned, int assigned, int inProgress, int concluded) {
        this.total = total;
        this.unassigned = unassigned;
        this.assigned = assigned;
        this.inProgress = inProgress;
        this.concluded = concluded;
    }

    public static RequestSummary of(List<ExpertRequest> requests) {
        return new RequestSummary(requests.size(),
            count(requests, RequestStatus.RECEIVED) + count(requests, RequestStatus.PENDING)
                + count(requests, RequestStatus.RETURNED),
            count(requests, RequestStatus.ASSIGNED), count(requests, RequestStatus.IN_PROGRESS),
            count(requests, RequestStatus.CONCLUDED));
    }

    private static int count(List<ExpertRequest> requests, RequestStatus status) {
        return (int) requests.stream().filter(request -> request.getStatus() == status).count();
    }

    public int getTotal() {
        return total;
    }

    public int getUnassigned() {
        return unassigned;
    }

    public int getAssigned() {
        return assigned;
    }

    public int getInProgress() {
        return inProgress;
    }

    public int getConcluded() {
        return concluded;
    }
}
