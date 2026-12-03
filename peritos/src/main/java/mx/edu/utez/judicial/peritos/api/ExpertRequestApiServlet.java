package mx.edu.utez.judicial.peritos.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.peritos.dao.ExpertRequestFolio;
import mx.edu.utez.judicial.peritos.filter.ApiKeyFilter;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestSubmission;
import mx.edu.utez.judicial.peritos.service.RequestIntakeService;
import tools.jackson.core.JacksonException;

@WebServlet("/api/v1/expert-requests/*")
public class ExpertRequestApiServlet extends HttpServlet {

    private final RequestIntakeService intakeService;

    public ExpertRequestApiServlet() {
        this(new RequestIntakeService());
    }

    ExpertRequestApiServlet(RequestIntakeService intakeService) {
        this.intakeService = intakeService;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getPathInfo();
        if (path != null && !path.equals("/")) {
            ApiResponses.error(response, HttpServletResponse.SC_METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
                "Send new requests to /api/v1/expert-requests.");
            return;
        }
        RequestSubmission submission;
        try {
            request.setCharacterEncoding("UTF-8");
            submission = ApiJson.MAPPER.readValue(request.getReader(), RequestSubmission.class);
        } catch (JacksonException e) {
            ApiResponses.error(response, HttpServletResponse.SC_BAD_REQUEST, "INVALID_JSON",
                "The body must be a JSON object.");
            return;
        }
        RequestIntakeService.Intake intake = intakeService.receive(submission,
            (String) request.getAttribute(ApiKeyFilter.API_CLIENT));
        if (!intake.isAccepted()) {
            ApiResponses.error(response, HttpServletResponse.SC_BAD_REQUEST, "INVALID_REQUEST",
                "The expert request has invalid fields.", intake.errors());
            return;
        }
        int status = intake.created() ? HttpServletResponse.SC_CREATED : HttpServletResponse.SC_OK;
        if (intake.created()) {
            response.setHeader("Location", request.getContextPath() + "/api/v1/expert-requests/"
                + intake.request().getFolio());
        }
        ApiResponses.write(response, status, Map.of("data", toJson(intake.request())));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getPathInfo();
        String folio = path == null ? "" : path.replaceFirst("^/", "");
        if (!ExpertRequestFolio.FORMAT.matcher(folio).matches()) {
            ApiResponses.error(response, HttpServletResponse.SC_BAD_REQUEST, "INVALID_FOLIO",
                "The folio must look like PER-2026-0001.");
            return;
        }
        Optional<ExpertRequest> found = intakeService.findByFolio(folio);
        if (found.isEmpty()) {
            ApiResponses.error(response, HttpServletResponse.SC_NOT_FOUND, "EXPERT_REQUEST_NOT_FOUND",
                "No expert request has the folio " + folio + ".");
            return;
        }
        ApiResponses.write(response, HttpServletResponse.SC_OK, Map.of("data", toJson(found.get())));
    }

    static Map<String, Object> toJson(ExpertRequest request) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("folio", request.getFolio());
        json.put("sourceRequestId", request.getSourceRequestId());
        json.put("caseFileNumber", request.getCaseFileNumber());
        json.put("subjectMatter", request.getSubject().name());
        json.put("specialty", request.getSpecialty());
        json.put("status", request.getStatus().name());
        json.put("statusLabel", request.getStatus().getLabel());
        json.put("expertAssigned", request.isAssigned());
        json.put("receivedAt", request.getReceivedAt().withNano(0).toString());
        json.put("annexCount", request.getAnnexes().size());
        return json;
    }
}
