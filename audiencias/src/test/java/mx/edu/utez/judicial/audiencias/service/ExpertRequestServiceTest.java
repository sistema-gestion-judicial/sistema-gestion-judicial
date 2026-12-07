package mx.edu.utez.judicial.audiencias.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.client.FakeService;
import mx.edu.utez.judicial.audiencias.client.OficialiaClient;
import mx.edu.utez.judicial.audiencias.client.PeritosClient;
import mx.edu.utez.judicial.audiencias.client.ServiceCall;
import mx.edu.utez.judicial.audiencias.dao.cases.CaseDao;
import mx.edu.utez.judicial.audiencias.dao.expert.ExpertRequestDao;
import mx.edu.utez.judicial.audiencias.model.Case;
import mx.edu.utez.judicial.audiencias.model.ImportedCase;
import mx.edu.utez.judicial.audiencias.model.expert.ExpertRequest;
import org.junit.jupiter.api.Test;

class ExpertRequestServiceTest {

    private static final String CASE_FILE = "{\"caseFileNumber\":\"DE-2026-12-00431\",\"court\":{\"code\":\"12\"},"
        + "\"subjectMatter\":\"Familiar\",\"receivedDate\":\"2026-10-23\",\"hearingDesk\":\"Mesa 2\","
        + "\"plaintiff\":{\"name\":\"Juan Ruiz\"},\"defendant\":{\"name\":null}}";
    private static final String SENT = "{\"data\":{\"folio\":\"PER-2026-0001\",\"status\":\"ASSIGNED\","
        + "\"statusLabel\":\"Asignada\",\"report\":null}}";
    private static final String ISSUED = "{\"data\":{\"folio\":\"PER-2026-0001\",\"status\":\"CONCLUDED\","
        + "\"statusLabel\":\"Concluida\",\"report\":{\"issuedAt\":\"2026-12-03T10:15:00\",\"methodology\":\"M\","
        + "\"answers\":\"R\",\"conclusion\":\"Apto\"}}}";

    private final FakeCases cases = new FakeCases();
    private final FakeRequests requests = new FakeRequests(cases);

    private ExpertRequestService service(FakeService oficialia, FakeService peritos) {
        CaseImportService imports = new CaseImportService(cases,
            oficialia == null ? null : new OficialiaClient(new ServiceCall("Oficialía", oficialia.url(), "k")));
        return new ExpertRequestService(requests, imports,
            peritos == null ? null : new PeritosClient(new ServiceCall("Peritos", peritos.url(), "k")));
    }

    @Test
    void importsTheCaseFileWhenNeededAndSendsTheRequestRightAway() throws Exception {
        try (FakeService oficialia = new FakeService().answering(200, "{\"data\":" + CASE_FILE + "}");
             FakeService peritos = new FakeService().answering(201, SENT)) {
            ExpertRequestService.Outcome outcome = service(oficialia, peritos)
                .request("DE-2026-12-00431", "Psicología", "Valorar al menor", "Ana Pérez");

            assertTrue(outcome.isAccepted());
            assertEquals("PER-2026-0001", outcome.request().folio());
            assertEquals("Asignada", outcome.request().statusLabel());
            assertEquals("Mesa 2", cases.imported.get("DE-2026-12-00431").deskName());
        }
    }

    @Test
    void keepsTheRequestWhenPeritosIsDownAndSendsItInTheNextRoundWithTheSameKey() throws Exception {
        cases.saveImported(new ImportedCase("DE-2026-12-00431", "12", "Familiar", null, null, "Mesa 2", null, null));
        ExpertRequest kept;
        try (FakeService peritos = new FakeService().answering(503, "{}")) {
            kept = service(null, peritos).request("DE-2026-12-00431", "Psicología", "Valorar", "Ana Pérez").request();
        }
        assertFalse(kept.isSent());
        assertEquals(ExpertRequest.SEND_ERROR, kept.status());

        try (FakeService peritos = new FakeService().answering(201, SENT)) {
            service(null, peritos).synchronize();
            assertTrue(peritos.all().stream().filter(received -> received.method().equals("POST"))
                .allMatch(received -> received.body().contains(kept.idempotencyKey())));
        }
        assertEquals("PER-2026-0001", requests.findByCaseNumber("DE-2026-12-00431").get(0).folio());
    }

