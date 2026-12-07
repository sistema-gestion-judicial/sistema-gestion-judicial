package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import mx.edu.utez.judicial.common.api.ApiJson;

/** JSON answers of the screens: {ok, message} on errors, like the desks page. */
final class BoardJson {

    private BoardJson() {
    }

    static void send(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(ApiJson.write(body));
    }

    static void error(HttpServletResponse response, int status, String message) throws IOException {
        send(response, status, Map.of("ok", false, "message", message));
    }
}
