package mx.edu.utez.judicial.peritos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.peritos.client.CaseFileSource;
import mx.edu.utez.judicial.peritos.client.OficialiaCaseFile;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertRequestDao;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.CaseFileRow;
import mx.edu.utez.judicial.peritos.model.CaseFileSummary;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestAnnex;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.Subject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CaseFileServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 2, 12, 0);

    @TempDir
    Path folder;

    private final InMemoryExpertRequestDao requests = new InMemoryExpertRequestDao();
    private final CaseFileSource oficialia = number -> Optional.ofNullable(Map.of("DE-2026-12-00431",
        new OficialiaCaseFile("DE-2026-12-00431", "Penal", new OficialiaCaseFile.Court("12", "Juzgado de Cuautla"),
            new OficialiaCaseFile.Party(true, "Juan Ruiz"), new OficialiaCaseFile.Party(false, null)))
        .get(number));
    private final CaseFileService service = new CaseFileService(
        new ExpertRequestService(requests, new InMemoryExpertDao(), () -> LocalDate.of(2026, 12, 2)), oficialia,
        () -> NOW);

    private ExpertRequest request(String key, String caseFile, LocalDateTime hearing, List<RequestAnnex> annexes) {
        return requests.insert(new ExpertRequest(null, null, null, key, caseFile, Subject.PEN, "Criminalística",
            "Motivo", RequestStatus.RECEIVED, null, hearing, null, NOW.minusDays(1), annexes), "API_CLIENT",
            "audiencias");
    }

    @Test
    void listsEachCaseFileOnceWithItsLatestRequestAndCourt() {
        request("a", "DE-2026-12-00431", null, List.of());
        request("b", "DE-2026-12-00431", NOW.plusDays(3), List.of());
        request("c", "DE-2026-03-00500", NOW.minusDays(3), List.of());

        List<CaseFileRow> rows = service.search("", "", "", 1).getItems();

        assertEquals(List.of("DE-2026-03-00500", "DE-2026-12-00431"), rows.stream().map(CaseFileRow::getCaseFileNumber).toList());
        assertEquals("PER-2026-0002", rows.get(1).getLatest().getRequest().getFolio());
        assertEquals("Juzgado de Cuautla", rows.get(1).getCourtName());
        assertNull(rows.get(0).getCourtName());
        CaseFileSummary summary = service.summary();
        assertEquals(2, summary.getTotal());
        assertEquals(1, summary.getUpcomingHearings());
        assertEquals(1, service.search("00500", "", "", 1).getTotalItems());
    }

    @Test
    void readsThePartiesFromOficialia() {
        assertEquals("Juan Ruiz vs. Sin identificar", service.caseFile("DE-2026-12-00431").orElseThrow().getPartiesText());
    }

    @Test
    void theDocumentsAreTheAnnexesOfItsRequests() throws IOException {
        Path pdf = folder.resolve("acta.pdf");
        Files.writeString(pdf, "%PDF-1.4 /Type /Pages /Type /Page /Type /Page", StandardCharsets.ISO_8859_1);
        ExpertRequest saved = request("a", "DE-2026-12-00431", null,
            List.of(new RequestAnnex(null, null, "Acta.pdf", 40, pdf.toString(), NOW)));

        assertEquals("Acta", service.documents("DE-2026-12-00431").get(0).getTitle());
        assertEquals("2 páginas", service.documents("DE-2026-12-00431").get(0).getPagesText());
        assertEquals(saved.getFolio(),
            service.document("DE-2026-12-00431", saved.getAnnexes().get(0).getId()).getFolio());
        assertThrows(NotFoundException.class, () -> service.document("DE-2026-12-00431", 99));
    }

    @Test
    void aCaseFileWithoutRequestsIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.latestRequest("DE-2026-01-09999"));
    }
}
