package mx.edu.utez.judicial.audiencias.filter;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The keys of the systems allowed to call the API, from AUDIENCIAS_API_KEYS, separated by commas. A key can
 * carry the name of its system, as Oficialía and Peritos write theirs: "oficialia=k1,peritos=k2". Plain keys
 * ("k1,k2") still work, without a name. Only the key named oficialia may create administrators.
 */
public final class ApiCredentials {
    private static final String ENV_VAR = "AUDIENCIAS_API_KEYS";
    /** Key to the name of its system; empty for a key written without a name. */
    private final Map<String, String> systemsByKey;

    public ApiCredentials() {
        this(System.getenv(ENV_VAR));
    }

    public ApiCredentials(String rawKeys) {
        if (rawKeys == null || rawKeys.isBlank()) {
            this.systemsByKey = Collections.emptyMap();
            return;
        }
        Map<String, String> keys = new LinkedHashMap<>();
        for (String entry : rawKeys.split(",")) {
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int equals = trimmed.indexOf('=');
            if (equals > 0 && equals < trimmed.length() - 1) {
                keys.put(trimmed.substring(equals + 1).trim(), trimmed.substring(0, equals).trim().toLowerCase());
            } else {
                keys.put(trimmed, "");
            }
        }
        this.systemsByKey = Collections.unmodifiableMap(keys);
    }

    public boolean isValid(String apiKey) {
        return systemFor(apiKey).isPresent();
    }

    /** The name of the system that owns the key ("" when the key has none); empty when the key is not valid. */
    public Optional<String> systemFor(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(systemsByKey.get(apiKey.trim()));
    }
}
