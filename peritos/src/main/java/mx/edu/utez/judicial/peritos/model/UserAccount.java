package mx.edu.utez.judicial.peritos.model;

public record UserAccount(User user, String passwordHash, boolean active) {

    @Override
    public String toString() {
        return "UserAccount[email=" + user.getEmail() + ", active=" + active + "]";
    }
}
