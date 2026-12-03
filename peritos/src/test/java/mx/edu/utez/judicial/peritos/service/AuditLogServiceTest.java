package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import mx.edu.utez.judicial.peritos.dao.AuditLogDao;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import org.junit.jupiter.api.Test;

class AuditLogServiceTest {

    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 12, 2);

    private final List<AuditEntry> entries = List.of(
        entry(WEDNESDAY.atTime(10, 0), "EXPERT_REGISTERED", "Ana Lopez", null),
        entry(WEDNESDAY.minusDays(1).atTime(9, 0), "EXPERT_DEACTIVATED", "Luis Perez", "Laura Mendez"),
        entry(WEDNESDAY.minusDays(2).atTime(9, 0), "EXPERT_UPDATED", "Ana Lopez", "Laura Mendez"),
        entry(WEDNESDAY.minusDays(3).atTime(9, 0), "EXPERT_REGISTERED", "Luis Perez", null));

    private final AuditLogDao dao = () -> entries;
    private final AuditLogService service = new AuditLogService(dao, () -> WEDNESDAY);

    @Test
    void countsTodayAndThisWeekFromMonday() {
        assertEquals(4, service.total());
        assertEquals(1, service.count(AuditLogService.PERIOD_TODAY));
        assertEquals(3, service.count(AuditLogService.PERIOD_WEEK));
    }

    @Test
    void filtersByTextActionActorAndPeriod() {
        assertEquals(2, service.search("ana", "", "", "", 1).getTotalItems());
        assertEquals(2, service.search("", "", "EXPERT_REGISTERED", "", 1).getTotalItems());
        assertEquals(2, service.search("", "Laura Mendez", "", "", 1).getTotalItems());
        assertEquals(1, service.search("luis", "", "", AuditLogService.PERIOD_WEEK, 1).getTotalItems());
    }

    @Test
    void listsTheActorsOnceAndTheRecentEntries() {
        assertEquals(List.of("Laura Mendez"), service.actors());
        assertEquals(2, service.recent(2).size());
    }

    private static AuditEntry entry(LocalDateTime at, String action, String expert, String actor) {
        return new AuditEntry(1L, at, "USER", actor, action, "EXPERT", "1", expert, null, "ACTIVE", null);
    }
}
