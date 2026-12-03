package mx.edu.utez.judicial.peritos.dao;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.ExpertDocument;

public class InMemoryExpertDocumentDao implements ExpertDocumentDao {

    private static final InMemoryExpertDocumentDao INSTANCE =
        new InMemoryExpertDocumentDao(InMemoryExpertDao.getInstance(), InMemoryAuditLogDao.getInstance());

    private final ConcurrentMap<Long, ExpertDocument> documentsById = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final InMemoryExpertDao experts;
    private final InMemoryAuditLogDao auditLog;

    public InMemoryExpertDocumentDao() {
        this(null, new InMemoryAuditLogDao());
    }

    public InMemoryExpertDocumentDao(InMemoryExpertDao experts, InMemoryAuditLogDao auditLog) {
        this.experts = experts;
        this.auditLog = auditLog;
    }

    public static InMemoryExpertDocumentDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<ExpertDocument> findByExpert(long expertId) {
        return documentsById.values().stream()
            .filter(document -> document.getExpertId() == expertId)
            .sorted(Comparator.comparing(ExpertDocument::getUploadedAt).thenComparing(ExpertDocument::getId))
            .toList();
    }

    @Override
    public long insert(ExpertDocument document) {
        long id = nextId.getAndIncrement();
        documentsById.put(id, document.withId(id));
        if (experts != null) {
            experts.findById(document.getExpertId()).ifPresent(expert -> auditLog.record(
                AuditEntry.ofExpert(AuditAction.DOCUMENT_UPLOADED, expert, document.getFileName())));
        }
        return id;
    }
}
