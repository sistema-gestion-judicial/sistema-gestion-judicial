package mx.edu.utez.judicial.oficialia.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import mx.edu.utez.judicial.oficialia.client.HearingDeskClient;
import mx.edu.utez.judicial.oficialia.dao.InMemoryDemandRequestDao;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.exception.BusinessRuleException;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;
import mx.edu.utez.judicial.oficialia.model.DemandRequest;
import mx.edu.utez.judicial.oficialia.model.Party;
import mx.edu.utez.judicial.oficialia.model.PartyRole;
import mx.edu.utez.judicial.oficialia.model.RequestStatus;
import mx.edu.utez.judicial.oficialia.model.RulingForm;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.model.UserRole;
import org.junit.jupiter.api.Test;

class RulingServiceTest {

    private static final String CUAUTLA = "Juzgado de Cuautla";
    private static final Clock NOV_6 = Clock.fixed(Instant.parse("2026-11-06T17:00:00Z"), ZoneId.of("UTC"));
    private static final User CLERK = new User("lmendez@utez.edu.mx", "Laura Méndez", UserRole.CLERK, CUAUTLA);

    private final InMemoryDemandRequestDao dao = new InMemoryDemandRequestDao(List.of(
            pending("OF-2026-12-00002"), pending("OF-2026-12-00003"), admitted("OF-2026-12-00001", "DE-2026-12-00431")));

    @Test
    void admissibleGetsTheNextCaseFileNumberAndADesk() {
        RulingService service = new RulingService(dao, (court, matter) -> List.of("Mesa 2"), NOV_6);

        DemandRequest ruled = service.rule("OF-2026-12-00002", CLERK, form("ADMISSIBLE", ""));

        assertEquals(RequestStatus.ADMISSIBLE, ruled.getStatus());
        assertEquals("DE-2026-12-00432", ruled.getCaseFileNumber());
        assertEquals("Mesa 2", ruled.getDeskName());
        assertEquals("Laura Méndez", ruled.getRuledBy());
    }

    @Test
    void numbersKeepGrowingWithinTheCourtAndYear() {
        RulingService service = new RulingService(dao, (court, matter) -> List.of("Mesa 1"), NOV_6);

        service.rule("OF-2026-12-00002", CLERK, form("ADMISSIBLE", ""));
        DemandRequest second = service.rule("OF-2026-12-00003", CLERK, form("ADMISSIBLE", ""));

        assertEquals("DE-2026-12-00433", second.getCaseFileNumber());
    }

    @Test
    void picksTheDeskOfTheCourtWithTheFewestCaseFiles() {
        // OF-2026-12-00001 is already at Mesa 3
        DemandRequest ruled = new RulingService(dao, (court, matter) -> List.of("Mesa 3", "Mesa 1"), NOV_6)
                .rule("OF-2026-12-00002", CLERK, form("ADMISSIBLE", ""));

        assertEquals("Mesa 1", ruled.getDeskName());
    }

    @Test
    void asksForTheDesksOfTheCourtAndSubjectMatterOfTheRequest() {
        String[] asked = new String[2];
        new RulingService(dao, (court, matter) -> {
            asked[0] = court;
            asked[1] = matter;
            return List.of("Mesa 1");
        }, NOV_6).rule("OF-2026-12-00002", CLERK, form("ADMISSIBLE", ""));

        DemandRequest request = dao.findByFolio("OF-2026-12-00002").orElseThrow();
        assertEquals(request.getCourtCode(), asked[0]);
        assertEquals(request.getMatter(), asked[1]);
    }

    @Test
    void deskStaysPendingWhenTheCourtHasNoDeskForTheSubjectMatter() {
        DemandRequest ruled = new RulingService(dao, (court, matter) -> List.of(), NOV_6)
                .rule("OF-2026-12-00002", CLERK, form("ADMISSIBLE", ""));

        assertEquals("DE-2026-12-00432", ruled.getCaseFileNumber());
        assertTrue(ruled.isDeskPending());
    }

    @Test
    void deskStaysPendingWhenTheHearingsSystemDoesNotAnswer() {
        HearingDeskClient offline = (court, matter) -> {
            throw new ServiceUnavailableException("offline");
        };
        DemandRequest ruled = new RulingService(dao, offline, NOV_6)
                .rule("OF-2026-12-00002", CLERK, form("ADMISSIBLE", ""));

        assertEquals("DE-2026-12-00432", ruled.getCaseFileNumber());
        assertNull(ruled.getDeskName());
        assertTrue(ruled.isDeskPending());
    }

