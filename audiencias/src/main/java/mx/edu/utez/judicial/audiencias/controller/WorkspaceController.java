package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.board.CaseBoardDao;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao.AuditEntry;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao.CaseDetail;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao.DocumentEntry;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao.OutcomeEntry;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao.RescheduleEntry;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao.VerbatimEntry;
import mx.edu.utez.judicial.audiencias.security.AuthSession;
import mx.edu.utez.judicial.audiencias.security.CsrfTokens;
import mx.edu.utez.judicial.audiencias.security.SessionUser;
import mx.edu.utez.judicial.audiencias.service.VerbatimPdfBuilder;
import mx.edu.utez.judicial.common.api.ApiJson;

/**
 * Full workspace state and mutations for a case file's hearing screen ({@code /audiencia-detalle}):
 * <ul>
 *   <li>{@code GET ?expediente=...} returns case details, timeline, documents, verbatim, outcome, reschedule request,
 *       and audit trail.</li>
 *   <li>{@code POST action=saveVerbatim|saveOutcome|requestReschedule} persists changes to MySQL and records the audit
 *       trail.</li>
 * </ul>
 */
@WebServlet("/audiencia-detalle")
public class WorkspaceController extends HttpServlet {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy · hh:mm a");
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");
    private static final Map<String, String> OUTCOME_LABELS = Map.of(
        "total", "Acuerdo total",
        "parcial", "Acuerdo parcial",
        "sin_acuerdo", "Sin acuerdo",
        "inconclusa", "Audiencia inconclusa"
    );

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Optional<SessionUser> user = AuthSession.current(request);
        if (user.isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_UNAUTHORIZED, "Sesión no iniciada.");
            return;
        }
        if (HearingsDaos.database().isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "La base de datos no está configurada.");
            return;
        }
        CaseDetail detail = loadAccessibleCase(request.getParameter("expediente"), user.get(), response);
        if (detail == null) {
            return;
        }
        JdbcWorkspaceDao workspace = new JdbcWorkspaceDao(HearingsDaos.database().get());
        BoardJson.send(response, HttpServletResponse.SC_OK, buildPayload(workspace, detail));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        Optional<SessionUser> user = AuthSession.current(request);
        if (user.isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_UNAUTHORIZED, "Sesión no iniciada.");
            return;
        }
        if (!CsrfTokens.isValid(request)) {
            BoardJson.error(response, HttpServletResponse.SC_FORBIDDEN,
                "La sesión de la página caducó. Recarga la página e inténtalo de nuevo.");
            return;
        }
        if (HearingsDaos.database().isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "La base de datos no está configurada.");
            return;
        }
        CaseDetail detail = loadAccessibleCase(request.getParameter("expediente"), user.get(), response);
        if (detail == null) {
            return;
        }

        JdbcWorkspaceDao workspace = new JdbcWorkspaceDao(HearingsDaos.database().get());
        String action = trim(request.getParameter("action"));
        switch (action) {
            case "saveVerbatim" -> handleSaveVerbatim(request, response, workspace, detail, user.get());
            case "downloadVerbatimPdf" -> handleDownloadVerbatimPdf(request, response, workspace, detail);
            case "saveOutcome" -> handleSaveOutcome(request, response, workspace, detail, user.get());
            case "requestReschedule" -> handleRequestReschedule(request, response, workspace, detail, user.get());
            default -> BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Acción no válida.");
        }
    }

    private static void handleSaveVerbatim(HttpServletRequest request, HttpServletResponse response,
                                           JdbcWorkspaceDao workspace, CaseDetail detail, SessionUser user)
        throws IOException {
        if (!detail.open()) {
            BoardJson.error(response, HttpServletResponse.SC_CONFLICT, "El expediente ya está cerrado.");
            return;
        }
        String content = request.getParameter("content");
        if (content == null || content.trim().isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST,
                "Escribe el contenido del documento verbatim antes de guardar.");
            return;
        }
        VerbatimEntry saved = workspace.saveVerbatim(detail.caseId(), content, "DRAFT", user.getFullName());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("message", "Borrador guardado (versión " + saved.version() + ").");
        body.put("verbatim", toVerbatimJson(saved));
        body.put("audit", toAuditList(workspace.findAuditLog(detail.caseId())));
        BoardJson.send(response, HttpServletResponse.SC_OK, body);
    }

    private static void handleDownloadVerbatimPdf(HttpServletRequest request, HttpServletResponse response,
                                                  JdbcWorkspaceDao workspace, CaseDetail detail) throws IOException {
        String content = request.getParameter("content");
        if (content == null || content.isBlank()) {
            content = workspace.findVerbatim(detail.caseId()).map(VerbatimEntry::content).orElse("");
        }
        String subtitle = detail.caseNumber() + " · "
            + (detail.plaintiff() == null ? "Reservado / Anónimo" : detail.plaintiff()) + " vs "
            + (detail.defendant() == null ? "Por determinar" : detail.defendant()) + " · Juzgado " + detail.courtCode();
        byte[] pdf = VerbatimPdfBuilder.build(detail.caseNumber(), subtitle, content);
        String fileName = "Verbatim_" + detail.caseNumber().replaceAll("[^A-Za-z0-9_-]+", "_") + ".pdf";
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
        response.setHeader("Cache-Control", "no-store");
        response.setContentLength(pdf.length);
        response.getOutputStream().write(pdf);
    }

    private static void handleSaveOutcome(HttpServletRequest request, HttpServletResponse response,
                                          JdbcWorkspaceDao workspace, CaseDetail detail, SessionUser user)
        throws IOException {
        if (!detail.open()) {
            BoardJson.error(response, HttpServletResponse.SC_CONFLICT, "El expediente ya está cerrado.");
            return;
        }
        String type = trim(request.getParameter("outcomeType"));
        String label = OUTCOME_LABELS.get(type);
        if (label == null) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Selecciona un resultado de la audiencia.");
            return;
        }
        String description = trim(request.getParameter("description"));
        if (description.isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Describe el término o resultado.");
            return;
        }
        OutcomeEntry saved = workspace.saveOutcome(detail.caseId(), type, label, description, user.getFullName());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("message", "Resultado de la audiencia guardado correctamente.");
        body.put("outcome", toOutcomeJson(saved));
        body.put("audit", toAuditList(workspace.findAuditLog(detail.caseId())));
        body.put("timeline", buildTimeline(detail, Optional.of(saved)));
        BoardJson.send(response, HttpServletResponse.SC_OK, body);
    }

    private static void handleRequestReschedule(HttpServletRequest request, HttpServletResponse response,
                                                JdbcWorkspaceDao workspace, CaseDetail detail, SessionUser user)
        throws IOException {
        if (!detail.open()) {
            BoardJson.error(response, HttpServletResponse.SC_CONFLICT, "El expediente ya está cerrado.");
            return;
        }
        String hearingType = trim(request.getParameter("hearingType"));
        if (hearingType.isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Indica el tipo de audiencia.");
            return;
        }
        LocalDateTime proposed;
        try {
            proposed = LocalDate.parse(trim(request.getParameter("fecha")))
                .atTime(LocalTime.parse(trim(request.getParameter("hora"))));
        } catch (DateTimeParseException | NullPointerException e) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST,
                "Indica la fecha y la hora propuestas para la nueva audiencia.");
            return;
        }
        if (proposed.isBefore(LocalDateTime.now())) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST,
                "La fecha propuesta no puede quedar en el pasado.");
            return;
        }
        RescheduleEntry saved = workspace.requestReschedule(
            detail.caseId(), detail.caseNumber(), hearingType, proposed, user.getFullName());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("message", "Solicitud enviada a Agendamiento (Por reagendar).");
        body.put("reschedule", toRescheduleJson(saved));
        body.put("audit", toAuditList(workspace.findAuditLog(detail.caseId())));
        BoardJson.send(response, HttpServletResponse.SC_OK, body);
    }

    static CaseDetail loadAccessibleCase(String caseNumber, SessionUser user, HttpServletResponse response)
        throws IOException {
        String number = trim(caseNumber);
        if (number.isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Falta el número de expediente.");
            return null;
        }
        var db = HearingsDaos.database().orElseThrow();
        CaseBoardDao board = new CaseBoardDao(db);
        JdbcWorkspaceDao workspace = new JdbcWorkspaceDao(db);
        Optional<CaseDetail> found = workspace.findCaseDetail(number);
        if (found.isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_NOT_FOUND, "No existe el expediente " + number + ".");
            return null;
        }
        CaseBoardDao.Scope scope = board.scopeOf(user.getId());
        if (!workspace.isCaseAccessible(found.get(), scope, user.isAdmin())) {
            BoardJson.error(response, HttpServletResponse.SC_FORBIDDEN, "No tienes acceso a este expediente.");
            return null;
        }
        return found.get();
    }

    static Map<String, Object> buildPayload(JdbcWorkspaceDao workspace, CaseDetail detail) {
        Optional<VerbatimEntry> verbatim = workspace.findVerbatim(detail.caseId());
        Optional<OutcomeEntry> outcome = workspace.findOutcome(detail.caseId());
        Optional<RescheduleEntry> reschedule = workspace.findPendingReschedule(detail.caseId());
        List<DocumentEntry> documents = workspace.findDocuments(detail.caseId());
        List<AuditEntry> audit = workspace.findAuditLog(detail.caseId());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("case", toCaseJson(detail));
        body.put("timeline", buildTimeline(detail, outcome));
        body.put("verbatim", verbatim.map(WorkspaceController::toVerbatimJson).orElse(null));
        body.put("outcome", outcome.map(WorkspaceController::toOutcomeJson).orElse(null));
        body.put("reschedule", reschedule.map(WorkspaceController::toRescheduleJson).orElse(null));
        body.put("documents", toDocumentList(documents));
        body.put("audit", toAuditList(audit));
        return body;
    }

    private static Map<String, Object> toCaseJson(CaseDetail d) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", d.caseId());
        json.put("expediente", d.caseNumber());
        json.put("juzgado", "Juzgado " + d.courtCode());
        json.put("materia", d.matter());
        json.put("mesa", d.deskName() == null ? "Sin mesa" : d.deskName());
        json.put("actor", d.plaintiff() == null ? "Reservado / Anónimo" : d.plaintiff());
        json.put("demandado", d.defendant() == null ? "Por determinar" : d.defendant());
        json.put("recepcion", d.receivedDate() == null ? "—" : DAY.format(d.receivedDate()));
        json.put("fecha", d.hearingAt() == null ? "Por programar" : DAY.format(d.hearingAt()));
        json.put("hora", d.hearingAt() == null ? "—" : HOUR.format(d.hearingAt()) + " hrs");
        json.put("sala", d.courtroom() == null ? "Por asignar" : d.courtroom());
        json.put("estatus", !d.open() || "COMPLETED".equals(d.hearingStatus()) ? "Concluida"
            : "IN_PROGRESS".equals(d.hearingStatus()) ? "En curso"
            : d.hearingAt() != null ? "Próxima" : "Por programar");
        json.put("abierto", d.open());
        json.put("closedAt", d.closedAt() == null ? null : DAY_TIME.format(d.closedAt()));
        json.put("compiledUrl", d.compiledUrl());
        json.put("compiledAt", d.compiledAt() == null ? null : DAY_TIME.format(d.compiledAt()));
        return json;
    }

    private static List<Map<String, Object>> buildTimeline(CaseDetail detail, Optional<OutcomeEntry> outcome) {
        List<Map<String, Object>> steps = new ArrayList<>();
        String receivedDate = detail.receivedDate() != null ? DAY.format(detail.receivedDate())
            : (detail.createdAt() != null ? DAY.format(detail.createdAt()) : "Registrado");
        steps.add(step("Expediente recibido", receivedDate, "complete", null));

        boolean scheduled = detail.hearingAt() != null;
        steps.add(step("Audiencia agendada",
            scheduled ? DAY.format(detail.hearingAt()) + " · " + HOUR.format(detail.hearingAt()) + " hrs" : "Pendiente",
            scheduled ? "complete" : "current",
            scheduled ? null : "Por agendar"));

        boolean closed = !detail.open() || detail.closedAt() != null;
        if (outcome.isPresent()) {
            steps.add(step("Resultado de audiencia",
                outcome.get().outcomeLabel() + " · " + DAY.format(outcome.get().recordedAt()),
                "complete", null));
        } else {
            steps.add(step("Audiencia y acta",
                scheduled ? DAY.format(detail.hearingAt()) : "Pendiente",
                scheduled ? (closed ? "complete" : "current") : "pending",
                scheduled && !closed ? "En seguimiento" : null));
        }

        steps.add(step("Resolución final",
            closed && detail.closedAt() != null ? DAY.format(detail.closedAt()) : "Pendiente",
            closed ? "complete" : (outcome.isPresent() ? "current" : "pending"),
            closed ? "Cerrado" : null));
        return steps;
    }

    private static Map<String, Object> step(String title, String date, String state, String tag) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("title", title);
        m.put("date", date);
        m.put("state", state);
        m.put("tag", tag);
        return m;
    }

    static Map<String, Object> toVerbatimJson(VerbatimEntry v) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("content", v.content());
        m.put("version", v.version());
        m.put("status", v.status());
        m.put("updatedBy", v.updatedBy());
        m.put("updatedAt", v.updatedAt() == null ? "" : DAY_TIME.format(v.updatedAt()));
        return m;
    }

    static Map<String, Object> toOutcomeJson(OutcomeEntry o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("outcomeType", o.outcomeType());
        m.put("outcomeLabel", o.outcomeLabel());
        m.put("description", o.description());
        m.put("recordedBy", o.recordedBy());
        m.put("recordedAt", o.recordedAt() == null ? "" : DAY_TIME.format(o.recordedAt()));
        return m;
    }

    static Map<String, Object> toRescheduleJson(RescheduleEntry r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.id());
        m.put("hearingType", r.hearingType());
        m.put("fecha", r.requestedDate() == null ? "" : r.requestedDate().toLocalDate().toString());
        m.put("hora", r.requestedDate() == null ? "" : HOUR.format(r.requestedDate()));
        m.put("requestedDateDisplay", r.requestedDate() == null ? "" : DAY_TIME.format(r.requestedDate()));
        m.put("status", r.status());
        m.put("requestedBy", r.requestedBy());
        m.put("requestedAt", r.requestedAt() == null ? "" : DAY_TIME.format(r.requestedAt()));
        return m;
    }

    static List<Map<String, Object>> toDocumentList(List<DocumentEntry> docs) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (DocumentEntry d : docs) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.id());
            m.put("docKind", d.docKind());
            m.put("description", d.description());
            m.put("fileName", d.fileName());
            m.put("fileSize", d.fileSize());
            m.put("uploadedBy", d.uploadedBy());
            m.put("uploadedAt", d.uploadedAt() == null ? "" : DAY.format(d.uploadedAt()));
            m.put("uploadedAtFull", d.uploadedAt() == null ? "" : DAY_TIME.format(d.uploadedAt()));
            m.put("hasFile", d.storagePath() != null && !d.storagePath().isBlank());
            m.put("url", d.url());
            out.add(m);
        }
        return out;
    }

    static List<Map<String, Object>> toAuditList(List<AuditEntry> entries) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (AuditEntry e : entries) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.id());
            m.put("date", e.occurredAt() == null ? "" : DAY.format(e.occurredAt()));
            m.put("time", e.occurredAt() == null ? "" : DateTimeFormatter.ofPattern("hh:mm a").format(e.occurredAt()));
            m.put("actor", e.actorName());
            m.put("action", e.action());
            m.put("detail", e.detail());
            out.add(m);
        }
        return out;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
