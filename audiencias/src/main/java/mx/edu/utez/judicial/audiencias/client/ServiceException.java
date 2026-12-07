package mx.edu.utez.judicial.audiencias.client;

/** Another system did not answer, or answered with an error. Status 0 means it did not answer at all. */
public class ServiceException extends RuntimeException {

    private final String system;
    private final int status;
    private final String errorCode;

    public ServiceException(String system, int status, String errorCode, String message) {
        super(message);
        this.system = system;
        this.status = status;
        this.errorCode = errorCode;
    }

    public String getSystem() {
        return system;
    }

    public int getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
