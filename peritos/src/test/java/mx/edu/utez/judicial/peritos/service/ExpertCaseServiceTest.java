package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertRequestDao;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.AssignmentType;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.CaseStage;
import mx.edu.utez.judicial.peritos.model.ExpertCase;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.Test;

class ExpertCaseServiceTest {

    private final InMemoryExpertRequestDao requests = new InMemoryExpertRequestDao();
    private final ExpertCaseService service = new ExpertCaseService(requests);

    private ExpertRequest assigned(String key, String caseFile, long expertId, LocalDateTime at) {
        ExpertRequest request = requests.insert(new ExpertRequest(null, null, null, key, caseFile, Subject.CIV,
            "Contabilidad", "Revisar", RequestStatus.RECEIVED, null, null, null, at, List.of()), "API_CLIENT", "a");
        requests.assign(request.getId(), new AssignmentRecord(null, request.getId(), expertId, AssignmentType.MANUAL,
            "Motivo", at), AuditAction.REQUEST_ASSIGNED, "USER", "Laura");
        return requests.findById(request.getId()).orElseThrow();
    }

    @Test
    void anExpertOnlySeesItsOwnCasesNewestFirst() {
        assigned("a", "DE-2026-12-00001", 1, LocalDateTime.of(2026, 3, 1, 9, 0));
        assigned("b", "DE-2026-12-00002", 2, LocalDateTime.of(2026, 3, 2, 9, 0));
        assigned("c", "DE-2026-12-00003", 1, LocalDateTime.of(2026, 3, 3, 9, 0));

        List<ExpertCase> cases = service.cases(1);

        assertEquals(List.of("DE-2026-12-00003", "DE-2026-12-00001"),
            cases.stream().map(item -> item.request().getCaseFileNumber()).toList());
        assertEquals("03/03/2026", cases.get(0).getAssignedDateText());
        assertEquals(CaseStage.IN_PROGRESS, cases.get(0).getStage());
    }

    @Test
    void searchesByFolioOrCaseFile() {
        ExpertRequest request = assigned("a", "DE-2026-12-00001", 1, LocalDateTime.of(2026, 3, 1, 9, 0));
        assigned("b", "DE-2026-12-00002", 1, LocalDateTime.of(2026, 3, 2, 9, 0));

        assertEquals(1, service.search(1, "00001", "", "", 1).getTotalItems());
        assertEquals(1, service.search(1, request.getFolio(), "", "", 1).getTotalItems());
        assertEquals(0, service.search(1, "", "", "DELIVERED", 1).getTotalItems());
    }

    @Test
    void anotherExpertsCaseIsNotFound() {
        ExpertRequest request = assigned("a", "DE-2026-12-00001", 2, LocalDateTime.of(2026, 3, 1, 9, 0));

        assertThrows(NotFoundException.class, () -> service.get(1, request.getFolio()));
    }
}
