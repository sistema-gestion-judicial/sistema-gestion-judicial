package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import mx.edu.utez.judicial.peritos.dao.InMemoryAuditLogDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertRequestDao;
import mx.edu.utez.judicial.peritos.dao.SpecialtyCatalog;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.RequestSubmission;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RequestIntakeServiceTest {

    private static final String PDF = Base64.getEncoder()
        .encodeToString("%PDF-1.7 prueba".getBytes(StandardCharsets.ISO_8859_1));

    @TempDir
    Path uploads;

    private final InMemoryAuditLogDao log = new InMemoryAuditLogDao();
    private final InMemoryExpertDao experts = new InMemoryExpertDao(log);
    private final InMemoryExpertRequestDao requests = new InMemoryExpertRequestDao(log);

    private RequestIntakeService service() {
        return new RequestIntakeService(requests, new AssignmentService(requests, experts, LocalDate::now),
            SpecialtyCatalog.getInstance(), uploads);
    }

    static RequestSubmission submission(String key, List<RequestSubmission.Annex> annexes) {
        return new RequestSubmission(key, "AUD-77", "DE-2026-12-00431", "PEN", "Criminalística",
            "Revisar las huellas del arma", "2026-12-15T10:00:00", annexes);
    }

    @Test
    void savesTheRequestItsAnnexesAndAssignsAnExpert() throws IOException {
        long expert = experts.insert(new Expert(null, "Ana", "Lopez", "ana@x.mx", null, "1", "Criminalística",
            List.of(Subject.PEN), CertificationStatus.VALID, LocalDate.now().plusYears(1), true));

        RequestIntakeService.Intake intake = service().receive(
            submission("k-1", List.of(new RequestSubmission.Annex("C:\\docs\\acta.pdf", PDF))), "audiencias");

        assertTrue(intake.created());
        assertEquals(RequestStatus.ASSIGNED, intake.request().getStatus());
        assertEquals(expert, intake.request().getExpertId());
        assertEquals("acta.pdf", intake.request().getAnnexes().get(0).getFileName());
        assertTrue(Files.exists(Path.of(intake.request().getAnnexes().get(0).getStoredPath())));
        assertEquals("2026-12-15T10:00", intake.request().getNextHearingAt().toString());
        assertEquals(List.of("REQUEST_AUTO_ASSIGNED", "REQUEST_RECEIVED"),
            log.findAll().stream().map(AuditEntry::getAction).limit(2).toList());
        assertEquals("audiencias", log.findAll().get(1).getActorName());
        assertEquals(AuditEntry.ACTOR_API_CLIENT, log.findAll().get(1).getActorType());
    }

    @Test
    void withoutAnEligibleExpertTheRequestStaysPending() throws IOException {
        RequestIntakeService.Intake intake = service().receive(submission("k-1", List.of()), "audiencias");

        assertEquals(RequestStatus.PENDING, intake.request().getStatus());
    }

    @Test
    void aRepeatedKeyReturnsTheSameFolioWithoutSavingAgain() throws IOException {
        RequestIntakeService service = service();
        String folio = service.receive(submission("k-1", List.of()), "audiencias").request().getFolio();

        RequestIntakeService.Intake again = service.receive(submission("k-1", List.of()), "audiencias");

        assertFalse(again.created());
        assertEquals(folio, again.request().getFolio());
        assertEquals(1, requests.findAll().size());
    }

    @Test
    void rejectsInvalidFields() throws IOException {
        RequestSubmission bad = new RequestSubmission(" ", null, "000005/2026", "Penal", "Astrología", "",
            "mañana", List.of(new RequestSubmission.Annex("foto.png", PDF),
                new RequestSubmission.Annex("acta.pdf", "no es base64!"),
                new RequestSubmission.Annex("falso.pdf", Base64.getEncoder().encodeToString("hola".getBytes()))));

        RequestIntakeService.Intake intake = service().receive(bad, "audiencias");

        assertFalse(intake.isAccepted());
        assertEquals(List.of("idempotencyKey", "caseFileNumber", "subjectMatter", "specialty", "justification",
                "nextHearingAt", "annexes[0]", "annexes[1]", "annexes[2]"),
            intake.errors().stream().map(error -> error.substring(0, error.indexOf(':'))).toList());
        assertTrue(requests.findAll().isEmpty());
    }

    @Test
    void theHearingAndTheAnnexesAreOptional() {
        assertTrue(service().validate(new RequestSubmission("k", null, "DE-2026-12-00431", "FAM", "Criminalística",
            "Motivo", null, null)).isEmpty());
    }
}
