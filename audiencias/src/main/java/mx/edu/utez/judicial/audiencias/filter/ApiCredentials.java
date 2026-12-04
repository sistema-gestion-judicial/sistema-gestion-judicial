package mx.edu.utez.judicial.audiencias.filter;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

public final class ApiCredentials {
    private static final String ENV_VAR = "AUDIENCIAS_API_KEYS";
    private final Set<String> validKeys;

    public ApiCredentials() {
        this(System.getenv(ENV_VAR));
    }

    public ApiCredentials(String rawKeys) {
        if (rawKeys == null || rawKeys.isBlank()) {
            this.validKeys = Collections.emptySet();
        } else {
            this.validKeys = Arrays.stream(rawKeys.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        }
    }

    public boolean isValid(String apiKey) {
        return apiKey != null && !apiKey.isBlank() && validKeys.contains(apiKey.trim());
    }
}
