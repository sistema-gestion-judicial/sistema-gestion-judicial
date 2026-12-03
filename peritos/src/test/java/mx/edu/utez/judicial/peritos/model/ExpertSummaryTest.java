package mx.edu.utez.judicial.peritos.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExpertSummaryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    @Test
    void countsActiveExpertsWhoseCertificationExpiresWithinThirtyDays() {
        List<Expert> experts = List.of(
            expert(1, TODAY, true),
            expert(2, TODAY.plusDays(30), true),
            expert(3, TODAY.plusDays(31), true),
            expert(4, TODAY.minusDays(1), true),
            expert(5, TODAY.plusDays(10), false),
            expert(6, null, true));

        ExpertSummary summary = ExpertSummary.of(experts, TODAY);

        assertEquals(6, summary.getTotal());
        assertEquals(5, summary.getActive());
        assertEquals(1, summary.getInactive());
        assertEquals(2, summary.getCertificationExpiring());
    }

    @Test
    void theCertificationStateFollowsTheDateOfTheDay() {
        Expert expert = expert(1, TODAY, true);

        assertEquals(CertificationStatus.VALID, expert.certificationStatusOn(TODAY));
        assertEquals(CertificationStatus.EXPIRED, expert.certificationStatusOn(TODAY.plusDays(1)));
        assertNull(expert(2, null, true).certificationStatusOn(TODAY));
    }

    private static Expert expert(long id, LocalDate expiry, boolean active) {
        return new Expert(id, "Ana", "Lopez", id + "@peritos.mx", null, String.valueOf(id), "Arquitectura",
            List.of(Subject.CIV), CertificationStatus.VALID, expiry, active);
    }
}
