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
import mx.edu.utez.judicial.audiencias.dao.desk.DeskDao;
import mx.edu.utez.judicial.audiencias.dao.desk.JdbcDeskDao;
import mx.edu.utez.judicial.audiencias.dao.user.UserDao;
import mx.edu.utez.judicial.audiencias.model.Desk;
import mx.edu.utez.judicial.audiencias.model.user.Role;
import mx.edu.utez.judicial.audiencias.model.user.User;
import mx.edu.utez.judicial.audiencias.security.AuthSession;
import mx.edu.utez.judicial.audiencias.security.CsrfTokens;
import mx.edu.utez.judicial.audiencias.security.PasswordHasher;
import mx.edu.utez.judicial.audiencias.security.SessionUser;
import mx.edu.utez.judicial.audiencias.service.AdminProvisioningService;

/**
 * /abogados: the administrator of the court registers and edits hearing lawyers (inheriting the administrator's
 * court) and turns them on or off. GET lists lawyers and the court's real desks; POST action=create|update|toggle.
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
        var db = HearingsDaos.database().orElseThrow();
        CaseBoardDao board = new CaseBoardDao(db);
        DeskDao deskDao = new JdbcDeskDao(db);
        String court = board.scopeOf(admin.get().getId()).courtCode();

        List<Map<String, Object>> lawyers = board.lawyersOf(court).stream().map(row -> {
            Map<String, Object> json = new LinkedHashMap<>();
            json.put("id", row.id());
            json.put("nombre", row.fullName());
            json.put("correo", row.email());
            json.put("acreditacion", row.professionalLicense() == null ? "" : row.professionalLicense());
            json.put("materia", row.matter() == null ? "" : row.matter());
            json.put("mesaId", row.deskId());
            json.put("mesa", row.deskName() == null ? "Sin asignar" : row.deskName());
            json.put("activo", row.active());
            json.put("contrasenaTemporal", row.mustChangePassword());
            return json;
        }).toList();

        List<Map<String, Object>> desks = deskDao.findAll().stream()
            .filter(d -> court == null || court.equals(d.getCourtId()))
            .map(d -> {
                Map<String, Object> json = new LinkedHashMap<>();
                json.put("id", d.getId());
                json.put("nombre", d.getDeskName());
                json.put("materia", d.getMatter());
                json.put("activa", d.isActive());
                json.put("userId", d.getUserId());
                return json;
            }).toList();

        BoardJson.send(response, HttpServletResponse.SC_OK, Map.of("ok", true, "lawyers", lawyers,
            "desks", desks, "courtCode", court == null ? "" : court));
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
        var db = HearingsDaos.database().orElseThrow();
        CaseBoardDao board = new CaseBoardDao(db);
        DeskDao deskDao = new JdbcDeskDao(db);
        String court = board.scopeOf(admin.get().getId()).courtCode();
        UserDao users = HearingsDaos.userDao();
        String action = request.getParameter("action");

        switch (action == null ? "" : action) {
            case "toggle" -> handleToggle(request, response, board, users, court);
            case "create" -> handleCreate(request, response, deskDao, users, court);
            case "update" -> handleUpdate(request, response, board, deskDao, users, court);
            default -> BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Acción no válida.");
        }
    }

    private static void handleToggle(HttpServletRequest request, HttpServletResponse response,
                                     CaseBoardDao board, UserDao users, String court) throws IOException {
        Integer id = parsePositiveInt(request.getParameter("id"));
        if (id == null) {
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
    }

    private static void handleCreate(HttpServletRequest request, HttpServletResponse response,
                                     DeskDao deskDao, UserDao users, String court) throws IOException {
        String name = clean(request.getParameter("nombre"));
        String email = clean(request.getParameter("correo")).toLowerCase();
        String license = clean(request.getParameter("acreditacion"));
        String matter = clean(request.getParameter("materia"));
        String problem = validateFields(name, email, license, matter);
        if (problem != null) {
            BoardJson.error(response, 422, problem);
            return;
        }
        Integer deskId = parseOptionalDeskId(request.getParameter("mesaId"), deskDao, court, null, response);
        if (deskId != null && deskId == -1) {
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
        if (deskId != null) {
            deskDao.assignUser(deskId, id);
        }
        BoardJson.send(response, HttpServletResponse.SC_CREATED, Map.of("ok", true, "id", id,
            "temporaryPassword", password, "message", "Abogado registrado."));
    }

    private static void handleUpdate(HttpServletRequest request, HttpServletResponse response,
                                     CaseBoardDao board, DeskDao deskDao, UserDao users, String court)
        throws IOException {
        Integer id = parsePositiveInt(request.getParameter("id"));
        if (id == null || !board.isLawyerOf(id, court)) {
            BoardJson.error(response, HttpServletResponse.SC_NOT_FOUND, "El abogado no existe en su juzgado.");
            return;
        }
        Optional<User> existingOpt = users.findById(id);
        if (existingOpt.isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_NOT_FOUND, "El abogado no existe.");
            return;
        }
        String name = clean(request.getParameter("nombre"));
        String email = clean(request.getParameter("correo")).toLowerCase();
        String license = clean(request.getParameter("acreditacion"));
        String matter = clean(request.getParameter("materia"));
        String problem = validateFields(name, email, license, matter);
        if (problem != null) {
            BoardJson.error(response, 422, problem);
            return;
        }
        Integer deskId = parseOptionalDeskId(request.getParameter("mesaId"), deskDao, court, id, response);
        if (deskId != null && deskId == -1) {
            return;
        }
        Optional<User> byEmail = users.findByEmail(email);
        if (byEmail.isPresent() && !byEmail.get().getId().equals(id)) {
            BoardJson.error(response, HttpServletResponse.SC_CONFLICT, "Ya existe otra cuenta con ese correo.");
            return;
        }
        User updated = existingOpt.get();
        updated.setFullName(name);
        updated.setEmail(email);
        updated.setProfessionalLicense(license.isEmpty() ? null : license);
        updated.setMatter(matter);
        if (request.getParameter("activo") != null) {
            updated.setStatus("true".equals(request.getParameter("activo")));
        }
        try {
            users.update(updated);
            deskDao.clearUserAssignment(id);
            if (deskId != null) {
                deskDao.assignUser(deskId, id);
            }
        } catch (DataAccessException e) {
            BoardJson.error(response, HttpServletResponse.SC_CONFLICT, e.getMessage());
            return;
        }
        BoardJson.send(response, HttpServletResponse.SC_OK, Map.of("ok", true, "message", "Abogado actualizado."));
    }

    /** Returns null when unassigned, deskId when valid, or -1 after writing an error response. */
    private static Integer parseOptionalDeskId(String raw, DeskDao deskDao, String court, Integer ownUserId,
                                               HttpServletResponse response) throws IOException {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        Integer deskId = parsePositiveInt(raw);
        if (deskId == null) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "La mesa seleccionada no es válida.");
            return -1;
        }
        Optional<Desk> desk = deskDao.findById(deskId);
        if (desk.isEmpty() || (court != null && !court.equals(desk.get().getCourtId()))) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "La mesa seleccionada no pertenece a su juzgado.");
            return -1;
        }
        if (desk.get().getUserId() != null && !desk.get().getUserId().equals(ownUserId)) {
            BoardJson.error(response, HttpServletResponse.SC_CONFLICT,
                "La mesa seleccionada ya está asignada a otro abogado.");
            return -1;
        }
        return deskId;
    }

    private static String validateFields(String name, String email, String license, String matter) {
        if (name.isEmpty() || name.length() > 150) {
            return "Escriba el nombre completo (hasta 150 caracteres).";
        }
        if (!EMAIL.matcher(email).matches() || email.length() > 150) {
            return "Escriba un correo válido.";
        }
        if (license.length() > 30) {
            return "La cédula o acreditación no puede pasar de 30 caracteres.";
        }
        if (!MATTERS.contains(matter)) {
            return "Seleccione la materia.";
        }
        return null;
    }

    private static Integer parsePositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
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
