package mx.edu.utez.judicial.audiencias.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import mx.edu.utez.judicial.audiencias.client.FakeService;
import mx.edu.utez.judicial.audiencias.client.OficialiaClient;
import mx.edu.utez.judicial.audiencias.client.ServiceCall;
import mx.edu.utez.judicial.audiencias.model.ImportedCase;
import org.junit.jupiter.api.Test;

class CaseResolutionServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 3, 12, 30);

    private final ExpertRequestServiceTest.FakeCases cases = new ExpertRequestServiceTest.FakeCases();

    private CaseResolutionService service(FakeService oficialia) {
        OficialiaClient client = oficialia == null ? null
            : new OficialiaClient(new ServiceCall("Oficialía", oficialia.url(), "k-aud"));
        return new CaseResolutionService(cases, new CaseImportService(cases, client), client, () -> NOW);
    }

    @Test
    void closesTheCaseFileAndTellsOficialiaItsFirstInstanceIsResolved() throws Exception {
        cases.saveImported(new ImportedCase("DE-2026-12-00431", "12", "Familiar", null, null, "Mesa 2", null, null));
        try (FakeService oficialia = new FakeService().answering(200, "{\"data\":{}}")) {
            CaseResolutionService.Outcome outcome = service(oficialia).close("DE-2026-12-00431");

            assertTrue(outcome.found());
            assertTrue(outcome.reported());
            assertEquals("POST", oficialia.last().method());
            assertEquals("/api/v1/case-files/DE-2026-12-00431/first-instance-resolution", oficialia.last().pathAndQuery());
            assertEquals("k-aud", oficialia.last().header("X-Api-Key"));
        }
        assertEquals(NOW, cases.closed.get("DE-2026-12-00431"));
        assertEquals(NOW, cases.reported.get("DE-2026-12-00431"));
    }

    @Test
    void closesEvenWhenOficialiaIsDownAndReportsInTheNextRound() throws Exception {
        cases.saveImported(new ImportedCase("DE-2026-12-00431", "12", "Familiar", null, null, "Mesa 2", null, null));
        try (FakeService oficialia = new FakeService().answering(503, "{}")) {
            CaseResolutionService.Outcome outcome = service(oficialia).close("DE-2026-12-00431");
            assertTrue(outcome.found());
            assertFalse(outcome.reported());
        }
        assertEquals(NOW, cases.closed.get("DE-2026-12-00431"));

        try (FakeService oficialia = new FakeService().answering(200, "{\"data\":{}}")) {
            assertEquals(1, service(oficialia).reportPending());
            assertEquals(0, service(oficialia).reportPending());
        }
    }

    @Test
    void aCaseFileNobodyHasIsNotFoundAndClosingTwiceKeepsTheFirstDate() throws Exception {
        try (FakeService oficialia = new FakeService().answering(404,
                "{\"error\":{\"code\":\"CASE_FILE_NOT_FOUND\",\"message\":\"x\",\"details\":[]}}")) {
            assertFalse(service(oficialia).close("DE-2026-12-99999").found());
        }
        cases.saveImported(new ImportedCase("DE-2026-12-00431", "12", "Familiar", null, null, null, null, null));
        LocalDateTime first = LocalDateTime.of(2026, 12, 1, 9, 0);
        cases.close(1, first);

        assertTrue(service(null).close("DE-2026-12-00431").alreadyClosed());
        assertEquals(first, cases.closed.get("DE-2026-12-00431"));
    }
}
