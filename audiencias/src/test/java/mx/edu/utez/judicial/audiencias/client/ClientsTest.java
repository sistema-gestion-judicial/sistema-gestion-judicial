package mx.edu.utez.judicial.audiencias.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.audiencias.model.ImportedCase;
import mx.edu.utez.judicial.audiencias.model.expert.ExpertRequest;
import mx.edu.utez.judicial.common.api.ApiJson;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class ClientsTest {

    private static final String CASE_FILE = "{\"caseFileNumber\":\"DE-2026-12-00431\",\"court\":{\"code\":\"12\","
        + "\"name\":\"Juzgado de Cuautla\"},\"subjectMatter\":\"Familiar\",\"receivedDate\":\"2026-10-23\","
        + "\"hearingDesk\":\"Mesa 2\",\"plaintiff\":{\"identified\":true,\"name\":\"Juan Ruiz\"},"
        + "\"defendant\":{\"identified\":false,\"name\":null}}";

    @Test
    void readsTheCaseFilesOfOficialiaWithTheirDeskAndParties() throws Exception {
        try (FakeService oficialia = new FakeService().answering(200, "{\"data\":[" + CASE_FILE + "],\"count\":1}")) {
            List<ImportedCase> cases = new OficialiaClient(new ServiceCall("Oficialía", oficialia.url(), "k-ofi"))
                .caseFiles();

            assertEquals(List.of(new ImportedCase("DE-2026-12-00431", "12", "Familiar", "Juan Ruiz", null, "Mesa 2",
                LocalDate.of(2026, 10, 23), null)), cases);
            assertEquals("/api/v1/case-files", oficialia.last().pathAndQuery());
            assertEquals("k-ofi", oficialia.last().header("X-Api-Key"));
        }
    }

    @Test
    void anAnonymousPlaintiffComesWithThePhoneToSummonThem() throws Exception {
        try (FakeService oficialia = new FakeService().answering(200, "{\"data\":{\"caseFileNumber\":\"DE-2026-12-00433\","
                + "\"court\":{\"code\":\"12\"},\"subjectMatter\":\"Familiar\",\"plaintiff\":{\"identified\":false,"
                + "\"name\":null,\"contactPhone\":\"7771234567\"},\"defendant\":{\"name\":\"Mario Torres\"}}}")) {
            ImportedCase found = new OficialiaClient(new ServiceCall("Oficialía", oficialia.url(), "k"))
                .caseFile("DE-2026-12-00433").orElseThrow();

            assertNull(found.plaintiff());
            assertEquals("7771234567", found.plaintiffContactPhone());
        }
    }

    @Test
    void aCaseFileOficialiaDoesNotHaveIsEmptyButAFailureIsAnError() throws Exception {
        try (FakeService oficialia = new FakeService().answering(404,
                "{\"error\":{\"code\":\"CASE_FILE_NOT_FOUND\",\"message\":\"x\",\"details\":[]}}")) {
            OficialiaClient client = new OficialiaClient(new ServiceCall("Oficialía", oficialia.url(), "k"));
            assertTrue(client.caseFile("DE-2026-12-99999").isEmpty());
            assertEquals("/api/v1/case-files/DE-2026-12-99999", oficialia.last().pathAndQuery());
        }
        try (FakeService oficialia = new FakeService().answering(500, "{}")) {
            OficialiaClient client = new OficialiaClient(new ServiceCall("Oficialía", oficialia.url(), "k"));
            assertThrows(ServiceException.class, () -> client.caseFile("DE-2026-12-00431"));
        }
    }

    @Test
    void sendsTheExpertRequestWithItsKeyAndTheCodeOfTheSubjectMatter() throws Exception {
        try (FakeService peritos = new FakeService().answering(201, "{\"data\":{\"folio\":\"PER-2026-0001\","
                + "\"status\":\"ASSIGNED\",\"statusLabel\":\"Asignada\",\"report\":null}}")) {
            ExpertRequest request = new ExpertRequest(7, 3, "DE-2026-12-00431", "Familiar", "key-1", "Psicología",
                "Valorar al menor", "Ana Pérez", LocalDateTime.now(), null, ExpertRequest.NOT_SENT, null, null, null,
                false);

            PeritosClient.Status status = new PeritosClient(new ServiceCall("Peritos", peritos.url(), "k-per"))
                .send(request);

            assertEquals("PER-2026-0001", status.folio());
            assertEquals("Asignada", status.statusLabel());
            assertNull(status.report());
            assertEquals("POST", peritos.last().method());
            assertEquals("/api/v1/expert-requests", peritos.last().pathAndQuery());
            assertEquals("k-per", peritos.last().header("X-Api-Key"));
            JsonNode body = ApiJson.MAPPER.readTree(peritos.last().body());
            assertEquals("key-1", body.path("idempotencyKey").asString());
            assertEquals("7", body.path("sourceRequestId").asString());
            assertEquals("FAM", body.path("subjectMatter").asString());
            assertEquals("Psicología", body.path("specialty").asString());
        }
    }

    @Test
    void readsTheReportOnceTheExpertIssuedItAndConfirmsIt() throws Exception {
        try (FakeService peritos = new FakeService()
                .route("GET /api/v1/expert-requests/", 200, "{\"data\":{\"folio\":\"PER-2026-0001\","
                    + "\"status\":\"CONCLUDED\",\"statusLabel\":\"Concluida\",\"report\":{\"issuedAt\":"
                    + "\"2026-12-03T10:15:00\",\"methodology\":\"Entrevista\",\"answers\":null,"
                    + "\"conclusion\":\"Apto\"}}}")
                .route("POST /api/v1/expert-requests/", 200, "{\"data\":{}}")) {
            PeritosClient client = new PeritosClient(new ServiceCall("Peritos", peritos.url(), "k"));

            PeritosClient.Status status = client.status("PER-2026-0001");
            client.confirmReport("PER-2026-0001");

            assertEquals(LocalDateTime.of(2026, 12, 3, 10, 15), status.report().issuedAt());
            assertEquals("Apto", status.report().conclusion());
            assertNull(status.report().answers());
            assertEquals("/api/v1/expert-requests/PER-2026-0001/report-receipt", peritos.last().pathAndQuery());
        }
    }

    @Test
    void readsTheSpecialtyCatalogByBranch() throws Exception {
        try (FakeService peritos = new FakeService().answering(200, "{\"data\":[{\"branch\":\"Salud\","
                + "\"specialties\":[\"Psicología\",\"Psiquiatría\"]}],\"count\":1}")) {
            List<PeritosClient.Branch> branches = new PeritosClient(new ServiceCall("Peritos", peritos.url(), "k"))
                .specialties();

            assertEquals(List.of(new PeritosClient.Branch("Salud", List.of("Psicología", "Psiquiatría"))), branches);
        }
    }

    @Test
    void aServiceThatDoesNotAnswerOrRefusesIsAServiceException() throws Exception {
        try (FakeService peritos = new FakeService().answering(401,
                "{\"error\":{\"code\":\"INVALID_CREDENTIALS\",\"message\":\"x\",\"details\":[]}}")) {
            ServiceException e = assertThrows(ServiceException.class,
                () -> new ServiceCall("Peritos", peritos.url(), "mala").get("/api/v1/specialties"));
            assertEquals(401, e.getStatus());
            assertEquals("INVALID_CREDENTIALS", e.getErrorCode());
        }
        ServiceException e = assertThrows(ServiceException.class,
            () -> new ServiceCall("Peritos", "http://127.0.0.1:9", "k").get("/api/v1/specialties"));
        assertEquals(0, e.getStatus());
    }

    @Test
    void theClientsExistOnlyWhenTheirUrlIsSet() {
        assertTrue(ServiceCall.fromEnvironment("Peritos", "PERITOS", name -> null).isEmpty());
        assertTrue(ServiceCall.fromEnvironment("Peritos", "PERITOS",
            Map.of("PERITOS_API_URL", "http://peritos/", "PERITOS_API_KEY", "k")::get).isPresent());
    }

    @Test
    void mapsTheSubjectMatterNamesToTheCodesOfOficialia() {
        assertEquals("CIV", PeritosClient.matterCode("Civil"));
        assertEquals("FAM", PeritosClient.matterCode("familiar"));
        assertEquals("MER", PeritosClient.matterCode("Mercantil"));
        assertEquals("PEN", PeritosClient.matterCode("PEN"));
    }
}
