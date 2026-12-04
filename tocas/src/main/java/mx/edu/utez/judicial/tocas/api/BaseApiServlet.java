package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.common.api.ApiError;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.tocas.db.DataAccessException;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.db.TocasDaos;
import mx.edu.utez.judicial.tocas.domain.Domain;
import mx.edu.utez.judicial.tocas.domain.Domain.SessionUser;
import mx.edu.utez.judicial.tocas.domain.Domain.UserRow;
import mx.edu.utez.judicial.tocas.domain.TocasException;
import mx.edu.utez.judicial.tocas.service.PasswordHasher;

/** Shared plumbing for the JSON servlets: errors, session roles, body parsing and validation. */
public abstract class BaseApiServlet extends HttpServlet {
    protected static final Logger LOG = Logger.getLogger("tocas.api");
    protected static final String SESSION_USER = "tocasUser";
    /** Present while the signed-in user still has a generated password: only /api/v1/auth works until it is changed. */
    public static final String MUST_CHANGE_PASSWORD = "tocasMustChangePassword";
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String PW_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json");
        try {
            Persistence.requireMySql();
            super.service(req, resp);
        } catch (TocasException e) {
            fail(resp, e.status(), e.code(), e.getMessage());
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                fail(resp, 409, "CONSTRAINT_VIOLATION", "La operación viola una restricción (dato duplicado o registro en uso).");
            } else {
                LOG.log(Level.SEVERE, "Error de base de datos", e);
                if (Persistence.isUnavailable(e)) {
                    Persistence.reportFailure(e);
                    fail(resp, 503, "DATABASE_UNAVAILABLE", "La base de datos no está disponible: el sistema pasa al Modo Respaldo (RAM).");
                } else {
                    fail(resp, 500, "DATABASE_ERROR", "Error de base de datos.");
                }
            }
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Error interno", e);
            fail(resp, 500, "INTERNAL_ERROR", "Error interno del servidor.");
        }
    }

    protected static void fail(HttpServletResponse resp, int status, String code, String message) throws IOException {
        resp.setStatus(status);
        resp.getWriter().write(ApiJson.write(ApiError.of(code, message)));
    }

    protected static void send(HttpServletResponse resp, int status, Object data) throws IOException {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("data", data);
        resp.setStatus(status);
        resp.getWriter().write(ApiJson.write(out));
    }

    protected static void sendList(HttpServletResponse resp, List<?> data) throws IOException {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("data", data);
        out.put("count", data.size());
        resp.setStatus(200);
        resp.getWriter().write(ApiJson.write(out));
    }

    // ------------------------------------------------------------------ session

    protected static SessionUser currentUser(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        Object u = s == null ? null : s.getAttribute(SESSION_USER);
        return u instanceof SessionUser su ? su : null;
    }

    protected static SessionUser requireRole(HttpServletRequest req, String... roles) {
        SessionUser u = currentUser(req);
        if (u == null) {
            throw new TocasException(401, "INVALID_CREDENTIALS", "Inicie sesión para continuar.");
        }
        if (req.getSession(false).getAttribute(MUST_CHANGE_PASSWORD) != null) {
            throw new TocasException(403, "PASSWORD_CHANGE_REQUIRED",
                "Su contraseña es temporal. Cámbiela (POST /api/v1/auth/password) para continuar.");
        }
        if (!Arrays.asList(roles).contains(u.role())) {
            throw new TocasException(403, "FORBIDDEN", "Su rol no tiene permiso para esta operación.");
        }
        return u;
    }

    // ------------------------------------------------------------------ request helpers

    protected static List<String> segments(HttpServletRequest req) {
        List<String> out = new ArrayList<>();
        String path = req.getPathInfo();
        if (path != null) {
            for (String s : path.split("/")) {
                if (!s.isBlank()) out.add(s);
            }
        }
        return out;
    }

    protected static int idOf(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new TocasException(400, "INVALID_PARAMETER", "Identificador inválido: " + s);
        }
    }

    protected static TocasException notFound() {
        return new TocasException(404, "NOT_FOUND", "Recurso no encontrado.");
    }

    protected static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null || v.isBlank() ? null : v.trim();
    }

    protected static Map<String, Object> body(HttpServletRequest req) throws IOException {
        String raw = new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (raw.isBlank()) {
            throw new TocasException(400, "INVALID_BODY", "Se esperaba un cuerpo JSON.");
        }
        Object parsed;
        try {
            parsed = ApiJson.MAPPER.readValue(raw, Object.class);
        } catch (RuntimeException e) {
            throw new TocasException(400, "INVALID_BODY", "El cuerpo no es un JSON válido.");
        }
        if (parsed instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            m.forEach((k, v) -> out.put(String.valueOf(k), v));
            return out;
        }
        throw new TocasException(400, "INVALID_BODY", "El cuerpo debe ser un objeto JSON.");
    }

    protected static TocasException invalid(String field) {
        return new TocasException(400, "VALIDATION_ERROR", "El campo '" + field + "' no es válido.");
    }

    protected static String optStr(Map<String, Object> b, String k) {
        Object v = b.get(k);
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : s;
    }

    protected static String reqStr(Map<String, Object> b, String k) {
        String v = optStr(b, k);
        if (v == null) throw new TocasException(400, "VALIDATION_ERROR", "El campo '" + k + "' es obligatorio.");
        return v;
    }

    /** Rich text keeps its whitespace; null becomes an empty string. */
    protected static String text(Map<String, Object> b, String k) {
        Object v = b.get(k);
        return v == null ? "" : String.valueOf(v);
    }

    protected static Integer optInt(Map<String, Object> b, String k) {
        Object v = b.get(k);
        if (v == null || (v instanceof String s && s.isBlank())) return null;
        if (v instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            throw invalid(k);
        }
    }

    protected static LocalDate optDate(Map<String, Object> b, String k) {
        String s = optStr(b, k);
        if (s == null) return null;
        try {
            return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s);
        } catch (DateTimeParseException e) {
            throw invalid(k);
        }
    }

    protected static boolean optBool(Map<String, Object> b, String k, boolean def) {
        Object v = b.get(k);
        if (v == null) return def;
        return v instanceof Boolean bool ? bool : Boolean.parseBoolean(String.valueOf(v));
    }

    protected static String oneOf(String value, String field, String... allowed) {
        if (value == null || !Arrays.asList(allowed).contains(value)) {
            throw new TocasException(400, "VALIDATION_ERROR", "El campo '" + field + "' debe ser uno de " + Arrays.toString(allowed) + ".");
        }
        return value;
    }

    // ------------------------------------------------------------------ users (shared by ADMIN_TOCAS and ADMINISTRADOR)

    protected static String email(Map<String, Object> b, String k) {
        String e = reqStr(b, k).toLowerCase();
        if (!EMAIL.matcher(e).matches()) throw invalid(k);
        return e;
    }

    protected static void checkPassword(String pw) {
        boolean letter = pw.chars().anyMatch(Character::isLetter);
        boolean digit = pw.chars().anyMatch(Character::isDigit);
        if (pw.length() < 8 || !letter || !digit) {
            throw new TocasException(400, "VALIDATION_ERROR", "La contraseña debe tener 8 caracteres o más, con letras y números.");
        }
    }

    protected static String generatePassword() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) sb.append(PW_CHARS.charAt(RANDOM.nextInt(PW_CHARS.length())));
        sb.append(RANDOM.nextInt(10)).append(RANDOM.nextInt(10));
        return sb.toString();
    }

    protected static Map<String, Object> createUser(Map<String, Object> b, String role, SessionUser actor) {
        String email = email(b, "email");
        String name = reqStr(b, "fullName");
        String pw = optStr(b, "password");
        boolean generated = pw == null;
        if (generated) pw = generatePassword(); else checkPassword(pw);
        String salt = PasswordHasher.newSalt();
        int id = TocasDaos.users().insert(email, name, role, PasswordHasher.hash(pw, salt), salt);
        if (generated) TocasDaos.users().requirePasswordChange(id);
        TocasDaos.audit().log(actor.id(), "CREAR_USUARIO", "users", "id " + id + " · " + email + " · " + role);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("user", TocasDaos.users().findById(id).orElseThrow());
        if (generated) out.put("temporaryPassword", pw);
        return out;
    }

    protected static UserRow updateUser(Map<String, Object> b, int id, String forcedRole, SessionUser actor) {
        UserRow cur = TocasDaos.users().findById(id).orElseThrow(() -> new TocasException(404, "USER_NOT_FOUND", "Usuario no encontrado."));
        if (forcedRole != null && !forcedRole.equals(cur.role())) {
            throw new TocasException(404, "USER_NOT_FOUND", "Usuario no encontrado.");
        }
        String email = b.containsKey("email") ? email(b, "email") : cur.email();
        String name = b.containsKey("fullName") ? reqStr(b, "fullName") : cur.fullName();
        String role = forcedRole != null ? forcedRole
            : b.containsKey("role") ? oneOf(optStr(b, "role"), "role", Domain.ROLES.toArray(new String[0])) : cur.role();
        boolean active = optBool(b, "active", cur.active());
        if (!active && id == actor.id()) {
            throw new TocasException(409, "CANNOT_DEACTIVATE_SELF", "No puede darse de baja a sí mismo.");
        }
        TocasDaos.users().update(id, email, name, role, active);
        if (!active && Domain.MAGISTRADO.equals(role)) TocasDaos.salas().clearTitular(id);
        TocasDaos.audit().log(actor.id(), active ? "ACTUALIZAR_USUARIO" : "BAJA_USUARIO", "users", "id " + id + " · " + email);
        return TocasDaos.users().findById(id).orElseThrow();
    }
}
