package mx.edu.utez.judicial.oficialia.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import mx.edu.utez.judicial.oficialia.dao.InMemoryDemandRequestDao;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.exception.NotFoundException;
import mx.edu.utez.judicial.oficialia.model.DemandRequest;
import mx.edu.utez.judicial.oficialia.model.DemandRequestFilter;
import mx.edu.utez.judicial.oficialia.model.Party;
import mx.edu.utez.judicial.oficialia.model.PartyRole;
import mx.edu.utez.judicial.oficialia.model.ResultPage;
import org.junit.jupiter.api.Test;

class DemandRequestServiceTest {

    private static final String CUAUTLA = "Juzgado de Cuautla";

    private final DemandRequestService service = new DemandRequestService(new InMemoryDemandRequestDao(List.of(
            request("OF-2026-12-00002", CUAUTLA, "Ana Torres"),
            request("OF-2026-12-00001", CUAUTLA, "Rosa León"),
            request("OF-2026-07-00009", "Juzgado de Jojutla", "Teresa Ortiz"))));

    @Test
    void listsOnlyTheRequestsOfTheUsersCourt() {
        ResultPage<DemandRequest> result = service.search(CUAUTLA, new DemandRequestFilter(), 1);

        assertEquals(List.of("OF-2026-12-00002", "OF-2026-12-00001"),
                result.getItems().stream().map(DemandRequest::getFolio).toList());
        assertEquals(2, result.getTotalItems());
    }

    @Test
    void filtersByPartyNameAndStatus() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setPlaintiff("rosa");
        filter.setStatus("PENDING");
        assertEquals(1, service.search(CUAUTLA, filter, 1).getTotalItems());

        filter.setStatus("ADMISSIBLE");
        assertTrue(service.search(CUAUTLA, filter, 1).getItems().isEmpty());
    }

    @Test
    void searchesOnlyInTheUsersCourtWithTheFilter() {
        DemandRequestFilter filter = new DemandRequestFilter();
        filter.setPlaintiff("teresa");
        assertEquals(0, service.search(CUAUTLA, filter, 1).getTotalItems());

        filter.setPlaintiff("rosa");
        assertEquals(List.of("OF-2026-12-00001"),
                service.search(CUAUTLA, filter, 1).getItems().stream().map(DemandRequest::getFolio).toList());
    }

    @Test
    void showsTenRequestsPerPageNewestFirst() {
        List<DemandRequest> many = new ArrayList<>();
        for (int number = 1; number <= 23; number++) {
            many.add(request(String.format("OF-2026-12-%05d", number), CUAUTLA, "Parte " + number));
        }
        DemandRequestService paged = new DemandRequestService(new InMemoryDemandRequestDao(many));

        ResultPage<DemandRequest> third = paged.search(CUAUTLA, new DemandRequestFilter(), 3);

        assertEquals(23, third.getTotalItems());
        assertEquals(3, third.getTotalPages());
        assertEquals(List.of("OF-2026-12-00003", "OF-2026-12-00002", "OF-2026-12-00001"),
                third.getItems().stream().map(DemandRequest::getFolio).toList());
        assertEquals("OF-2026-12-00023", paged.search(CUAUTLA, new DemandRequestFilter(), 1).getItems().get(0).getFolio());
    }

    @Test
    void deniesTheDetailOfAnotherCourt() {
        assertThrows(AccessDeniedException.class, () -> service.getForCourt("OF-2026-07-00009", CUAUTLA));
    }

    @Test
    void reportsAnUnknownFolio() {
        assertThrows(NotFoundException.class, () -> service.getForCourt("OF-2026-12-999999", CUAUTLA));
    }

    private static DemandRequest request(String folio, String court, String plaintiff) {
        return new DemandRequest(folio, LocalDate.parse("2026-10-20"), court, "12", "Civil",
                new Party(PartyRole.PLAINTIFF, plaintiff, "Persona física", "TOAA900512KL3", null, null),
                Party.unidentified(PartyRole.DEFENDANT), null, "Laura Méndez", List.of(), null);
    }
}
