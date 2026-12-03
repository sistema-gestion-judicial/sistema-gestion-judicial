package mx.edu.utez.judicial.peritos.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import mx.edu.utez.judicial.peritos.model.ExpertDocument;
import org.junit.jupiter.api.Test;

class InMemoryExpertDocumentDaoTest {

    private final InMemoryExpertDocumentDao dao = new InMemoryExpertDocumentDao();

    @Test
    void findsOnlyTheDocumentsOfTheExpertInUploadOrder() {
        dao.insert(document(1, "certificacion.pdf", LocalDateTime.of(2026, 12, 2, 10, 5)));
        dao.insert(document(2, "otro.pdf", LocalDateTime.of(2026, 12, 2, 10, 0)));
        dao.insert(document(1, "cedula.pdf", LocalDateTime.of(2026, 12, 2, 9, 0)));

        assertEquals(List.of("cedula.pdf", "certificacion.pdf"),
            dao.findByExpert(1).stream().map(ExpertDocument::getFileName).toList());
    }

    @Test
    void anExpertWithoutDocumentsHasAnEmptyList() {
        assertTrue(dao.findByExpert(5).isEmpty());
    }

    private static ExpertDocument document(long expertId, String name, LocalDateTime uploadedAt) {
        return new ExpertDocument(null, expertId, name, 1024, "/uploads/" + name, uploadedAt);
    }
}
