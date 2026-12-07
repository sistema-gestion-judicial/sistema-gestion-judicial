package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.peritos.dao.InMemoryAuditLogDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertRequestDao;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.AssignmentType;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertForm;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.Test;

class AssignmentServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    private static final String SPECIALTY = "Criminalística";

    private final InMemoryAuditLogDao log = new InMemoryAuditLogDao();
    private final InMemoryExpertDao experts = new InMemoryExpertDao(log);
    private final InMemoryExpertRequestDao requests = new InMemoryExpertRequestDao(log);
    private final AssignmentService service = new AssignmentService(requests, experts, () -> TODAY);

    private long expert(String email, String specialty, Subject subject, LocalDate expiry, boolean active) {
        return experts.insert(new Expert(null, "Perito", email, email, null, email, specialty, List.of(subject),
            CertificationStatus.VALID, expiry, active));
    }

    private long expert(String email) {
        return expert(email, SPECIALTY, Subject.PEN, TODAY.plusYears(1), true);
    }

    private long request(String key) {
        return requests.insert(new ExpertRequest(null, null, null, key, "DE-2026-12-00431", Subject.PEN, SPECIALTY,
            "Revisar el arma", RequestStatus.RECEIVED, null, null, null, LocalDateTime.now(), List.of()),
            "API_CLIENT", "audiencias").getId();
    }

    @Test
    void assignsAnActiveExpertOfTheSubjectAndSpecialty() {
        long chosen = expert("a@x.mx");

        ExpertRequest assigned = service.assignAutomatically(request("1"));

        assertEquals(RequestStatus.ASSIGNED, assigned.getStatus());
        assertEquals(chosen, assigned.getExpertId());
        assertEquals(AssignmentType.AUTOMATIC, requests.findHistory(assigned.getId()).get(0).getType());
        assertEquals("REQUEST_AUTO_ASSIGNED", log.findAll().get(0).getAction());
    }

    @Test
    void leavesTheRequestPendingWhenNobodyIsEligible() {
        expert("inactive@x.mx", SPECIALTY, Subject.PEN, TODAY.plusYears(1), false);
        expert("expired@x.mx", SPECIALTY, Subject.PEN, TODAY.minusDays(1), true);
        expert("civil@x.mx", SPECIALTY, Subject.CIV, TODAY.plusYears(1), true);
        expert("other@x.mx", "Contabilidad", Subject.PEN, TODAY.plusYears(1), true);

        ExpertRequest pending = service.assignAutomatically(request("1"));

        assertEquals(RequestStatus.PENDING, pending.getStatus());
        assertNull(pending.getExpertId());
        assertTrue(requests.findHistory(pending.getId()).isEmpty());
    }

    @Test
    void aCertificationThatEndsTodayIsStillValid() {
        long chosen = expert("today@x.mx", SPECIALTY, Subject.PEN, TODAY, true);

        assertEquals(chosen, service.assignAutomatically(request("1")).getExpertId());
    }

    @Test
    void prefersTheExpertWithFewerActiveCasesAndThenTheOneWaitingLonger() {
        long first = expert("a@x.mx");
        long second = expert("b@x.mx");

        long one = service.assignAutomatically(request("1")).getExpertId();
        long two = service.assignAutomatically(request("2")).getExpertId();
        long three = service.assignAutomatically(request("3")).getExpertId();

        assertEquals(first, one);
        assertEquals(second, two);
        assertEquals(first, three);
        assertEquals(Map.of(first, 2, second, 1), service.activeCases());
    }

    @Test
    void reassignsManuallyWithAReason() {
        long first = expert("a@x.mx");
        long second = expert("b@x.mx", "Contabilidad", Subject.PEN, null, true);
        long id = service.assignAutomatically(request("1")).getId();

        assertTrue(service.assignManually(id, second, "  Conflicto de interés ", null).isEmpty());

        assertEquals(second, requests.findById(id).orElseThrow().getExpertId());
        assertEquals("Conflicto de interés", requests.findHistory(id).get(1).getReason());
        assertEquals("REQUEST_REASSIGNED", log.findAll().get(0).getAction());
        assertEquals(0, service.activeCasesOf(first));
    }

    @Test
    void theFirstManualAssignmentIsNotAReassignment() {
        long id = service.assignAutomatically(request("1")).getId();
        long chosen = expert("a@x.mx");

        assertTrue(service.assignManually(id, chosen, "Sin perito disponible", null).isEmpty());
        assertEquals("REQUEST_ASSIGNED", log.findAll().get(0).getAction());
    }

    @Test
    void validatesTheManualAssignment() {
        long civil = expert("civil@x.mx", SPECIALTY, Subject.CIV, null, true);
        long inactive = expert("off@x.mx", SPECIALTY, Subject.PEN, null, false);
        long id = request("1");

        assertEquals(Map.of("expertId", AssignmentService.CHOOSE_EXPERT, "reason", ExpertForm.REQUIRED),
            service.assignManually(id, null, " ", null));
        assertEquals(AssignmentService.EXPERT_NOT_ELIGIBLE, service.assignManually(id, civil, "x", null).get("expertId"));
        assertEquals(AssignmentService.EXPERT_NOT_ELIGIBLE,
            service.assignManually(id, inactive, "x", null).get("expertId"));
        assertTrue(service.assignManually(id, null, "x".repeat(501), null).get("reason").startsWith("Use como"));
        assertTrue(requests.findHistory(id).isEmpty());
    }

    @Test
    void doesNotReassignToTheSameExpert() {
        long chosen = expert("a@x.mx");
        long id = service.assignAutomatically(request("1")).getId();

        assertEquals(AssignmentService.SAME_EXPERT, service.assignManually(id, chosen, "Otra vez", null).get("expertId"));
    }

    @Test
    void listsOnlyActiveCandidatesOfTheSubject() {
        long penal = expert("a@x.mx", "Contabilidad", Subject.PEN, null, true);
        expert("b@x.mx", SPECIALTY, Subject.CIV, null, true);
        expert("c@x.mx", SPECIALTY, Subject.PEN, null, false);
        ExpertRequest request = requests.findById(request("1")).orElseThrow();

        assertEquals(List.of(penal), service.candidates(request).stream().map(Expert::getId).toList());
    }

    @Test
    void anUnknownRequestCannotBeAssigned() {
        assertThrows(NotFoundException.class, () -> service.assignAutomatically(99));
    }

    @Test
    void notifiesOnlyWhenThereIsAnExpert() {
        long pending = service.assignAutomatically(request("1")).getId();
        assertEquals(AssignmentService.NO_EXPERT_TO_NOTIFY, service.notifyExpert(pending, null));

        expert("a@x.mx");
        long assigned = service.assignAutomatically(request("2")).getId();
        assertNull(service.notifyExpert(assigned, null));
        assertEquals("REQUEST_NOTIFIED", log.findAll().get(0).getAction());
    }

    @Test
    void theOptionsSayWhichCandidatesMatchTheSpecialty() {
        expert("a@x.mx");
        expert("b@x.mx", "Contabilidad", Subject.PEN, null, true);
        ExpertRequest request = requests.findById(request("1")).orElseThrow();

        assertEquals(List.of(true, false), service.candidateOptions(request).stream()
            .map(option -> option.isMatchesSpecialty()).toList());
    }
}
