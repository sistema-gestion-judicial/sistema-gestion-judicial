package mx.edu.utez.judicial.oficialia.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import mx.edu.utez.judicial.oficialia.dao.InMemoryDemandRequestDao;
import mx.edu.utez.judicial.oficialia.dao.InMemoryUserDao;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.model.ClerkWorkload;
import mx.edu.utez.judicial.oficialia.model.DemandRequest;
import mx.edu.utez.judicial.oficialia.model.Party;
import mx.edu.utez.judicial.oficialia.model.PartyRole;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.model.UserRole;
import mx.edu.utez.judicial.oficialia.model.UserSummary;
import org.junit.jupiter.api.Test;

class WorkloadServiceTest {

    private static final String CUAUTLA = "Juzgado de Cuautla";
    private static final User ADMIN = new User("admin@utez.edu.mx", "Rosa Admin", UserRole.COURT_ADMIN, CUAUTLA);

    private final InMemoryUserDao users = new InMemoryUserDao(List.of()) {
        @Override
        public List<UserSummary> findByCourt(String courtName) {
            return List.of(
                new UserSummary("Laura Méndez", "lmendez@utez.edu.mx", null, UserRole.CLERK, true),
                new UserSummary("Pedro Ruiz", "pruiz@utez.edu.mx", null, UserRole.CLERK, true),
                new UserSummary("Rosa Admin", "admin@utez.edu.mx", null, UserRole.COURT_ADMIN, true));
        }
    };

    @Test
    void countsWhatEachClerkRegisteredAndRuledInTheCourt() {
        DemandRequest admitted = request("OF-2026-12-00001", CUAUTLA, "Laura Méndez");
        admitted.recordAdmissible("DE-2026-12-00001", "Mesa 1", "Laura Méndez", LocalDateTime.now());
        DemandRequest rejected = request("OF-2026-12-00002", CUAUTLA, "Laura Méndez");
        rejected.recordInadmissible("Duplicada", "Pedro Ruiz", LocalDateTime.now());
        DemandRequest pending = request("OF-2026-12-00003", CUAUTLA, "Laura Méndez");
        DemandRequest otherCourt = request("OF-2026-05-00001", "Juzgado de Jojutla", "Laura Méndez");
        WorkloadService service = new WorkloadService(
            new InMemoryDemandRequestDao(List.of(admitted, rejected, pending, otherCourt)), users);

        List<ClerkWorkload> summary = service.summaryFor(ADMIN);

        assertEquals(2, summary.size(), "only clerks, not the administrator");
        ClerkWorkload laura = summary.get(0);
        assertEquals("Laura Méndez", laura.clerkName());
        assertEquals(3, laura.registered());
        assertEquals(1, laura.ruled());
        assertEquals(1, laura.admissible());
        assertEquals(1, laura.pending());
        ClerkWorkload pedro = summary.get(1);
        assertEquals(0, pedro.registered());
        assertEquals(1, pedro.ruled());
        assertEquals(1, pedro.inadmissible());
    }

    @Test
    void keepsTheWorkOfSomeoneWithoutAnAccountInTheCourt() {
        WorkloadService service = new WorkloadService(
            new InMemoryDemandRequestDao(List.of(request("OF-2026-12-00001", CUAUTLA, "Ana Former"))), users);

        ClerkWorkload former = service.summaryFor(ADMIN).get(0);

        assertEquals("Ana Former", former.clerkName());
        assertFalse(former.active());
    }

    @Test
    void onlyTheCourtAdministratorSeesIt() {
        WorkloadService service = new WorkloadService(new InMemoryDemandRequestDao(List.of()), users);

        assertThrows(AccessDeniedException.class, () -> service.summaryFor(
            new User("lmendez@utez.edu.mx", "Laura Méndez", UserRole.CLERK, CUAUTLA)));
        assertThrows(AccessDeniedException.class, () -> service.summaryFor(
            new User("root@utez.edu.mx", "Root", UserRole.JUDICIAL_BODY_ADMIN, null)));
    }

    private static DemandRequest request(String folio, String court, String capturedBy) {
        return new DemandRequest(folio, LocalDate.parse("2026-11-05"), court, "12", "Familiar",
            new Party(PartyRole.PLAINTIFF, "Ana Torres", "Persona física", "TOAA900512KL3", null, null),
            Party.unidentified(PartyRole.DEFENDANT), null, capturedBy, List.of(), null);
    }
}
