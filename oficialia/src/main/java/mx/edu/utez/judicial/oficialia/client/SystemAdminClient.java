package mx.edu.utez.judicial.oficialia.client;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;
import mx.edu.utez.judicial.oficialia.model.SystemAdminForm;
import mx.edu.utez.judicial.oficialia.service.TemporaryPassword;

/**
 * Registers the administrator of another system with its POST /api/v1/admins. Each system answers with a
 * temporary password that the administrator of the judicial body hands over once.
 * Audiencias: OFICIALIA_AUDIENCIAS_URL/_API_KEY (named oficialia in AUDIENCIAS_API_KEYS); Tocas:
 * OFICIALIA_TOCAS_URL/_API_KEY; Peritos: OFICIALIA_PERITOS_URL/_API_KEY (named oficialia in PERITOS_API_KEYS).
 * A system without its URL is simulated, like the desks and chambers of the sample clients: the account is
 * not created anywhere, but the flow can be shown until that system is deployed.
 */
public class SystemAdminClient {

    private final Map<String, Optional<ServiceConnection>> systems = new LinkedHashMap<>();
    // E-mails registered in simulated systems, so a repeat is refused as the real system would (409)
    private final Set<String> simulatedEmails = ConcurrentHashMap.newKeySet();

    public SystemAdminClient(Optional<ServiceConnection> audiencias, Optional<ServiceConnection> tocas,
                             Optional<ServiceConnection> peritos) {
        systems.put("AUDIENCIAS", audiencias);
        systems.put("TOCAS", tocas);
        systems.put("PERITOS", peritos);
    }

    public static SystemAdminClient fromEnvironment(Function<String, String> env) {
        return new SystemAdminClient(ServiceConnection.fromEnvironment("Audiencias", "OFICIALIA_AUDIENCIAS", env),
            ServiceConnection.fromEnvironment("Tocas", "OFICIALIA_TOCAS", env),
            ServiceConnection.fromEnvironment("Peritos", "OFICIALIA_PERITOS", env));
    }

    public boolean isConfigured(String system) {
        return systems.getOrDefault(system, Optional.empty()).isPresent();
    }

    /**
     * The temporary password of the new administrator.
     *
     * @throws ServiceUnavailableException when the system is not configured or does not answer;
     *                                     a {@link ServiceRefusedException} when it refuses (409 EMAIL_TAKEN)
     */
    public String register(SystemAdminForm form) {
        Optional<ServiceConnection> connection = systems.get(form.getSystem());
        if (connection == null) {
            throw new ServiceUnavailableException("Oficialía does not know the system " + form.getSystem());
        }
        if (connection.isEmpty()) {
            return simulate(form);
        }
        ServiceConnection system = connection.get();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", form.getFullName());
        body.put("firstName", form.getFirstName());
        body.put("lastName", form.getLastName());
        body.put("email", form.getEmail());
        if (form.needsCourt()) {
            body.put("courtCode", form.getCourtCode());
        }
        String password = system.post("/api/v1/admins", body, Map.of()).path("data").path("temporaryPassword")
            .asString("");
        if (password.isEmpty()) {
            throw new ServiceUnavailableException("The " + form.getSystemLabel()
                + " system answered without a temporary password");
        }
        return password;
    }

    private String simulate(SystemAdminForm form) {
        String key = form.getSystem() + ":" + form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (!simulatedEmails.add(key)) {
            throw new ServiceRefusedException(form.getSystemLabel(), 409, "EMAIL_TAKEN");
        }
        return TemporaryPassword.generate();
    }
}
