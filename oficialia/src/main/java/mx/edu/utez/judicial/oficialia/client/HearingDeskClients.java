package mx.edu.utez.judicial.oficialia.client;

import java.util.function.Function;

/**
 * The hearings client the application uses: the real one when OFICIALIA_AUDIENCIAS_URL is set, otherwise the
 * sample one, so development works without the Audiencias system.
 */
public final class HearingDeskClients {

    private HearingDeskClients() {
    }

    public static HearingDeskClient fromEnvironment(Function<String, String> env) {
        return ServiceConnection.fromEnvironment("Audiencias", "OFICIALIA_AUDIENCIAS", env)
            .<HearingDeskClient>map(HttpHearingDeskClient::new)
            .orElseGet(SampleHearingDeskClient::new);
    }
}
