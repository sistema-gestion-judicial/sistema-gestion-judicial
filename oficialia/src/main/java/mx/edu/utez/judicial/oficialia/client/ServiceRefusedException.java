package mx.edu.utez.judicial.oficialia.client;

import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;

/** The other system answered, but not with a 2xx: its status and the code of its {"error": ...} body. */
public class ServiceRefusedException extends ServiceUnavailableException {

    private final int status;
    private final String errorCode;

    public ServiceRefusedException(String system, int status, String errorCode) {
        super("The " + system + " system answered " + status + " " + errorCode);
        this.status = status;
        this.errorCode = errorCode;
    }

    public int getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
