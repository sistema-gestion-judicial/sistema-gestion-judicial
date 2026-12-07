package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDocumentDao;
import mx.edu.utez.judicial.peritos.exception.BusinessRuleException;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.DocumentKind;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertDocument;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExpertDocumentServiceTest {

    private static final byte[] PDF = "%PDF-1.7 contenido".getBytes(StandardCharsets.ISO_8859_1);

    @TempDir
    Path uploads;

    private final InMemoryExpertDao experts = new InMemoryExpertDao();
    private final InMemoryExpertDocumentDao documents = new InMemoryExpertDocumentDao();
    private ExpertDocumentService service;
    private long expertId;

    @BeforeEach
    void setUp() {
        service = new ExpertDocumentService(experts, documents, uploads);
        expertId = experts.insert(new Expert(null, "Ana", "Lopez", "ana@peritos.mx", null, "1", "Arquitectura",
            List.of(Subject.CIV), CertificationStatus.VALID, LocalDate.of(2027, 1, 31), true));
    }

    @Test
    void savesThePdfAndRegistersIt() throws Exception {
        ExpertDocument saved = service.upload(expertId, "C:\\Docs\\cedula.pdf", new ByteArrayInputStream(PDF));

        assertEquals("cedula.pdf", saved.getFileName());
        assertEquals(PDF.length, saved.getSizeBytes());
        assertArrayEquals(PDF, Files.readAllBytes(Path.of(saved.getStoredPath())));
        assertTrue(Path.of(saved.getStoredPath()).startsWith(uploads.resolve(String.valueOf(expertId))));
        assertEquals(List.of("cedula.pdf"), service.list(expertId).stream().map(ExpertDocument::getFileName).toList());
    }

    @Test
    void acceptsOnlyPdfFiles() {
        assertMessage(ExpertDocumentService.ONLY_PDF, "cedula.docx", PDF);
        assertMessage(ExpertDocumentService.NOT_A_PDF, "cedula.pdf", "no soy un pdf".getBytes(StandardCharsets.UTF_8));
        assertMessage(ExpertDocumentService.NO_FILE, "", PDF);
    }

    @Test
    void rejectsFilesLargerThanTenMegabytes() {
        byte[] large = new byte[(int) ExpertDocumentService.MAX_BYTES + 1];
        System.arraycopy(PDF, 0, large, 0, PDF.length);

        assertMessage(ExpertDocumentService.TOO_LARGE, "cedula.pdf", large);
        assertTrue(service.list(expertId).isEmpty());
    }

    @Test
    void checksAFileBeforeSavingAnything() {
        assertEquals(null, service.problemWith("cedula.pdf", PDF));
        assertEquals(ExpertDocumentService.ONLY_PDF, service.problemWith("foto.png", PDF));
        assertTrue(service.list(expertId).isEmpty());
    }

    @Test
    void theExpertMustExist() {
        assertThrows(NotFoundException.class,
            () -> service.upload(99, "cedula.pdf", new ByteArrayInputStream(PDF)));
    }

    private void assertMessage(String message, String fileName, byte[] content) {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
            () -> service.upload(expertId, fileName, new ByteArrayInputStream(content)));
        assertEquals(message, error.getMessage());
    }

    @Test
    void keepsTheLatestFileOfEachKind() throws Exception {
        service.upload(expertId, DocumentKind.LICENSE, "cedula-vieja.pdf", new ByteArrayInputStream(PDF));
        service.upload(expertId, DocumentKind.CERTIFICATION, "certificacion.pdf", new ByteArrayInputStream(PDF));
        service.upload(expertId, DocumentKind.LICENSE, "cedula-nueva.pdf", new ByteArrayInputStream(PDF));
        service.upload(expertId, "anterior.pdf", new ByteArrayInputStream(PDF));

        Map<DocumentKind, ExpertDocument> current = service.current(expertId);
        assertEquals("cedula-nueva.pdf", current.get(DocumentKind.LICENSE).getFileName());
        assertEquals("certificacion.pdf", current.get(DocumentKind.CERTIFICATION).getFileName());
        assertEquals(List.of("anterior.pdf"), service.others(expertId).stream().map(ExpertDocument::getFileName).toList());
    }

    @Test
    void opensOnlyADocumentOfThatExpert() throws Exception {
        ExpertDocument saved = service.upload(expertId, DocumentKind.LICENSE, "cedula.pdf",
            new ByteArrayInputStream(PDF));

        assertEquals("cedula.pdf", service.document(expertId, saved.getId()).getFileName());
        assertThrows(NotFoundException.class, () -> service.document(expertId + 1, saved.getId()));
        assertThrows(NotFoundException.class, () -> service.document(expertId, saved.getId() + 99));
    }
}
