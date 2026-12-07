package mx.edu.utez.judicial.audiencias.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.audiencias.client.PeritosClient;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.expert.ExpertRequestDao;
import mx.edu.utez.judicial.audiencias.dao.expert.JdbcExpertRequestDao;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao;
import mx.edu.utez.judicial.audiencias.filter.ApiKeyFilter;
import mx.edu.utez.judicial.audiencias.model.expert.ExpertRequest;
import mx.edu.utez.judicial.audiencias.service.CaseDocumentService;
import mx.edu.utez.judicial.audiencias.service.ExpertReportStorageService;
import mx.edu.utez.judicial.audiencias.service.ExpertReportStorageService.EvidenceUpload;
import mx.edu.utez.judicial.common.api.ApiError;
import mx.edu.utez.judicial.common.api.ApiJson;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

/**
 * {@code POST /api/v1/expert-reports} (protected by {@link ApiKeyFilter} with {@code X-Api-Key}):
 * receives the issued report (and optional Base64 PDF evidences) from Peritos for an existing expert request,
 * updates the request status, and stores the result inside the case file ({@code case_documents}).
 */
@WebServlet("/api/v1/expert-reports")
public class ExpertReportApiController extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ExpertReportApiController.class.getName());
    private static final int MAX_EVIDENCES = 10;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String caller = (String) request.getAttribute(ApiKeyFilter.API_CLIENT);
        if (caller != null && !caller.isEmpty() && !"peritos".equals(caller)) {
            error(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN",
                "Only Peritos (the key named peritos in AUDIENCIAS_API_KEYS) may submit expert reports.");
            return;
        }
        if (HearingsDaos.database().isEmpty()) {
            error(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE",
                "AUDIENCIAS_DB_URL is not configured.");
            return;
        }

        request.setCharacterEncoding("UTF-8");
        JsonNode body;
        try {
            body = ApiJson.MAPPER.readTree(request.getReader());
        } catch (JacksonException e) {
            error(response, HttpServletResponse.SC_BAD_REQUEST, "INVALID_JSON", "The body must be a JSON object.");
            return;
        }

        String folio = text(body, "folio");
        String caseFileNumber = text(body, "caseFileNumber");
        String methodology = text(body, "methodology");
        String answers = text(body, "answers");
        String conclusion = text(body, "conclusion");
        if (folio == null || folio.isBlank()) {
            error(response, 422, "VALIDATION_ERROR", "folio is required.");
            return;
        }
        if (conclusion == null || conclusion.isBlank()) {
            error(response, 422, "VALIDATION_ERROR", "conclusion is required.");
            return;
        }

        LocalDateTime issuedAt;
        String rawIssuedAt = text(body, "issuedAt");
        if (rawIssuedAt == null || rawIssuedAt.isBlank()) {
            issuedAt = LocalDateTime.now().withNano(0);
        } else {
            try {
                issuedAt = LocalDateTime.parse(rawIssuedAt.trim());
            } catch (DateTimeParseException e) {
                error(response, 422, "VALIDATION_ERROR", "issuedAt must be an ISO-8601 date-time.");
                return;
            }
        }

        List<EvidenceUpload> evidences;
        try {
            evidences = parseEvidences(body.path("evidences"));
        } catch (IllegalArgumentException e) {
            error(response, 422, "VALIDATION_ERROR", e.getMessage());
            return;
        }

        var db = HearingsDaos.database().get();
        ExpertRequestDao requests = new JdbcExpertRequestDao(db);
        try {
            Optional<ExpertRequest> found = requests.findByFolio(folio.trim());
            if (found.isEmpty()) {
                error(response, HttpServletResponse.SC_NOT_FOUND, "EXPERT_REQUEST_NOT_FOUND",
                    "No expert request has the folio " + folio.trim() + ".");
                return;
            }
            ExpertRequest existing = found.get();
            if (caseFileNumber != null && !caseFileNumber.isBlank()
                    && !caseFileNumber.trim().equals(existing.caseNumber())) {
                error(response, HttpServletResponse.SC_CONFLICT, "CASE_NUMBER_MISMATCH",
                    "The folio " + existing.folio() + " belongs to case " + existing.caseNumber() + ".");
                return;
            }

            ExpertRequest.ExpertReport report = new ExpertRequest.ExpertReport(issuedAt, methodology, answers, conclusion);
            requests.saveStatus(existing.id(), new PeritosClient.Status(existing.folio(), "CONCLUDED", "Concluida", report));
            requests.markReportConfirmed(existing.id());

            ExpertReportStorageService storage = new ExpertReportStorageService(
                new JdbcWorkspaceDao(db), new CaseDocumentService());
            List<Integer> documentIds = storage.attachToCaseFile(existing, report, evidences, "Peritos");

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("folio", existing.folio());
            data.put("caseFileNumber", existing.caseNumber());
            data.put("status", "CONCLUDED");
            data.put("delivered", true);
            data.put("documentIds", documentIds);

            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(ApiJson.write(Map.of("data", data)));
        } catch (IllegalArgumentException e) {
            error(response, 422, "VALIDATION_ERROR", e.getMessage());
        } catch (DataAccessException e) {
            LOG.log(Level.SEVERE, "Database error in POST /api/v1/expert-reports", e);
            error(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "DATABASE_UNAVAILABLE",
                "Could not access the database. Please try again later.");
        }
    }

    private static List<EvidenceUpload> parseEvidences(JsonNode node) {
        if (node.isMissingNode() || node.isNull()) {
            return List.of();
        }
        if (!node.isArray()) {
            throw new IllegalArgumentException("evidences must be an array.");
        }
        if (node.size() > MAX_EVIDENCES) {
            throw new IllegalArgumentException("At most " + MAX_EVIDENCES + " PDF evidences are allowed.");
        }
        List<EvidenceUpload> list = new ArrayList<>();
        for (JsonNode item : node) {
            String fileName = text(item, "fileName");
            String base64 = text(item, "contentBase64");
            if (fileName == null || fileName.isBlank() || base64 == null || base64.isBlank()) {
                throw new IllegalArgumentException("Each evidence needs fileName and contentBase64.");
            }
            byte[] bytes;
            try {
                bytes = Base64.getDecoder().decode(base64.trim());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(fileName + ": contentBase64 is not valid Base64.");
            }
            String problem = CaseDocumentService.problemWith(fileName, bytes);
            if (problem != null) {
                throw new IllegalArgumentException(fileName + ": " + problem);
            }
            list.add(new EvidenceUpload(fileName, bytes));
        }
        return list;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asString();
    }

    private static void error(HttpServletResponse response, int status, String code, String message)
        throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(ApiJson.write(ApiError.of(code, message)));
    }
}
