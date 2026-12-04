package mx.edu.utez.judicial.oficialia.client;

import java.util.function.Function;

/**
 * The Tocas client the application uses: the real one when OFICIALIA_TOCAS_URL is set, otherwise the sample one,
 * so development works without the Tocas system.
 */
public final class ChamberClients {

    private ChamberClients() {
    }

    public static ChamberClient fromEnvironment(Function<String, String> env) {
        return ServiceConnection.fromEnvironment("Tocas", "OFICIALIA_TOCAS", env)
            .<ChamberClient>map(HttpChamberClient::new)
            .orElseGet(SampleChamberClient::new);
    }
}
