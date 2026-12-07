package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.security.AuthSession;
import mx.edu.utez.judicial.audiencias.service.CaseResolutionService;
import mx.edu.utez.judicial.audiencias.service.Integrations;
import mx.edu.utez.judicial.common.api.ApiJson;

/**
 * "Cerrar expediente" of the Resolución tab: POST /resoluciones (expediente) closes the case file and tells
 * Oficialía its first instance is resolved. JSON for the browser, with the session.
 */
@WebServlet("/resoluciones")
public class CaseResolutionController extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        if (AuthSession.current(request).isEmpty()) {
            write(response, HttpServletResponse.SC_UNAUTHORIZED, Map.of("message", "Tu sesión terminó; vuelve a entrar."));
            return;
        }
        Optional<CaseResolutionService> service = Integrations.resolutions();
        if (service.isEmpty()) {
            write(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                Map.of("message", "La base de datos de Audiencias no está configurada."));
            return;
        }
        CaseResolutionService.Outcome outcome = service.get().close(request.getParameter("expediente"));
        if (!outcome.found()) {
            write(response, HttpServletResponse.SC_NOT_FOUND,
                Map.of("message", "Ni Audiencias ni Oficialía tienen ese expediente."));
            return;
        }
        String message = outcome.reported()
            ? "Expediente cerrado. Oficialía ya registró la resolución de primera instancia."
            : "Expediente cerrado. Oficialía no respondió; se le avisará en cuanto responda.";
        write(response, HttpServletResponse.SC_OK, Map.of("closed", true, "alreadyClosed", outcome.alreadyClosed(),
            "reported", outcome.reported(), "message", message));
    }

    private static void write(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(ApiJson.write(body));
    }
}
