package mx.edu.utez.judicial.audiencias.service;

import java.util.Optional;
import mx.edu.utez.judicial.audiencias.dao.user.UserDao;
import mx.edu.utez.judicial.audiencias.model.user.User;

public class ServiceAuth {

    private final UserDao userDao;

    public ServiceAuth(UserDao userDao) {
        this.userDao = userDao;
    }

    public Optional<User> authenticate(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return Optional.empty();
        }

        String normalizedEmail = email.trim();
        String storedPassword = userDao.authenticate(normalizedEmail);

        if (storedPassword == null || !storedPassword.equals(password)) {
            return Optional.empty();
        }

        return userDao.findByEmail(normalizedEmail)
            .filter(user -> Boolean.TRUE.equals(user.getStatus()));
    }
}
