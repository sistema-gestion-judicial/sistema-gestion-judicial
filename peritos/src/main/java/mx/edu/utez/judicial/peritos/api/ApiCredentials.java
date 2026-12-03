package mx.edu.utez.judicial.peritos.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class ApiCredentials {

    public static final String VARIABLE = "PERITOS_API_KEYS";

    private final Map<String, byte[]> keysBySystem = new LinkedHashMap<>();

    public ApiCredentials(String definition) {
        if (definition == null) {
            return;
        }
        for (String entry : definition.split(";")) {
            String[] parts = entry.split("=", 2);
            if (parts.length == 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
                keysBySystem.put(parts[0].trim(), parts[1].trim().getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    public static ApiCredentials fromEnvironment() {
        String value = System.getenv(VARIABLE);
        return new ApiCredentials(value != null ? value : System.getProperty(VARIABLE));
    }

    public Optional<String> systemFor(String key) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        byte[] given = key.trim().getBytes(StandardCharsets.UTF_8);
        String match = null;
        for (Map.Entry<String, byte[]> entry : keysBySystem.entrySet()) {
            if (MessageDigest.isEqual(entry.getValue(), given)) {
                match = entry.getKey();
            }
        }
        return Optional.ofNullable(match);
    }

    public boolean isEmpty() {
        return keysBySystem.isEmpty();
    }
}
