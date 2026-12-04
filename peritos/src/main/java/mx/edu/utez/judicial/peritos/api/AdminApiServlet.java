package mx.edu.utez.judicial.peritos.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import mx.edu.utez.judicial.common.api.ApiJson;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.dao.UserDao;
import mx.edu.utez.judicial.peritos.filter.ApiKeyFilter;
import mx.edu.utez.judicial.peritos.model.UserRole;
import mx.edu.utez.judicial.peritos.service.PasswordHasher;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

/**
 * POST /api/v1/admins {firstName, lastName, email}: the administrator of the judicial body, from Oficialía,
 * registers the administrator of Peritos. Experts serve every court, so the account is not tied to one. Only the
 * key named oficialia in PERITOS_API_KEYS may call it. Answers 201 with a temporary password that has to be
 * changed at the first sign in.
 */
@WebServlet("/api/v1/admins")
public class AdminApiServlet extends HttpServlet {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnpqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "!#$%&*?";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!"oficialia".equals(request.getAttribute(ApiKeyFilter.API_CLIENT))) {
            ApiResponses.error(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN",
                "Only Oficialía (the key named oficialia in PERITOS_API_KEYS) registers administrators.");
            return;
        }
        JsonNode body;
        try {
            request.setCharacterEncoding("UTF-8");
            body = ApiJson.MAPPER.readTree(request.getReader());
        } catch (JacksonException e) {
            ApiResponses.error(response, HttpServletResponse.SC_BAD_REQUEST, "INVALID_JSON", "The body must be JSON.");
            return;
        }
        String firstName = text(body, "firstName");
        String lastName = text(body, "lastName");
        String email = UserDao.normalize(text(body, "email"));
        Map<String, String> errors = validate(firstName, lastName, email);
        if (!errors.isEmpty()) {
            ApiResponses.error(response, 422, "VALIDATION_ERROR", "Some fields are not valid.",
                errors.entrySet().stream().map(e -> e.getKey() + ": " + e.getValue()).toList());
            return;
        }
        UserDao users = PeritosDaos.users();
        if (users.findByEmail(email).isPresent()) {
            ApiResponses.error(response, HttpServletResponse.SC_CONFLICT, "EMAIL_TAKEN",
                "An account already has that email.", List.of("email: Ya existe una cuenta con ese correo."));
            return;
        }
        String password = temporaryPassword();
        users.insert(firstName.trim(), lastName.trim(), email, UserRole.ADMIN, null, PasswordHasher.hash(password), true);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("email", email);
        data.put("role", UserRole.ADMIN.name());
        data.put("temporaryPassword", password);
        response.setHeader("Cache-Control", "no-store");
        ApiResponses.write(response, HttpServletResponse.SC_CREATED, Map.of("data", data));
    }

    static Map<String, String> validate(String firstName, String lastName, String email) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (firstName == null || firstName.isBlank() || firstName.trim().length() > 80) {
            errors.put("firstName", "Escriba el nombre (hasta 80 caracteres).");
        }
        if (lastName == null || lastName.isBlank() || lastName.trim().length() > 80) {
            errors.put("lastName", "Escriba los apellidos (hasta 80 caracteres).");
        }
        if (email.isEmpty() || !EMAIL.matcher(email).matches() || email.length() > 150) {
            errors.put("email", "Escriba un correo válido.");
        }
        return errors;
    }

    /** 12 characters with upper and lower case letters, digits and a symbol, without look-alikes (0/O, 1/l). */
    static String temporaryPassword() {
        StringBuilder password = new StringBuilder();
        password.append(pick(UPPER)).append(pick(LOWER)).append(pick(DIGITS)).append(pick(SYMBOLS));
        String all = UPPER + LOWER + DIGITS + SYMBOLS;
        while (password.length() < 12) {
            password.append(pick(all));
        }
        for (int i = password.length() - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char swap = password.charAt(i);
            password.setCharAt(i, password.charAt(j));
            password.setCharAt(j, swap);
        }
        return password.toString();
    }

    private static char pick(String from) {
        return from.charAt(RANDOM.nextInt(from.length()));
    }

    private static String text(JsonNode body, String field) {
        JsonNode value = body == null ? null : body.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }
}
