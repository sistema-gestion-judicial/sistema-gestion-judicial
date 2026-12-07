package mx.edu.utez.judicial.oficialia.client;

import java.util.List;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;

/**
 * Asks the Audiencias system for the desks that can hold the hearings of a new case file (DFR 3.5, #123).
 */
public interface HearingDeskClient {

    /**
     * The names of the active desks of the court that hear the subject matter, for example "Mesa 2"; empty when
     * the court has none.
     *
     * @throws ServiceUnavailableException when the Audiencias system does not answer
     */
    List<String> desksFor(String courtCode, String matter);
}
