package mx.edu.utez.judicial.peritos.dao;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import mx.edu.utez.judicial.peritos.model.AuditEntry;

public class InMemoryAuditLogDao implements AuditLogDao {

    private static final InMemoryAuditLogDao INSTANCE = new InMemoryAuditLogDao();

    private final List<AuditEntry> entries = new CopyOnWriteArrayList<>();
    private final AtomicLong nextId = new AtomicLong(1);

    public static InMemoryAuditLogDao getInstance() {
        return INSTANCE;
    }

    void record(AuditEntry entry) {
        entries.add(entry.withId(nextId.getAndIncrement()));
    }

    @Override
    public List<AuditEntry> findAll() {
        return entries.stream()
            .sorted(Comparator.comparing(AuditEntry::getOccurredAt).thenComparing(AuditEntry::getId).reversed())
            .toList();
    }
}
