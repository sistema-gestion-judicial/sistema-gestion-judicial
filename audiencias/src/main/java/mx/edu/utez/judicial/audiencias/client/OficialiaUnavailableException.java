package mx.edu.utez.judicial.audiencias.client;

/** Oficialía did not answer, rejected the API key or answered something that cannot be read. */
public class OficialiaUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public OficialiaUnavailableException(String message) {
        super(message);
    }

    public OficialiaUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
