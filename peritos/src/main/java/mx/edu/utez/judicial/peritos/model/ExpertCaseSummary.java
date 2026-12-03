package mx.edu.utez.judicial.peritos.model;

import java.util.List;

public record ExpertCaseSummary(int total, int inProgress, int delivered) {

    public static ExpertCaseSummary of(List<ExpertCase> cases) {
        int delivered = (int) cases.stream().filter(ExpertCase::isDelivered).count();
        return new ExpertCaseSummary(cases.size(), cases.size() - delivered, delivered);
    }

    public int getTotal() {
        return total;
    }

    public int getInProgress() {
        return inProgress;
    }

    public int getDelivered() {
        return delivered;
    }
}
