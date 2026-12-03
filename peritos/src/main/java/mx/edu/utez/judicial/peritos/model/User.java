package mx.edu.utez.judicial.peritos.model;

import java.io.Serializable;

public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private final long id;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final UserRole role;
    private final Long expertId;
    private final boolean mustChangePassword;

    public User(long id, String firstName, String lastName, String email, UserRole role, Long expertId,
                boolean mustChangePassword) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.role = role;
        this.expertId = expertId;
        this.mustChangePassword = mustChangePassword;
    }

    public long getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public String getInitials() {
        return initial(firstName) + initial(lastName);
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    public String getRoleLabel() {
        return role.getLabel();
    }

    public Long getExpertId() {
        return expertId;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public boolean isExpert() {
        return role == UserRole.EXPERT;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public User withPasswordChanged() {
        return new User(id, firstName, lastName, email, role, expertId, false);
    }

    private static String initial(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }
        return new String(Character.toChars(Character.toUpperCase(name.trim().codePointAt(0))));
    }
}
