package mx.edu.utez.judicial.peritos.api;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import mx.edu.utez.judicial.common.api.ApiError;
import mx.edu.utez.judicial.common.api.ApiJson;

public final class ApiResponses {

    private ApiResponses() {
    }

    public static void write(HttpServletResponse response, int status, Object body) throws IOException {
        send(response, status, ApiJson.write(body));
    }

    public static void error(HttpServletResponse response, int status, String code, String message)
            throws IOException {
        error(response, status, code, message, List.of());
    }

    public static void error(HttpServletResponse response, int status, String code, String message,
                             List<String> details) throws IOException {
        send(response, status, ApiJson.write(new ApiError(code, message, details)));
    }

    private static void send(HttpServletResponse response, int status, String json) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(json);
    }
}
