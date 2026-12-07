package mx.edu.utez.judicial.audiencias.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CaseDocumentServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storesAndReadsValidPdf() throws Exception {
        CaseDocumentService service = new CaseDocumentService(tempDir);
        byte[] content = "%PDF-1.4\n%test\n".getBytes(StandardCharsets.ISO_8859_1);

        CaseDocumentService.StoredFile stored = service.storePdf(42, "C:\\fakepath\\acta.pdf",
            new ByteArrayInputStream(content));

        assertEquals("acta.pdf", stored.fileName());
        assertEquals(content.length, stored.fileSize());
        assertTrue(stored.storedPath().startsWith(tempDir.toAbsolutePath().normalize()));
        assertArrayEquals(content, service.readStoredPdf(stored.storedPath().toString()));
    }

    @Test
    void rejectsNonPdfExtensionOrInvalidMagicBytes() {
        CaseDocumentService service = new CaseDocumentService(tempDir);
        byte[] pdfBytes = "%PDF-1.4\n".getBytes(StandardCharsets.ISO_8859_1);
        byte[] textBytes = "not a pdf".getBytes(StandardCharsets.UTF_8);

        assertThrows(IllegalArgumentException.class,
            () -> service.storePdf(1, "nota.txt", new ByteArrayInputStream(pdfBytes)));
        assertThrows(IllegalArgumentException.class,
            () -> service.storePdf(1, "falso.pdf", new ByteArrayInputStream(textBytes)));
    }

    @Test
    void rejectsReadingOutsideUploadDirectory() throws Exception {
        CaseDocumentService service = new CaseDocumentService(tempDir);
        assertNull(service.readStoredPdf(tempDir.getParent().resolve("outside.pdf").toString()));
        assertNotNull(CaseDocumentService.problemWith("", new byte[0]));
    }
}
