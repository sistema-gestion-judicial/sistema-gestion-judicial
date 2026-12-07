package mx.edu.utez.judicial.peritos.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.List;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.Test;

class CurrentActorTest {

    private final Expert expert = new Expert(1L, "Luis", "Ortiz", "luis@peritos.mx", null, "1234567",
        "Contabilidad", List.of(Subject.CIV), CertificationStatus.VALID, LocalDate.now(), true);

    @Test
    void auditEntriesKeepWhoMadeTheChange() {
        CurrentActor.set("Laura Méndez");
        try {
            assertEquals("Laura Méndez",
                AuditEntry.ofExpert(AuditAction.EXPERT_UPDATED, expert, null).getActorName());
        } finally {
            CurrentActor.clear();
        }
        assertNull(AuditEntry.ofExpert(AuditAction.EXPERT_UPDATED, expert, null).getActorName());
    }
}
