package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDocumentDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertReportDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertRequestDao;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.exception.ReportLockedException;
import mx.edu.utez.judicial.peritos.model.ExpertCase;
import mx.edu.utez.judicial.peritos.model.ExpertReport;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.ReportEvidence;
import mx.edu.utez.judicial.peritos.model.ReportForm;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.SentReportSummary;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExpertReportServiceTest {

    private static final byte[] PDF = "%PDF-1.4 dictamen".getBytes(StandardCharsets.ISO_8859_1);

    @TempDir
    Path uploads;

    private InMemoryExpertRequestDao requests;
    private ExpertReportService service;
    private ExpertCase item;

    @BeforeEach
    void setUp() {
        requests = new InMemoryExpertRequestDao();
        ExpertRequest request = requests.insert(new ExpertRequest(null, null, "AUD-1", "k", "DE-2026-12-00431",
            Subject.PEN, "Criminalística", "Revisar las huellas del arma", RequestStatus.ASSIGNED, 7L, null, null,
            LocalDateTime.of(2026, 3, 1, 9, 0), List.of()), "API_CLIENT", "audiencias");
        ExpertDocumentService documents = new ExpertDocumentService(new InMemoryExpertDao(),
            new InMemoryExpertDocumentDao(), uploads);
        service = new ExpertReportService(new InMemoryExpertReportDao(requests), documents, uploads);
        item = new ExpertCase(request, LocalDateTime.of(2026, 3, 1, 10, 0));
    }

    private static ReportForm form(String methodology, String answers, String conclusion) {
        ReportForm form = new ReportForm();
        form.setMethodology(methodology);
        form.setAnswers(answers);
        form.setConclusion(conclusion);
        return form;
    }

    @Test
    void aDraftDoesNotNeedTheConclusion() throws IOException {
        ExpertReport draft = service.save(item, 7, form("Revisé el acta", "", ""), List.of(), false, "Ana López");

        assertTrue(draft.isDraft());
        assertEquals("Revisé el acta", draft.getMethodology());
        assertNull(draft.getAnswers());
        assertNull(draft.getConclusion());
    }

    @Test
    void sendingAsksOnlyForTheConclusion() {
        Map<String, String> errors = service.validate(form("", "", "  "), List.of(), true);

        assertEquals(Map.of("conclusion", ExpertReportService.REQUIRED), errors);
        assertEquals(1, ExpertReportService.missingCount(errors));
        assertTrue(service.validate(form("", "", "Coinciden"), List.of(), true).isEmpty());
    }

    @Test
    void anEvidenceFileMustBeAPdf() {
        Map<String, String> errors = service.validate(form("", "", "Coinciden"),
            List.of(new ExpertReportService.Upload("foto.png", PDF)), true);

        assertTrue(errors.get("evidence").startsWith("foto.png: "));
    }

    @Test
    void sendingStoresTheEvidenceAndLocksTheReport() throws IOException {
        service.save(item, 7, form("Revisé el acta", "", ""), List.of(), false, "Ana López");
        ExpertReport sent = service.save(item, 7, form("Revisé el acta", "Sí coinciden", "Coinciden"),
            List.of(new ExpertReportService.Upload("anexo.pdf", PDF)), true, "Ana López");

        assertFalse(sent.isDraft());
        assertEquals("Sí coinciden", sent.getAnswers());
        ReportEvidence file = service.evidence(item, sent.getEvidence().get(0).getId());
        assertEquals("anexo.pdf", file.getFileName());
        assertArrayEquals(PDF, Files.readAllBytes(Path.of(file.getStoredPath())));
        assertEquals(RequestStatus.CONCLUDED, requests.findById(item.request().getId()).orElseThrow().getStatus());
        assertThrows(ReportLockedException.class, () -> service.save(item, 7, form("", "", "Otra"), List.of(),
            false, "Ana López"));
    }

    @Test
    void onlySentReportsOfTheGivenCasesAreListed() throws IOException {
        assertTrue(service.sent(List.of(item)).isEmpty());
        service.save(item, 7, form("", "", ""), List.of(), false, "Ana López");
        assertTrue(service.sent(List.of(item)).isEmpty());
        service.save(item, 7, form("", "", "Coinciden"), List.of(), true, "Ana López");

        assertEquals(1, service.sent(List.of(item)).size());
        assertTrue(service.sent(List.of()).isEmpty());
        SentReportSummary summary = SentReportSummary.of(service.sent(List.of(item)), LocalDate.now());
        assertEquals(1, summary.inYear());
        assertEquals(Subject.PEN, summary.subjects().get(0).subject());
    }

    @Test
    void anUnknownEvidenceIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.evidence(item, 99));
    }

    @Test
    void theAdministratorSeesOnlyASentReport() throws IOException {
        long requestId = item.request().getId();
        ExpertReport draft = service.save(item, 7, form("Revisé el acta", "", ""),
            List.of(new ExpertReportService.Upload("borrador.pdf", PDF)), false, "Ana López");
        long draftFile = draft.getEvidence().get(0).getId();

        assertTrue(service.sentReport(requestId).isEmpty());
        assertThrows(NotFoundException.class, () -> service.sentEvidence(requestId, draftFile));

        service.save(item, 7, form("Revisé el acta", "", "Coinciden"), List.of(), true, "Ana López");

        assertEquals("Coinciden", service.sentReport(requestId).orElseThrow().getConclusion());
        assertEquals("borrador.pdf", service.sentEvidence(requestId, draftFile).getFileName());
        assertThrows(NotFoundException.class, () -> service.sentEvidence(requestId + 1, draftFile));
    }
}
