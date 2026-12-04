package mx.edu.utez.judicial.tocas.api;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.logging.Logger;
import mx.edu.utez.judicial.tocas.domain.TocasException;

/**
 * What the other systems need to call Tocas: the X-Api-Key check (TOCAS_API_KEY) and the subject matter codes
 * that second instance hears.
 */
final class ServiceAccess {

    private static final Logger LOG = Logger.getLogger("tocas.api");

    private ServiceAccess() {
    }

    /** Without TOCAS_API_KEY every client is accepted, which is only meant for development. */
    static void checkApiKey(HttpServletRequest req) {
        String expected = System.getenv("TOCAS_API_KEY");
        if (expected == null || expected.isBlank()) {
            LOG.warning("TOCAS_API_KEY no está configurada: " + req.getRequestURI() + " acepta cualquier cliente (solo desarrollo).");
            return;
        }
        String given = req.getHeader("X-Api-Key");
        if (given == null || !MessageDigest.isEqual(given.trim().getBytes(StandardCharsets.UTF_8),
            expected.trim().getBytes(StandardCharsets.UTF_8))) {
            throw new TocasException(401, "INVALID_CREDENTIALS", "Falta la clave X-Api-Key o no es válida.");
        }
    }

    /**
     * CIV, FAM, MER or PEN for the names and codes Oficialía uses (Civil, Familiar, Mercantil, Penal), or null
     * when the value is not a subject matter of the judicial body.
     */
    static String materiaOrNull(String value) {
        if (value == null) {
            return null;
        }
        return switch (value.trim().toUpperCase()) {
            case "CIV", "CIVIL" -> "CIV";
            case "FAM", "FAMILIAR" -> "FAM";
            case "MER", "MERCANTIL" -> "MER";
            case "PEN", "PENAL" -> "PEN";
            default -> null;
        };
    }
}
