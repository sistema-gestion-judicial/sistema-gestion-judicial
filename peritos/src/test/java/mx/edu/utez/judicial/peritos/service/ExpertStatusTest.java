package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDao;
import mx.edu.utez.judicial.peritos.dao.SpecialtyCatalog;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.ExpertForm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExpertStatusTest {

    private final InMemoryExpertDao dao = new InMemoryExpertDao();
    private final ExpertService service = new ExpertService(dao, SpecialtyCatalog.getInstance());
    private long id;

    @BeforeEach
    void setUp() {
        id = service.register(ExpertServiceTest.form("ana@peritos.mx", "1")).expert().getId();
    }

    @Test
    void deactivatesAndActivatesKeepingTheReason() {
        assertTrue(service.changeStatus(id, false, "  Licencia medica ").isEmpty());
        assertFalse(dao.findById(id).orElseThrow().isActive());

        assertTrue(service.changeStatus(id, true, "Regreso de la licencia").isEmpty());
        assertTrue(dao.findById(id).orElseThrow().isActive());
        assertEquals(List.of("Licencia medica", "Regreso de la licencia"), dao.statusReasons());
    }

    @Test
    void theReasonIsRequired() {
        assertEquals(Map.of("reason", ExpertForm.REQUIRED), service.changeStatus(id, false, "   "));
        assertTrue(dao.findById(id).orElseThrow().isActive());
        assertTrue(dao.statusReasons().isEmpty());
    }

    @Test
    void theReasonHasAMaximumLength() {
        String reason = "x".repeat(ExpertService.MAX_REASON_LENGTH + 1);

        assertEquals(1, service.changeStatus(id, false, reason).size());
        assertTrue(dao.findById(id).orElseThrow().isActive());
    }

    @Test
    void anUnknownExpertCannotChange() {
        assertThrows(NotFoundException.class, () -> service.changeStatus(99, false, "Motivo"));
    }
}
