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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.board.CaseBoardDao;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao;
import mx.edu.utez.judicial.audiencias.security.AuthSession;
import mx.edu.utez.judicial.audiencias.security.CsrfTokens;
import mx.edu.utez.judicial.audiencias.security.SessionUser;
import mx.edu.utez.judicial.audiencias.service.Integrations;

/**
 * /casos: the case files of the signed-in user with their hearing (GET), and scheduling a hearing
 * (POST action=schedule, expediente, fecha yyyy-MM-dd, hora HH:mm, sala). Reading first brings the new case files
 * from Oficialía, at most every 15 seconds, so a case file admitted there shows up when the list is refreshed.
 */
@WebServlet("/casos")
public class CaseBoardController extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(CaseBoardController.class.getName());
    private static final long IMPORT_EVERY_MILLIS = 15_000;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String[] MONTHS = {"ene.", "feb.", "mar.", "abr.", "may.", "jun.", "jul.", "ago.", "sep.", "oct.",
        "nov.", "dic."};
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");
    private static volatile long lastImport;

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
        importSoon();
        CaseBoardDao board = new CaseBoardDao(HearingsDaos.database().get());
        JdbcWorkspaceDao workspace = new JdbcWorkspaceDao(HearingsDaos.database().get());
        CaseBoardDao.Scope scope = board.scopeOf(user.get().getId());
        List<Map<String, Object>> rows = board.casesFor(scope, user.get().isAdmin()).stream()
            .map(CaseBoardController::toJson).toList();
        int openExpertsCount = board.countOpenExpertRequests(scope, user.get().isAdmin());
        long unreadNotifications = workspace.findNotifications(user.get().getId()).stream()
            .filter(n -> !n.read()).count();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("cases", rows);
        body.put("openExpertsCount", openExpertsCount);
        body.put("unreadNotifications", unreadNotifications);
        body.put("deskName", scope.deskName());
        body.put("courtCode", scope.courtCode());
        BoardJson.send(response, HttpServletResponse.SC_OK, body);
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
        if (!"schedule".equals(request.getParameter("action"))) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Acción no válida.");
            return;
        }
        CaseBoardDao board = new CaseBoardDao(HearingsDaos.database().orElseThrow());
        String number = trim(request.getParameter("expediente"));
        Optional<CaseBoardDao.CaseRow> found = board.findCase(number);
        CaseBoardDao.Scope scope = board.scopeOf(user.get().getId());
        if (found.isEmpty() || (scope.courtCode() != null && !scope.courtCode().equals(found.get().courtCode()))) {
            BoardJson.error(response, HttpServletResponse.SC_NOT_FOUND, "El expediente no existe en su juzgado.");
            return;
        }
        if (!found.get().open()) {
            BoardJson.error(response, HttpServletResponse.SC_CONFLICT, "El expediente ya está cerrado.");
            return;
        }
        LocalDateTime at;
        try {
            at = LocalDate.parse(trim(request.getParameter("fecha"))).atTime(LocalTime.parse(trim(request.getParameter("hora"))));
        } catch (DateTimeParseException | NullPointerException e) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Indique la fecha y la hora de la audiencia.");
            return;
        }
        if (at.isBefore(LocalDateTime.now())) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "La audiencia no puede quedar en el pasado.");
            return;
        }
        String courtroom = trim(request.getParameter("sala"));
        String cleanRoom = courtroom == null || courtroom.isEmpty() ? null : courtroom;
        board.schedule(found.get(), at, cleanRoom, user.get().getId());
        JdbcWorkspaceDao workspace = new JdbcWorkspaceDao(HearingsDaos.database().orElseThrow());
        String actionLabel = found.get().reschedulePending() || found.get().hearingAt() != null
            ? "Reagendar audiencia" : "Agendar audiencia";
        String whenLabel = DAY.format(at) + " a las " + HOUR.format(at)
            + (cleanRoom == null ? "" : " en " + cleanRoom);
        workspace.logAudit(found.get().caseId(), user.get().getFullName(), actionLabel,
            "Audiencia programada para el " + whenLabel);
        workspace.notifyUsersForCase(found.get().caseId(), found.get().caseNumber(), "HEARING_SCHEDULED",
            actionLabel, "La audiencia del expediente " + found.get().caseNumber() + " quedó para el " + whenLabel + ".");
        BoardJson.send(response, HttpServletResponse.SC_OK, Map.of("ok", true,
            "message", "Audiencia programada para el " + DAY.format(at) + " a las " + HOUR.format(at) + "."));
    }

    /** Brings the new case files from Oficialía, at most every 15 seconds; a failure only leaves a log line. */
    private static void importSoon() {
        long now = System.currentTimeMillis();
        if (now - lastImport < IMPORT_EVERY_MILLIS) {
            return;
        }
        lastImport = now;
        Integrations.cases().ifPresent(cases -> {
            try {
                cases.importAll();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Could not import the case files from Oficialía", e);
            }
        });
    }

    private static Map<String, Object> toJson(CaseBoardDao.CaseRow row) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("expediente", row.caseNumber());
        json.put("materia", row.matter());
        json.put("juzgado", "Juzgado " + row.courtCode());
        json.put("mesa", row.deskName() == null ? "Sin mesa" : row.deskName());
        json.put("recepcion", row.receivedDate() == null ? "" : DAY.format(row.receivedDate()));
        LocalDateTime at = row.hearingAt();
        json.put("fecha", at == null ? "" : DAY.format(at));
        json.put("fechaIso", at == null ? "" : at.toLocalDate().toString());
        json.put("fechaCorta", at == null ? "" : at.getDayOfMonth() + " " + MONTHS[at.getMonthValue() - 1] + " " + at.getYear());
        json.put("hora", at == null ? "" : HOUR.format(at));
        json.put("sala", row.courtroom() == null ? "" : row.courtroom());
        json.put("abierto", row.open());
        json.put("reagendar", row.reschedulePending());
        // The hearings list (Próxima / En curso / Concluida) and the agenda (Agendada / Por agendar / Por reagendar / Concluida)
        String estatus;
        String estado;
        if (!row.open() || "COMPLETED".equals(row.hearingStatus())) {
            estatus = "Concluida";
            estado = "Concluida";
        } else if (row.reschedulePending()) {
            estatus = "IN_PROGRESS".equals(row.hearingStatus()) ? "En curso" : (at != null ? "Próxima" : "Por programar");
            estado = "Por reagendar";
        } else if ("IN_PROGRESS".equals(row.hearingStatus())) {
            estatus = "En curso";
            estado = "Agendada";
        } else if (at != null) {
            estatus = "Próxima";
            estado = "Agendada";
        } else {
            estatus = "Por programar";
            estado = "Por agendar";
        }
        json.put("estatus", estatus);
        json.put("estado", estado);
        return json;
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
