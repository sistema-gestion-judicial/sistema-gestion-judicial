package mx.edu.utez.judicial.oficialia.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import mx.edu.utez.judicial.oficialia.dao.InMemoryDemandRequestDao;
import org.junit.jupiter.api.Test;

class DemandRequestFilterTest {

    private final List<DemandRequest> samples = InMemoryDemandRequestDao.sampleRequests();

    private DemandRequest sample(String folio) {
        return samples.stream().filter(request -> request.getFolio().equals(folio)).findFirst().orElseThrow();
    }

    @Test
    void anEmptyFilterLetsEveryRequestThrough() {
        DemandRequestFilter filter = new DemandRequestFilter();

        assertTrue(samples.stream().allMatch(filter::matches));
        assertFalse(filter.isFiltered());
    }

    @Test
    void findsAPartOfTheFolio() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setFolio(" 00127 ");

        assertTrue(filter.matches(sample("OF-2026-12-00127")));
        assertFalse(filter.matches(sample("OF-2026-12-00126")));
        assertTrue(filter.isFiltered());
    }

    @Test
    void findsThePlaintiffByNameWithoutAccentsOrCase() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setPlaintiff("grupo avila");

        assertTrue(filter.matches(sample("OF-2026-12-00125")));
        assertFalse(filter.matches(sample("OF-2026-12-00127")));
    }

    @Test
    void findsThePlaintiffByRfcOrCurp() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setPlaintiff("toaa900512");

        assertTrue(filter.matches(sample("OF-2026-12-00127")));
    }

    @Test
    void findsTheDefendantOnlyInTheDefendant() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setDefendant("MSU010203KL9");

        assertTrue(filter.matches(sample("OF-2026-12-00126")));

        filter.setDefendant("Ana Torres");
        assertFalse(filter.matches(sample("OF-2026-12-00127")));
    }

    @Test
    void anAnonymousOrUnknownPartyNeverMatchesAPartyFilter() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setPlaintiff("anónimo");

        assertFalse(filter.matches(sample("OF-2026-12-00126")));
    }

    @Test
    void filtersByMatterIgnoringCase() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setMatter("familiar");

        assertTrue(filter.matches(sample("OF-2026-12-00127")));
        assertFalse(filter.matches(sample("OF-2026-12-00126")));
    }

    @Test
    void filtersByStatusAndIgnoresAnUnknownOne() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setStatus("ADMISSIBLE");

        assertTrue(filter.matches(sample("OF-2026-12-00124")));
        assertFalse(filter.matches(sample("OF-2026-12-00127")));

        filter.setStatus("OTRO");
        assertTrue(filter.matches(sample("OF-2026-12-00127")));
        assertFalse(filter.isFiltered());
    }

    @Test
    void keepsTheRequestsReceivedWithinTheRangeIncludingBothDays() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setReceivedFrom("2026-10-23");
        filter.setReceivedTo("2026-10-23");

        assertTrue(filter.validate().isEmpty());
        assertTrue(filter.matches(sample("OF-2026-12-00125")));
        assertFalse(filter.matches(sample("OF-2026-12-00127")));
        assertFalse(filter.matches(sample("OF-2026-12-00123")));
    }

    @Test
    void eitherEndOfTheRangeCanBeLeftOpen() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setReceivedFrom("2026-10-26");

        assertTrue(filter.matches(sample("OF-2026-12-00127")));
        assertFalse(filter.matches(sample("OF-2026-12-00125")));
    }

    @Test
    void marksAnInvalidDateAndARangeBackwards() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setReceivedFrom("26/10/2026");
        assertEquals("Escriba una fecha válida.", filter.validate().get("receivedFrom"));

        filter.setReceivedFrom("2026-10-26");
        filter.setReceivedTo("2026-10-20");
        assertEquals("La fecha final no puede ser anterior a la inicial.", filter.validate().get("receivedTo"));
    }
}
