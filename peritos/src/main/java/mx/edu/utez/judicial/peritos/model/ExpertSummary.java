package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDate;
import java.util.List;

public class ExpertSummary {

    public static final int EXPIRING_DAYS = 30;

    private final int total;
    private final int active;
    private final int inactive;
    private final int certificationExpiring;

    public ExpertSummary(int total, int active, int inactive, int certificationExpiring) {
        this.total = total;
        this.active = active;
        this.inactive = inactive;
        this.certificationExpiring = certificationExpiring;
    }

    public static ExpertSummary of(List<Expert> experts, LocalDate today) {
        int active = (int) experts.stream().filter(Expert::isActive).count();
        int expiring = (int) experts.stream()
            .filter(Expert::isActive)
            .filter(expert -> expert.getCertificationExpiry() != null)
            .filter(expert -> !expert.getCertificationExpiry().isBefore(today)
                && !expert.getCertificationExpiry().isAfter(today.plusDays(EXPIRING_DAYS)))
            .count();
        return new ExpertSummary(experts.size(), active, experts.size() - active, expiring);
    }

    public int getTotal() {
        return total;
    }

    public int getActive() {
        return active;
    }

    public int getInactive() {
        return inactive;
    }

    public int getCertificationExpiring() {
        return certificationExpiring;
    }
}
