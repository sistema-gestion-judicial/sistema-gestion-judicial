package mx.edu.utez.judicial.oficialia.client;

import java.util.function.Function;

/**
 * The Tocas client the application uses: the real one when OFICIALIA_TOCAS_URL is set, otherwise the sample one,
 * so development works without the Tocas system.
 */
public final class ChamberClients {

    private ChamberClients() {
    }

    /** The district of the court in the catalog; null when the court is unknown or the catalog cannot be read. */
    static String districtOf(String courtCode) {
        try {
            return mx.edu.utez.judicial.oficialia.dao.OficialiaDaos.catalogs().findCourt(courtCode)
                .map(mx.edu.utez.judicial.oficialia.model.Court::getDistrictCode).orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static ChamberClient fromEnvironment(Function<String, String> env) {
        return ServiceConnection.fromEnvironment("Tocas", "OFICIALIA_TOCAS", env)
            .<ChamberClient>map(tocas -> new HttpChamberClient(tocas, ChamberClients::districtOf))
            .orElseGet(SampleChamberClient::new);
    }
}
