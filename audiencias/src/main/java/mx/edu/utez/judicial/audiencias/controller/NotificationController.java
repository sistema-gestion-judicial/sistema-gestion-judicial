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
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao.NotificationEntry;
import mx.edu.utez.judicial.audiencias.security.AuthSession;
import mx.edu.utez.judicial.audiencias.security.CsrfTokens;
import mx.edu.utez.judicial.audiencias.security.SessionUser;

/**
 * Real notifications feed ({@code /notificaciones}) for signed-in lawyers and administrators:
 * {@code GET} lists the user's notifications and {@code POST action=markRead|markAllRead} persists read state.
 */
@WebServlet("/notificaciones")
public class NotificationController extends HttpServlet {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm");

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
        JdbcWorkspaceDao workspace = new JdbcWorkspaceDao(HearingsDaos.database().get());
        sendList(response, workspace, user.get().getId(), null);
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
        JdbcWorkspaceDao workspace = new JdbcWorkspaceDao(HearingsDaos.database().get());
        String action = request.getParameter("action");
        if ("markAllRead".equals(action)) {
            workspace.markAllNotificationsRead(user.get().getId());
            sendList(response, workspace, user.get().getId(), "Todas las notificaciones marcadas como leídas.");
            return;
        }
        if ("markRead".equals(action)) {
            try {
                int id = Integer.parseInt(request.getParameter("id"));
                workspace.markNotificationRead(user.get().getId(), id);
            } catch (NumberFormatException e) {
                BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Identificador de notificación no válido.");
                return;
            }
            sendList(response, workspace, user.get().getId(), null);
            return;
        }
        BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Acción no válida.");
    }

    private static void sendList(HttpServletResponse response, JdbcWorkspaceDao workspace, int userId, String message)
        throws IOException {
        List<NotificationEntry> entries = workspace.findNotifications(userId);
        List<Map<String, Object>> items = entries.stream().map(NotificationController::toJson).toList();
        long unread = entries.stream().filter(n -> !n.read()).count();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("notifications", items);
        body.put("total", items.size());
        body.put("unread", unread);
        body.put("readCount", items.size() - unread);
        if (message != null) {
            body.put("message", message);
        }
        BoardJson.send(response, HttpServletResponse.SC_OK, body);
    }

    private static Map<String, Object> toJson(NotificationEntry n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.id());
        m.put("caseNumber", n.caseNumber());
        m.put("type", n.notifType());
        m.put("title", n.title());
        m.put("message", n.message());
        m.put("createdAt", n.createdAt() == null ? "" : WHEN.format(n.createdAt()));
        m.put("read", n.read());
        return m;
    }
}
