package mx.edu.utez.judicial.peritos.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.List;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertDocument;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.Test;

class AuditLogTest {

    private final InMemoryAuditLogDao log = new InMemoryAuditLogDao();
    private final InMemoryExpertDao experts = new InMemoryExpertDao(log);
    private final InMemoryExpertDocumentDao documents = new InMemoryExpertDocumentDao(experts, log);

    @Test
    void recordsEveryChangeOfAnExpertNewestFirst() {
        long id = experts.insert(new Expert(null, "Ana", "Lopez", "ana@peritos.mx", null, "1", "Arquitectura",
            List.of(Subject.CIV), CertificationStatus.VALID, null, true));
        experts.update(experts.findById(id).orElseThrow());
        documents.insert(new ExpertDocument(null, id, "cedula.pdf", 10, "/tmp/x.pdf", LocalDateTime.now()));
        experts.changeStatus(id, false, "Licencia");

        List<AuditEntry> entries = log.findAll();
        assertEquals(List.of("EXPERT_DEACTIVATED", "DOCUMENT_UPLOADED", "EXPERT_UPDATED", "EXPERT_REGISTERED"),
            entries.stream().map(AuditEntry::getAction).toList());
        assertEquals("Ana Lopez", entries.get(0).getEntityLabel());
        assertEquals("Licencia", entries.get(0).getReason());
        assertEquals("Inactivo", entries.get(0).getStatusLabel());
        assertEquals("cedula.pdf", entries.get(1).getReason());
    }
}
