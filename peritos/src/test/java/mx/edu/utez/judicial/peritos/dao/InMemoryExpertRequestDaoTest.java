package mx.edu.utez.judicial.peritos.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.AssignmentType;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestAnnex;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.Test;

class InMemoryExpertRequestDaoTest {

    private final InMemoryExpertRequestDao dao = new InMemoryExpertRequestDao();

    static ExpertRequest request(String key, LocalDateTime receivedAt) {
        return new ExpertRequest(null, null, "AUD-1", key, "DE-2026-12-00431", Subject.PEN, "Criminalística",
            "Revisar las huellas del arma", RequestStatus.RECEIVED, null, null, null, receivedAt,
            List.of(new RequestAnnex(null, null, "acta.pdf", 2048, "/tmp/acta.pdf", receivedAt)));
    }

    @Test
    void givesFoliosInOrderAndRestartsEachYear() {
        ExpertRequest first = dao.insert(request("a", LocalDateTime.of(2026, 3, 1, 9, 0)), "API_CLIENT", "audiencias");
        ExpertRequest second = dao.insert(request("b", LocalDateTime.of(2026, 3, 2, 9, 0)), "API_CLIENT", "audiencias");
        ExpertRequest nextYear = dao.insert(request("c", LocalDateTime.of(2027, 1, 2, 9, 0)), "API_CLIENT",
            "audiencias");

        assertEquals("PER-2026-0001", first.getFolio());
        assertEquals("PER-2026-0002", second.getFolio());
        assertEquals("PER-2027-0001", nextYear.getFolio());
        assertEquals(first.getId(), first.getAnnexes().get(0).getRequestId());
        assertEquals(List.of(nextYear.getId(), second.getId(), first.getId()),
            dao.findAll().stream().map(ExpertRequest::getId).toList());
    }

    @Test
    void theSameIdempotencyKeyReturnsTheFirstRequest() {
        ExpertRequest first = dao.insert(request("same", LocalDateTime.now()), "API_CLIENT", "audiencias");
        ExpertRequest again = dao.insert(request("same", LocalDateTime.now()), "API_CLIENT", "audiencias");

        assertEquals(first.getFolio(), again.getFolio());
        assertEquals(1, dao.findAll().size());
        assertEquals(1, dao.auditLog().findAll().size());
    }

    @Test
    void assigningKeepsTheHistoryAndTheAuditTrail() {
        long id = dao.insert(request("a", LocalDateTime.now()), "API_CLIENT", "audiencias").getId();

        dao.assign(id, new AssignmentRecord(null, id, 7, AssignmentType.AUTOMATIC, "Menor carga", LocalDateTime.now()),
            AuditAction.REQUEST_AUTO_ASSIGNED, AuditEntry.ACTOR_SYSTEM, null);

        ExpertRequest assigned = dao.findById(id).orElseThrow();
        assertEquals(RequestStatus.ASSIGNED, assigned.getStatus());
        assertEquals(7L, assigned.getExpertId());
        assertEquals(1, dao.findHistory(id).size());
        assertEquals("REQUEST_AUTO_ASSIGNED", dao.auditLog().findAll().get(0).getAction());
        assertEquals("Asignada", dao.auditLog().findAll().get(0).getStatusLabel());
    }

    @Test
    void aPendingRequestHasNoExpert() {
        long id = dao.insert(request("a", LocalDateTime.now()), "API_CLIENT", "audiencias").getId();

        dao.markPending(id, AuditEntry.ACTOR_SYSTEM, null);

        assertEquals(RequestStatus.PENDING, dao.findById(id).orElseThrow().getStatus());
        assertNull(dao.findById(id).orElseThrow().getExpertId());
        assertTrue(dao.findByFolio("PER-" + LocalDateTime.now().getYear() + "-0001").isPresent());
    }
}