    @Test
    void storesTheIssuedReportAndConfirmsItToPeritosOnce() throws Exception {
        cases.saveImported(new ImportedCase("DE-2026-12-00431", "12", "Familiar", null, null, "Mesa 2", null, null));
        try (FakeService peritos = new FakeService().answering(201, SENT)) {
            service(null, peritos).request("DE-2026-12-00431", "Psicología", "Valorar", "Ana Pérez");
        }
        try (FakeService peritos = new FakeService()
                .route("GET /api/v1/expert-requests/", 200, ISSUED)
                .route("POST /api/v1/expert-requests/PER-2026-0001/report-receipt", 200, ISSUED)) {
            ExpertRequestService service = service(null, peritos);
            ExpertRequest done = service.forCase("DE-2026-12-00431").get(0);
            service.synchronize();

            assertEquals("Apto", done.report().conclusion());
            assertTrue(done.reportConfirmed());
            assertEquals(1, peritos.all().stream().filter(received -> received.method().equals("POST")).count());
        }
    }

    @Test
    void refusesARequestWithoutSpecialtyJustificationOrAKnownCaseFile() throws Exception {
        try (FakeService oficialia = new FakeService().answering(404,
                "{\"error\":{\"code\":\"CASE_FILE_NOT_FOUND\",\"message\":\"x\",\"details\":[]}}")) {
            ExpertRequestService.Outcome outcome = service(oficialia, null).request("DE-2026-12-99999", " ", "", "Ana");

            assertFalse(outcome.isAccepted());
            assertEquals(List.of("specialty", "justification", "caseNumber"), List.copyOf(outcome.errors().keySet()));
            assertNull(outcome.request());
        }
    }

    @Test
    void withoutPeritosConfiguredTheRequestWaitsWithAClearReason() {
        cases.saveImported(new ImportedCase("DE-2026-12-00431", "12", "Familiar", null, null, null, null, null));

        ExpertRequest kept = service(null, null).request("DE-2026-12-00431", "Psicología", "Valorar", "Ana").request();

        assertEquals(ExpertRequest.SEND_ERROR, kept.status());
        assertTrue(kept.lastError().contains("PERITOS_API_URL"));
        assertEquals(List.of(), service(null, null).specialties());
    }

    @Test
    void importsEveryCaseFileOfOficialia() throws Exception {
        try (FakeService oficialia = new FakeService().answering(200, "{\"data\":[" + CASE_FILE + "],\"count\":1}")) {
            assertEquals(1, new CaseImportService(cases,
                new OficialiaClient(new ServiceCall("Oficialía", oficialia.url(), "k"))).importAll());
        }
        assertEquals("Juan Ruiz", cases.imported.get("DE-2026-12-00431").plaintiff());
        assertEquals(0, new CaseImportService(cases, null).importAll());
    }

    /** Only what the services use. */
    static final class FakeCases implements CaseDao {
        final Map<String, ImportedCase> imported = new LinkedHashMap<>();
        final Map<String, Integer> ids = new LinkedHashMap<>();
        final Map<String, LocalDateTime> closed = new LinkedHashMap<>();
        final Map<String, LocalDateTime> reported = new LinkedHashMap<>();

        @Override
        public int saveImported(ImportedCase found) {
            imported.put(found.caseNumber(), found);
            return ids.computeIfAbsent(found.caseNumber(), number -> ids.size() + 1);
        }

        @Override
        public Optional<Case> findByCaseNumber(String caseNumber) {
            ImportedCase found = imported.get(caseNumber);
            return found == null ? Optional.empty() : Optional.of(new Case(ids.get(caseNumber), caseNumber,
                found.courtCode(), found.matter(), found.defendant(), found.plaintiff(), !closed.containsKey(caseNumber),
                null, closed.get(caseNumber), null, null));
        }

