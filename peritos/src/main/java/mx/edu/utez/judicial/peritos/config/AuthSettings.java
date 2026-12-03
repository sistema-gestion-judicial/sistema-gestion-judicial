package mx.edu.utez.judicial.peritos.config;

public final class AuthSettings {

    public static final int MAX_FAILED_ATTEMPTS = 3;
    public static final int LOCK_MINUTES = 15;
    public static final int SESSION_TIMEOUT_MINUTES = 20;
    public static final int PASSWORD_MIN_LENGTH = 8;

    private AuthSettings() {
    }
}
