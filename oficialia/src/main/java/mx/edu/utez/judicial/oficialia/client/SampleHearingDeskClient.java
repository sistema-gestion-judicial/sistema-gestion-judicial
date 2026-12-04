package mx.edu.utez.judicial.oficialia.client;

import java.util.List;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;

/**
 * The same four desks for every court and subject matter when OFICIALIA_AUDIENCIAS_URL is not set, so development
 * works without Audiencias. Start Tomcat with -Doficialia.hearings.offline=true to try the "desk pending" case.
 */
public class SampleHearingDeskClient implements HearingDeskClient {

    private static final List<String> DESKS = List.of("Mesa 1", "Mesa 2", "Mesa 3", "Mesa 4");

    @Override
    public List<String> desksFor(String courtCode, String matter) {
        if (Boolean.getBoolean("oficialia.hearings.offline")) {
            throw new ServiceUnavailableException("The Audiencias system did not answer");
        }
        return DESKS;
    }
}
