package mx.edu.utez.judicial.tocas.dao;

import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcLegacyStore;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.model.User;

/** Hybrid: MySQL when available, MemoryStore otherwise (see Persistence). */
public class UserDao {

    public User findByEmail(String email) {
        return Persistence.call(() -> JdbcLegacyStore.userByEmail(email).orElse(null), () -> {
            for (User u : MemoryStore.get().users.values()) {
                if (u.getEmail().equalsIgnoreCase(email)) return u;
            }
            return null;
        });
    }

    public User findById(int id) {
        return Persistence.call(() -> JdbcLegacyStore.userById(id).orElse(null), () -> MemoryStore.get().users.get(id));
    }
}
