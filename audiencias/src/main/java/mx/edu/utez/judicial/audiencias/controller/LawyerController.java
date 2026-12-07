package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.board.CaseBoardDao;
import mx.edu.utez.judicial.audiencias.dao.user.UserDao;
import mx.edu.utez.judicial.audiencias.model.user.Role;
import mx.edu.utez.judicial.audiencias.model.user.User;
import mx.edu.utez.judicial.audiencias.security.AuthSession;
import mx.edu.utez.judicial.audiencias.security.CsrfTokens;
import mx.edu.utez.judicial.audiencias.security.PasswordHasher;
import mx.edu.utez.judicial.audiencias.security.SessionUser;
import mx.edu.utez.judicial.audiencias.service.AdminProvisioningService;

/**
 * /abogados: the administrator of the court registers the hearing lawyers (they inherit the court of the
 * administrator) and turns them on or off. GET lists them; POST action=create (nombre, correo, acreditacion,
 * materia) answers the temporary password once; POST action=toggle (id, activo). The desk of each lawyer is chosen
 * in Mesas.
 */
@WebServlet("/abogados")
public class LawyerController extends HttpServlet {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Set<String> MATTERS = Set.of("Civil", "Familiar", "Mercantil", "Penal");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Optional<SessionUser> admin = admin(request, response);
        if (admin.isEmpty()) {
            return;
        }
        CaseBoardDao board = new CaseBoardDao(HearingsDaos.database().orElseThrow());
        String court = board.scopeOf(admin.get().getId()).courtCode();
        List<Map<String, Object>> lawyers = board.lawyersOf(court).stream().map(row -> {
            Map<String, Object> json = new LinkedHashMap<>();
            json.put("id", row.id());
            json.put("nombre", row.fullName());
            json.put("correo", row.email());
            json.put("acreditacion", row.professionalLicense() == null ? "" : row.professionalLicense());
            json.put("materia", row.matter() == null ? "" : row.matter());
            json.put("mesa", row.deskName() == null ? "Sin asignar" : row.deskName());
            json.put("activo", row.active());
            json.put("contrasenaTemporal", row.mustChangePassword());
            return json;
        }).toList();
        BoardJson.send(response, HttpServletResponse.SC_OK, Map.of("ok", true, "lawyers", lawyers,
            "courtCode", court == null ? "" : court));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        Optional<SessionUser> admin = admin(request, response);
        if (admin.isEmpty()) {
            return;
        }
        if (!CsrfTokens.isValid(request)) {
            BoardJson.error(response, HttpServletResponse.SC_FORBIDDEN,
                "La sesión de la página caducó. Recarga la página e inténtalo de nuevo.");
            return;
        }
        CaseBoardDao board = new CaseBoardDao(HearingsDaos.database().orElseThrow());
        String court = board.scopeOf(admin.get().getId()).courtCode();
        UserDao users = HearingsDaos.userDao();
        String action = request.getParameter("action");
        if ("toggle".equals(action)) {
            int id;
            try {
                id = Integer.parseInt(request.getParameter("id"));
            } catch (NumberFormatException e) {
                BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Abogado no válido.");
                return;
            }
            if (!board.isLawyerOf(id, court)) {
                BoardJson.error(response, HttpServletResponse.SC_NOT_FOUND, "El abogado no es de su juzgado.");
                return;
            }
            boolean active = "true".equals(request.getParameter("activo"));
            users.setStatus(id, active);
            BoardJson.send(response, HttpServletResponse.SC_OK, Map.of("ok", true,
                "message", active ? "Abogado activado." : "Abogado desactivado: ya no puede entrar."));
            return;
        }
        if (!"create".equals(action)) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Acción no válida.");
            return;
        }
        String name = clean(request.getParameter("nombre"));
        String email = clean(request.getParameter("correo")).toLowerCase();
        String license = clean(request.getParameter("acreditacion"));
        String matter = clean(request.getParameter("materia"));
        String problem = name.isEmpty() || name.length() > 150 ? "Escriba el nombre completo (hasta 150 caracteres)."
            : !EMAIL.matcher(email).matches() || email.length() > 150 ? "Escriba un correo válido."
            : license.length() > 30 ? "La cédula o acreditación no puede pasar de 30 caracteres."
            : !MATTERS.contains(matter) ? "Seleccione la materia." : null;
        if (problem != null) {
            BoardJson.error(response, 422, problem);
            return;
        }
        if (users.findByEmail(email).isPresent()) {
            BoardJson.error(response, HttpServletResponse.SC_CONFLICT, "Ya existe una cuenta con ese correo.");
            return;
        }
        User lawyer = new User(license.isEmpty() ? null : license, Role.LAWYER, true, email, name);
        lawyer.setMatter(matter);
        lawyer.setMustChangePassword(true);
        String password = AdminProvisioningService.temporaryPassword();
        int id;
        try {
            id = users.insert(lawyer, PasswordHasher.hash(password));
        } catch (DataAccessException e) {
            BoardJson.error(response, HttpServletResponse.SC_CONFLICT, "Ya existe una cuenta con ese correo.");
            return;
        }
        if (court != null) {
            users.assignCourt(id, court);
        }
        BoardJson.send(response, HttpServletResponse.SC_CREATED, Map.of("ok", true, "id", id,
            "temporaryPassword", password, "message", "Abogado registrado."));
    }

    private static Optional<SessionUser> admin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Optional<SessionUser> user = AuthSession.current(request);
        if (user.isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_UNAUTHORIZED, "Sesión no iniciada.");
            return Optional.empty();
        }
        if (!user.get().isAdmin()) {
            BoardJson.error(response, HttpServletResponse.SC_FORBIDDEN, "Solo el administrador registra abogados.");
            return Optional.empty();
        }
        if (HearingsDaos.database().isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "La base de datos no está configurada.");
            return Optional.empty();
        }
        return user;
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }
}
