package mx.edu.utez.judicial.audiencias.client;


import java.util.Optional;

/**
 * Where Oficialía is and the key Audiencias sends in X-Api-Key. Both come from the environment
 * (OFICIALIA_API_URL and OFICIALIA_API_KEY); there is no default for either, so a missing value is
 * noticed instead of silently pointing at the wrong server.
 */
public record OficialiaSettings(String baseUrl, String apiKey) {

    public static Optional<OficialiaSettings> fromEnvironment() {
        return of(System.getenv("OFICIALIA_API_URL"), System.getenv("OFICIALIA_API_KEY"));
    }

    static Optional<OficialiaSettings> of(String url, String key) {
        if (url == null || url.isBlank() || key == null || key.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new OficialiaSettings(url.trim().replaceAll("/+$", ""), key.trim()));
    }
}
