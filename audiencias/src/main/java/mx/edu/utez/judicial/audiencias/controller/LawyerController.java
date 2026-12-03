package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.edu.utez.judicial.audiencias.dao.DataAccessException;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.desk.JdbcDeskDao;
import mx.edu.utez.judicial.audiencias.dao.user.UserDao;
import mx.edu.utez.judicial.audiencias.model.Desk;
import mx.edu.utez.judicial.audiencias.model.user.Role;
import mx.edu.utez.judicial.audiencias.model.user.User;
import mx.edu.utez.judicial.audiencias.security.AuthSession;
import mx.edu.utez.judicial.audiencias.security.SessionUser;
import mx.edu.utez.judicial.audiencias.service.DeskService;
import mx.edu.utez.judicial.common.api.ApiJson;

@WebServlet("/abogados")
public class LawyerController extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(LawyerController.class.getName());
    private static final String VIEW = "/WEB-INF/views/auth/admin-abogados.jsp";
    private static final String LOGIN_PATH = "/login";
    private static final String CSRF_SESSION_KEY = "csrfToken";
    private static final String CSRF_HEADER = "X-CSRF-Token";
    private static final SecureRandom RANDOM = new SecureRandom();

    private DeskService deskService;

    @Override
    public void init() {
        deskService = HearingsDaos.database()
            .map(db -> new DeskService(new JdbcDeskDao(db), HearingsDaos.userDao()))
            .orElse(null);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {

        String action = req.getParameter("action");
        if (action == null) {
            if (!authorize(req, resp, false)) return;
            req.setAttribute("csrfToken", csrfToken(req));
            resp.setHeader("Cache-Control", "no-store");
            req.getRequestDispatcher(VIEW).forward(req, resp);
            return;
        }

        if (!authorize(req, resp, true)) return;

        try {
            switch (action) {
                case "list" -> listLawyers(req, resp);
                case "desks" -> listDesks(resp);
                default -> sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Acción no válida.");
            }
        } catch (RuntimeException e) {
            handleFailure(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");

        if (!authorize(req, resp, true)) return;
        if (!hasValidCsrfToken(req)) {
            sendError(resp, HttpServletResponse.SC_FORBIDDEN,
                "La sesión de la página caducó. Recarga e inténtalo de nuevo.");
            return;
        }

        String action = req.getParameter("action");
        if (action == null) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Acción no especificada.");
            return;
        }

        try {
            switch (action) {
                case "create" -> handleCreate(req, resp);
                case "update" -> handleUpdate(req, resp);
                case "toggle" -> handleToggle(req, resp);
                default -> sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Acción no válida.");
            }
        } catch (RuntimeException e) {
            handleFailure(resp, e);
        }
    }

    private void listLawyers(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String search = Optional.ofNullable(req.getParameter("search")).orElse("").trim().toLowerCase();
        String matter = Optional.ofNullable(req.getParameter("matter")).orElse("").trim();

        UserDao userDao = HearingsDaos.userDao();
        var result = userDao.findByRole(Role.LAWYER).stream()
            .filter(u -> search.isEmpty()
                || (u.getFullName() != null && u.getFullName().toLowerCase().contains(search))
                || (u.getProfessionalLicense() != null && u.getProfessionalLicense().toLowerCase().contains(search))
                || (u.getEmail() != null && u.getEmail().toLowerCase().contains(search)))
            .filter(u -> matter.isEmpty() || matter.equalsIgnoreCase(u.getMatter()))
            .map(LawyerController::toJson)
            .toList();

        sendJson(resp, HttpServletResponse.SC_OK, result);
    }

    private void listDesks(HttpServletResponse resp) throws IOException {
        if (deskService == null) {
            sendJson(resp, HttpServletResponse.SC_OK, List.of());
            return;
        }
        var desks = deskService.findAll(null, null).stream()
            .map(d -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", d.getId());
                m.put("deskName", d.getDeskName());
                m.put("matter", d.getMatter());
                m.put("active", d.isActive());
                m.put("userId", d.getUserId());
                return m;
            }).toList();
        sendJson(resp, HttpServletResponse.SC_OK, desks);
    }

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String fullName = requiredText(req, "fullName", "El nombre completo");
        String email = requiredText(req, "email", "El correo institucional");
        String license = requiredText(req, "professionalLicense", "La acreditación / cédula");
        String matter = requiredText(req, "matter", "La materia jurídica");
        Integer deskId = optionalInt(req, "deskId");
        boolean active = !"false".equals(req.getParameter("active"));

        UserDao userDao = HearingsDaos.userDao();
        if (userDao.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("Ya existe un usuario registrado con ese correo.");
        }

        User lawyer = new User();
        lawyer.setFullName(fullName);
        lawyer.setEmail(email);
        lawyer.setProfessionalLicense(license);
        lawyer.setMatter(matter);
        lawyer.setRole(Role.LAWYER);
        lawyer.setStatus(active);
        lawyer.setMustChangePassword(true);

        String tempPassword = UUID.randomUUID().toString();
        int newId = userDao.insert(lawyer, tempPassword);

        if (newId > 0 && deskId != null) {
            assignDeskToLawyer(newId, deskId);
        }

        sendJson(resp, HttpServletResponse.SC_CREATED,
            Map.of("ok", true, "id", newId, "message", "Abogado registrado correctamente."));
    }

    private void handleUpdate(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int id = requiredInt(req, "id", "El abogado");
        String fullName = requiredText(req, "fullName", "El nombre completo");
        String email = requiredText(req, "email", "El correo institucional");
        String license = requiredText(req, "professionalLicense", "La acreditación / cédula");
        String matter = requiredText(req, "matter", "La materia jurídica");
        Integer deskId = optionalInt(req, "deskId");
        boolean active = !"false".equals(req.getParameter("active"));

        UserDao userDao = HearingsDaos.userDao();
        User existing = userDao.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("El abogado seleccionado no existe."));

        existing.setFullName(fullName);
        existing.setEmail(email);
        existing.setProfessionalLicense(license);
        existing.setMatter(matter);
        existing.setRole(Role.LAWYER);
        existing.setStatus(active);

        userDao.update(existing);
        assignDeskToLawyer(id, deskId);

        sendJson(resp, HttpServletResponse.SC_OK,
            Map.of("ok", true, "message", "Abogado actualizado correctamente."));
    }

    private void handleToggle(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int id = requiredInt(req, "id", "El abogado");
        String raw = req.getParameter("active");
        if (!"true".equals(raw) && !"false".equals(raw)) {
            throw new IllegalArgumentException("El estado no es válido.");
        }
        HearingsDaos.userDao().setStatus(id, Boolean.parseBoolean(raw));
        sendJson(resp, HttpServletResponse.SC_OK,
            Map.of("ok", true, "message", "Estado actualizado correctamente."));
    }

    private void assignDeskToLawyer(int lawyerId, Integer targetDeskId) {
        if (deskService == null) return;
        List<Desk> allDesks = deskService.findAll(null, null);
        for (Desk d : allDesks) {
            if (d.getUserId() != null && d.getUserId() == lawyerId
                && (targetDeskId == null || d.getId() != targetDeskId)) {
                deskService.updateDesk(d.getId(), d.getDeskName(), d.getMatter(), d.isActive(), null, d.getCourtId());
            }
        }
        if (targetDeskId != null) {
            allDesks.stream()
                .filter(d -> d.getId() == targetDeskId)
                .findFirst()
                .ifPresent(d -> deskService.updateDesk(
                    d.getId(), d.getDeskName(), d.getMatter(), d.isActive(), lawyerId, d.getCourtId()));
        }
    }

    private boolean authorize(HttpServletRequest req, HttpServletResponse resp, boolean json) throws IOException {
        Optional<SessionUser> user = AuthSession.current(req);
        if (user.isEmpty()) {
            if (json) sendError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Sesión no iniciada.");
            else resp.sendRedirect(req.getContextPath() + LOGIN_PATH);
            return false;
        }
        if (!user.get().isAdmin()) {
            if (json) sendError(resp, HttpServletResponse.SC_FORBIDDEN, "No tienes permiso.");
            else resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }

    private static String csrfToken(HttpServletRequest req) {
        HttpSession session = req.getSession(true);
        String token = (String) session.getAttribute(CSRF_SESSION_KEY);
        if (token == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute(CSRF_SESSION_KEY, token);
        }
        return token;
    }

    private static boolean hasValidCsrfToken(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute(CSRF_SESSION_KEY);
        String given = req.getHeader(CSRF_HEADER);
        return expected != null && given != null
            && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8));
    }

    private static String requiredText(HttpServletRequest req, String name, String label) {
        String val = req.getParameter(name);
        if (val == null || val.isBlank()) throw new IllegalArgumentException(label + " es obligatorio.");
        return val.trim();
    }

    private static int requiredInt(HttpServletRequest req, String name, String label) {
        Integer val = optionalInt(req, name);
        if (val == null) throw new IllegalArgumentException(label + " es obligatorio.");
        return val;
    }

    private static Integer optionalInt(HttpServletRequest req, String name) {
        String raw = req.getParameter(name);
        if (raw == null || raw.isBlank()) return null;
        try {
            int v = Integer.parseInt(raw.trim());
            return v > 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void handleFailure(HttpServletResponse resp, RuntimeException e) throws IOException {
        if (e instanceof IllegalArgumentException || e instanceof DataAccessException) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } else {
            LOG.log(Level.SEVERE, "Error inesperado en /abogados", e);
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error interno al procesar la solicitud.");
        }
    }

    private static void sendError(HttpServletResponse resp, int status, String message) throws IOException {
        sendJson(resp, status, Map.of("ok", false, "message", message));
    }

    private static void sendJson(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(ApiJson.write(body));
    }

    private static Map<String, Object> toJson(User u) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", u.getId());
        json.put("fullName", u.getFullName());
        json.put("email", u.getEmail());
        json.put("professionalLicense", u.getProfessionalLicense());
        json.put("matter", u.getMatter());
        json.put("active", Boolean.TRUE.equals(u.getStatus()));
        json.put("deskId", u.getDeskId());
        json.put("deskName", u.getDeskName());
        return json;
    }
}
