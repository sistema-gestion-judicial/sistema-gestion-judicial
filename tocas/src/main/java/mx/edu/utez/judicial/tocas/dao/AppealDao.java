package mx.edu.utez.judicial.tocas.dao;

import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcLegacyStore;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.model.Appeal;

import java.util.ArrayList;
import java.util.List;

/** Hybrid: MySQL when available, MemoryStore otherwise (see Persistence). */
public class AppealDao {

    public List<Appeal> findByOwner(int ownerId) {
        return Persistence.call(() -> JdbcLegacyStore.appealsByOwner(ownerId), () -> {
            List<Appeal> result = new ArrayList<>();
            for (Appeal a : MemoryStore.get().appeals.values()) {
                if (a.getOwnerId() == ownerId) result.add(a);
            }
            return result;
        });
    }

    public Appeal findById(int id) {
        return Persistence.call(() -> JdbcLegacyStore.appealById(id).orElse(null), () -> MemoryStore.get().appeals.get(id));
    }

    /** The case file of origin of every concluded toca, for Oficialía. */
    public List<String> concludedOriginFiles() {
        return Persistence.call(JdbcLegacyStore::concludedOriginFiles, () -> {
            List<String> result = new ArrayList<>();
            for (Appeal a : MemoryStore.get().appeals.values()) {
                if (a.isConcluded()) result.add(a.getOriginFile());
            }
            return result;
        });
    }

    public void update(Appeal appeal) {
        Persistence.run(() -> JdbcLegacyStore.concludeAppeal(appeal), () -> MemoryStore.get().appeals.put(appeal.getId(), appeal));
    }
}
