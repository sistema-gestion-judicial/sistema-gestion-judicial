package mx.edu.utez.judicial.tocas.dao;

import mx.edu.utez.judicial.tocas.dao.jdbc.JdbcLegacyStore;
import mx.edu.utez.judicial.tocas.db.Persistence;
import mx.edu.utez.judicial.tocas.model.AuditEntry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Hybrid: MySQL when available, MemoryStore otherwise (see Persistence). */
public class AuditDao {

    /** Newest first. */
    public List<AuditEntry> findByAppeal(int appealId) {
        return Persistence.call(() -> JdbcLegacyStore.auditByAppeal(appealId), () -> {
            List<AuditEntry> result = new ArrayList<>();
            for (AuditEntry e : MemoryStore.get().audit) {
                if (e.getAppealId() == appealId) result.add(e);
            }
            result.sort(Comparator.comparing(AuditEntry::getTimestamp).reversed());
            return result;
        });
    }

    public void add(AuditEntry entry) {
        Persistence.run(() -> JdbcLegacyStore.addAudit(entry), () -> {
            entry.setId(MemoryStore.get().auditSeq.incrementAndGet());
            MemoryStore.get().audit.add(entry);
        });
    }
}
