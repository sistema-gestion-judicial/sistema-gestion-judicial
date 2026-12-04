package mx.edu.utez.judicial.peritos.dao;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import mx.edu.utez.judicial.peritos.model.ExpertDocument;

public class InMemoryExpertDocumentDao implements ExpertDocumentDao {

    private static final InMemoryExpertDocumentDao INSTANCE = new InMemoryExpertDocumentDao();

    private final ConcurrentMap<Long, ExpertDocument> documentsById = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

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
        return id;
    }
}