    @Test
    void inadmissibleKeepsTheReasonAndNoCaseFile() {
        DemandRequest ruled = new RulingService(dao, (court, matter) -> List.of("Mesa 1"), NOV_6)
                .rule("OF-2026-12-00002", CLERK, form("INADMISSIBLE", "Falta la firma autógrafa del promovente."));

        assertEquals(RequestStatus.INADMISSIBLE, ruled.getStatus());
        assertEquals("Falta la firma autógrafa del promovente.", ruled.getRejectionReason());
        assertNull(ruled.getCaseFileNumber());
    }

    @Test
    void aRuledRequestCannotChange() {
        RulingService service = new RulingService(dao, (court, matter) -> List.of("Mesa 1"), NOV_6);

        assertThrows(BusinessRuleException.class,
                () -> service.rule("OF-2026-12-00001", CLERK, form("INADMISSIBLE", "Cambio de opinión del oficial.")));
    }

    @Test
    void onlyTheClerkRules() {
        User admin = new User("admin.cuautla@utez.edu.mx", "Jorge Salas", UserRole.COURT_ADMIN, CUAUTLA);
        RulingService service = new RulingService(dao, (court, matter) -> List.of("Mesa 1"), NOV_6);

        assertThrows(AccessDeniedException.class, () -> service.getRulable("OF-2026-12-00002", admin));
    }

    @Test
    void inadmissibleNeedsAReason() {
        assertTrue(form("INADMISSIBLE", "corto").validate().containsKey("reason"));
        assertTrue(form("", "").validate().containsKey("decision"));
        assertTrue(form("ADMISSIBLE", "").validate().isEmpty());
    }

    private static RulingForm form(String decision, String reason) {
        RulingForm form = new RulingForm();
        form.setDecision(decision);
        form.setReason(reason);
        return form;
    }

    private static DemandRequest pending(String folio) {
        return new DemandRequest(folio, LocalDate.parse("2026-11-05"), CUAUTLA, "12", "Civil",
                new Party(PartyRole.PLAINTIFF, "Ana Torres", "Persona física", "TOAA900512KL3", null, null),
                Party.unidentified(PartyRole.DEFENDANT), null, "Laura Méndez", List.of(), null);
    }

    private static DemandRequest admitted(String folio, String caseFile) {
        DemandRequest request = pending(folio);
        request.recordAdmissible(caseFile, "Mesa 3", "Laura Méndez", LocalDate.parse("2026-11-01").atStartOfDay());
        return request;
    }

    @Test
    void assignsThePendingDeskOnceTheHearingsSystemAnswersAgain() {
        boolean[] online = {false};
        HearingDeskClient sometimes = (court, matter) -> {
            if (!online[0]) {
                throw new ServiceUnavailableException("Audiencias no responde");
            }
            return List.of("Mesa 3");
        };
        RulingService service = new RulingService(dao, sometimes, NOV_6);
        service.rule("OF-2026-12-00002", CLERK, form("ADMISSIBLE", ""));
        assertEquals(0, service.assignPendingDesks());
        assertTrue(dao.findByFolio("OF-2026-12-00002").orElseThrow().isDeskPending());

        online[0] = true;

        assertEquals(1, service.assignPendingDesks());
        DemandRequest ruled = dao.findByFolio("OF-2026-12-00002").orElseThrow();
        assertEquals("Mesa 3", ruled.getDeskName());
        assertEquals(0, service.assignPendingDesks());
    }

    @Test
    void passesTheObservationsOfTheRulingToBeKept() {
        String[] kept = new String[1];
        InMemoryDemandRequestDao keeping = new InMemoryDemandRequestDao(List.of(pending("OF-2026-12-00002"))) {
            @Override
            public synchronized void reject(DemandRequest request, String reason, User clerk,
                                            java.time.LocalDateTime ruledAt, String observations) {
                kept[0] = observations;
                super.reject(request, reason, clerk, ruledAt, observations);
            }
        };
        RulingForm form = form("INADMISSIBLE", "Falta la firma del promovente.");
        form.setObservations("Se avisó al abogado");

        new RulingService(keeping, (court, matter) -> List.of("Mesa 1"), NOV_6).rule("OF-2026-12-00002", CLERK, form);

        assertEquals("Se avisó al abogado", kept[0]);
    }
}
