package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao;
import mx.edu.utez.judicial.audiencias.model.expert.ExpertRequest;
import mx.edu.utez.judicial.audiencias.security.AuthSession;
import mx.edu.utez.judicial.audiencias.security.SessionUser;
import mx.edu.utez.judicial.audiencias.service.ExpertRequestService;
import mx.edu.utez.judicial.audiencias.service.Integrations;
import mx.edu.utez.judicial.common.api.ApiJson;

/**
 * JSON for the "Peritaje" tab of a hearing (fetch from the browser, with the session):
 * GET /peritajes?expediente=DE-2026-12-00431 lists the requests of the case file with the specialty catalog, and
 * POST /peritajes (expediente, specialty, justification) asks Peritos for a new one.
 */
@WebServlet("/peritajes")
public class ExpertRequestController extends HttpServlet {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm a");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Optional<ExpertRequestService> service = requestService(request, response);
        if (service.isEmpty()) {
            return;
        }
        String caseNumber = request.getParameter("expediente");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("requests", caseNumber == null || caseNumber.isBlank() ? List.of()
            : service.get().forCase(caseNumber).stream().map(ExpertRequestController::toJson).toList());
        body.put("specialties", service.get().specialties());
        write(response, HttpServletResponse.SC_OK, body);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        Optional<ExpertRequestService> service = requestService(request, response);
        if (service.isEmpty()) {
            return;
        }
        SessionUser user = AuthSession.current(request).orElseThrow();
        ExpertRequestService.Outcome outcome = service.get().request(request.getParameter("expediente"),
            request.getParameter("specialty"), request.getParameter("justification"), user.getFullName());
        if (!outcome.isAccepted()) {
            write(response, HttpServletResponse.SC_BAD_REQUEST, Map.of("errors", outcome.errors()));
            return;
        }
        HearingsDaos.database().ifPresent(db -> {
            JdbcWorkspaceDao workspace = new JdbcWorkspaceDao(db);
            workspace.logAudit(outcome.request().caseId(), user.getFullName(), "Solicitar peritaje",
                "Solicitó peritaje de " + outcome.request().specialty());
            workspace.notifyUsersForCase(outcome.request().caseId(), outcome.request().caseNumber(),
                "EXPERT_REQUESTED", "Peritaje solicitado",
                "Se solicitó un peritaje de " + outcome.request().specialty() + " para "
                + outcome.request().caseNumber() + ".");
        });
        write(response, HttpServletResponse.SC_CREATED, Map.of("request", toJson(outcome.request())));
    }

    /** Empty after answering 401 (no session) or 503 (no database). */
    private static Optional<ExpertRequestService> requestService(HttpServletRequest request, HttpServletResponse response)
        throws IOException {
        if (AuthSession.current(request).isEmpty()) {
            write(response, HttpServletResponse.SC_UNAUTHORIZED, Map.of("message", "Tu sesión terminó; vuelve a entrar."));
            return Optional.empty();
        }
        Optional<ExpertRequestService> service = Integrations.expertRequests();
        if (service.isEmpty()) {
            write(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                Map.of("message", "La base de datos de Audiencias no está configurada."));
        }
        return service;
    }

    static Map<String, Object> toJson(ExpertRequest request) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", request.id());
        json.put("folio", request.folio());
        json.put("caseNumber", request.caseNumber());
        json.put("matter", request.matter());
        json.put("specialty", request.specialty());
        json.put("justification", request.justification());
        json.put("requestedBy", request.requestedBy());
        json.put("date", request.createdAt() == null ? null : request.createdAt().format(DATE));
        json.put("time", request.createdAt() == null ? null : request.createdAt().format(TIME));
        json.put("status", request.status());
        json.put("statusLabel", label(request));
        json.put("lastError", request.lastError());
        if (request.hasReport()) {
            Map<String, Object> report = new LinkedHashMap<>();
            report.put("issuedAt", request.report().issuedAt().format(DATE) + " "
                + request.report().issuedAt().format(TIME));
            report.put("methodology", request.report().methodology());
            report.put("answers", request.report().answers());
            report.put("conclusion", request.report().conclusion());
            json.put("report", report);
        } else {
            json.put("report", null);
        }
        return json;
    }

    private static String label(ExpertRequest request) {
        if (ExpertRequest.NOT_SENT.equals(request.status()) || ExpertRequest.SEND_ERROR.equals(request.status())) {
            return "Pendiente de envío a Peritos";
        }
        return request.statusLabel() == null ? request.status() : request.statusLabel();
    }

    private static void write(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(ApiJson.write(body));
    }
}
