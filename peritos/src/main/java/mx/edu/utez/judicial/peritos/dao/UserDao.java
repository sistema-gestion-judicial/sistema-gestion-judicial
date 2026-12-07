package mx.edu.utez.judicial.peritos.dao;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import mx.edu.utez.judicial.peritos.model.UserAccount;
import mx.edu.utez.judicial.peritos.model.UserRole;

public interface UserDao {

    long count();

    Optional<UserAccount> findByEmail(String email);

    Optional<UserAccount> findById(long id);

    boolean emailTaken(String email, Long ownExpertId);

    long insert(String firstName, String lastName, String email, UserRole role, Long expertId, String passwordHash,
                boolean mustChangePassword);

    void updatePassword(long id, String passwordHash, boolean mustChangePassword);

    Optional<LocalDateTime> noticesSeenAt(long id);

    void markNoticesSeen(long id, LocalDateTime at);

    static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
