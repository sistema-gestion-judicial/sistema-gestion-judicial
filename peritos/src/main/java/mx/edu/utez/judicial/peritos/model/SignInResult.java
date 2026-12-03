package mx.edu.utez.judicial.peritos.model;

public record SignInResult(Status status, User user, long lockedMinutes) {

    public enum Status {
        SIGNED_IN,
        INVALID_CREDENTIALS,
        INACTIVE_ACCOUNT,
        LOCKED
    }

    public static SignInResult signedIn(User user) {
        return new SignInResult(Status.SIGNED_IN, user, 0);
    }

    public static SignInResult invalidCredentials() {
        return new SignInResult(Status.INVALID_CREDENTIALS, null, 0);
    }

    public static SignInResult inactiveAccount() {
        return new SignInResult(Status.INACTIVE_ACCOUNT, null, 0);
    }

    public static SignInResult locked(long minutes) {
        return new SignInResult(Status.LOCKED, null, minutes);
    }
}