        private String numberOf(int id) {
            return ids.entrySet().stream().filter(entry -> entry.getValue() == id).map(Map.Entry::getKey)
                .findFirst().orElseThrow();
        }

        @Override
        public List<String> findClosedUnreported() {
            return closed.keySet().stream().filter(number -> !reported.containsKey(number)).toList();
        }

        @Override
        public void markResolutionReported(String caseNumber, LocalDateTime reportedAt) {
            reported.put(caseNumber, reportedAt);
        }

        @Override
        public List<ImportedCase> findImported() {
            return List.copyOf(imported.values());
        }

        @Override
        public Optional<Case> findById(int id) {
            return findByCaseNumber(numberOf(id));
        }

        @Override
        public List<Case> findAll() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Case> findActive() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Case> findByCourtAndMatter(String courtId, String matter) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int insert(Case caseEntity) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void close(int id, LocalDateTime closedAt) {
            closed.put(numberOf(id), closedAt);
        }

        @Override
        public void saveCompiledDocument(int id, String compiledUrl, LocalDateTime compiledAt) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void invalidateCompiledDocument(int id) {
            throw new UnsupportedOperationException();
        }
    }

    static final class FakeRequests implements ExpertRequestDao {
        private final FakeCases cases;
        private final List<ExpertRequest> rows = new ArrayList<>();

        FakeRequests(FakeCases cases) {
            this.cases = cases;
        }

        @Override
        public ExpertRequest insert(ExpertRequest request) {
            ExpertRequest saved = new ExpertRequest(rows.size() + 1, request.caseId(), request.caseNumber(),
                cases.imported.get(request.caseNumber()).matter(), request.idempotencyKey(), request.specialty(),
                request.justification(), request.requestedBy(), LocalDateTime.now(), null, ExpertRequest.NOT_SENT,
                null, null, null, false);
            rows.add(saved);
            return saved;
        }

        @Override
        public List<ExpertRequest> findByCaseNumber(String caseNumber) {
            return rows.stream().filter(row -> row.caseNumber().equals(caseNumber)).toList();
        }

        @Override
        public Optional<ExpertRequest> findByFolio(String folio) {
            return rows.stream().filter(row -> folio != null && folio.equals(row.folio())).findFirst();
        }

        @Override
        public List<ExpertRequest> findUnsent() {
            return rows.stream().filter(row -> !row.isSent()).toList();
        }

        @Override
        public List<ExpertRequest> findOpen() {
            return rows.stream().filter(row -> row.isSent() && !row.reportConfirmed()).toList();
        }

        @Override
        public void saveStatus(int id, PeritosClient.Status status) {
            replace(id, row -> new ExpertRequest(row.id(), row.caseId(), row.caseNumber(), row.matter(),
                row.idempotencyKey(), row.specialty(), row.justification(), row.requestedBy(), row.createdAt(),
                status.folio(), status.status(), status.statusLabel(), null,
                status.report() == null ? row.report() : status.report(), row.reportConfirmed()));
        }

        @Override
        public void saveSendError(int id, String error) {
            replace(id, row -> new ExpertRequest(row.id(), row.caseId(), row.caseNumber(), row.matter(),
                row.idempotencyKey(), row.specialty(), row.justification(), row.requestedBy(), row.createdAt(),
                row.folio(), ExpertRequest.SEND_ERROR, row.statusLabel(), error, row.report(), row.reportConfirmed()));
        }

        @Override
        public void markReportConfirmed(int id) {
            replace(id, row -> new ExpertRequest(row.id(), row.caseId(), row.caseNumber(), row.matter(),
                row.idempotencyKey(), row.specialty(), row.justification(), row.requestedBy(), row.createdAt(),
                row.folio(), row.status(), row.statusLabel(), row.lastError(), row.report(), true));
        }

        private void replace(int id, java.util.function.UnaryOperator<ExpertRequest> change) {
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).id() == id) {
                    rows.set(i, change.apply(rows.get(i)));
                }
            }
        }
    }
}
