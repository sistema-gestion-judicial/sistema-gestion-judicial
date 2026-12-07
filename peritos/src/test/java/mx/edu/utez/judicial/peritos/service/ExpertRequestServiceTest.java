package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertRequestDao;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.AssignmentType;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestRow;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.RequestSummary;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExpertRequestServiceTest {

    private final InMemoryExpertDao experts = new InMemoryExpertDao();
    private final InMemoryExpertRequestDao requests = new InMemoryExpertRequestDao();
    private final ExpertRequestService service = new ExpertRequestService(requests, experts,
        () -> LocalDate.of(2026, 12, 2));
    private long expertId;

    private ExpertRequest request(String key, String caseFile, Subject subject, LocalDateTime receivedAt) {
        return requests.insert(new ExpertRequest(null, null, null, key, caseFile, subject, "Criminalística",
            "Motivo", RequestStatus.RECEIVED, null, null, null, receivedAt, List.of()), "API_CLIENT", "audiencias");
    }

    @BeforeEach
    void setUp() {
        expertId = experts.insert(new Expert(null, "Ana", "Lopez", "ana@x.mx", null, "1", "Criminalística",
            List.of(Subject.PEN), CertificationStatus.VALID, null, true));
        long penal = request("a", "DE-2026-12-00431", Subject.PEN, LocalDateTime.of(2026, 11, 30, 9, 0)).getId();
        request("b", "DE-2026-03-00500", Subject.FAM, LocalDateTime.of(2026, 12, 1, 9, 0));
        long civil = request("c", "DE-2026-03-00600", Subject.CIV, LocalDateTime.of(2026, 12, 2, 9, 0)).getId();
        requests.assign(penal, new AssignmentRecord(null, penal, expertId, AssignmentType.MANUAL, "Motivo",
            LocalDateTime.now()), AuditAction.REQUEST_ASSIGNED, "USER", null);
        requests.markPending(civil, "SYSTEM", null);
    }

    @Test
    void listsTheNewestFirstWithTheExpertName() {
        List<RequestRow> rows = service.search("", "", "", "", 1).getItems();

        assertEquals(List.of("PER-2026-0003", "PER-2026-0002", "PER-2026-0001"),
            rows.stream().map(row -> row.getRequest().getFolio()).toList());
        assertEquals("Ana Lopez", rows.get(2).getExpertName());
        assertNull(rows.get(0).getExpertName());
    }

    @Test
    void filtersByTextSubjectStatusAndDate() {
        assertEquals(1, service.search("00431", "", "", "", 1).getTotalItems());
        assertEquals(1, service.search("per-2026-0002", "", "", "", 1).getTotalItems());
        assertEquals(1, service.search("", "FAM", "", "", 1).getTotalItems());
        assertEquals(1, service.search("", "", "PENDING", "", 1).getTotalItems());
        assertEquals(1, service.search("", "", "", "today", 1).getTotalItems());
        assertEquals(3, service.search("", "", "", "week", 1).getTotalItems());
        assertEquals(0, service.search("", "PEN", "PENDING", "", 1).getTotalItems());
    }

    @Test
    void summarizesByStatus() {
        RequestSummary summary = service.summary();

        assertEquals(3, summary.getTotal());
        assertEquals(2, summary.getUnassigned());
        assertEquals(1, summary.getAssigned());
        assertEquals(0, summary.getConcluded());
    }

    @Test
    void findsOneByFolio() {
        assertEquals("Ana Lopez", service.get("PER-2026-0001").getExpertName());
        assertThrows(NotFoundException.class, () -> service.get("PER-2026-0099"));
    }

    @Test
    void anUnknownAnnexIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.annex("PER-2026-0001", 5));
    }
}
