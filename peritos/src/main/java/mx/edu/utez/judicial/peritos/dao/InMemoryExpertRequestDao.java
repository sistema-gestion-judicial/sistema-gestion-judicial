package mx.edu.utez.judicial.peritos.dao;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestAnnex;
import mx.edu.utez.judicial.peritos.model.RequestStatus;

public class InMemoryExpertRequestDao implements ExpertRequestDao {

    private static final InMemoryExpertRequestDao INSTANCE =
        new InMemoryExpertRequestDao(InMemoryAuditLogDao.getInstance());

    private final ConcurrentMap<Long, ExpertRequest> requestsById = new ConcurrentHashMap<>();
    private final List<AssignmentRecord> history = new CopyOnWriteArrayList<>();
    private final ConcurrentMap<Integer, Integer> sequences = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final AtomicLong nextAnnexId = new AtomicLong(1);
    private final AtomicLong nextHistoryId = new AtomicLong(1);
    private final InMemoryAuditLogDao auditLog;

    public InMemoryExpertRequestDao() {
        this(new InMemoryAuditLogDao());
    }

    public InMemoryExpertRequestDao(InMemoryAuditLogDao auditLog) {
        this.auditLog = auditLog;
    }

    public static InMemoryExpertRequestDao getInstance() {
        return INSTANCE;
    }

    public InMemoryAuditLogDao auditLog() {
        return auditLog;
    }

    @Override
    public List<ExpertRequest> findAll() {
        return requestsById.values().stream()
            .sorted(Comparator.comparing(ExpertRequest::getReceivedAt).thenComparing(ExpertRequest::getId).reversed())
            .toList();
    }

    @Override
    public Optional<ExpertRequest> findById(long id) {
        return Optional.ofNullable(requestsById.get(id));
    }

    @Override
    public Optional<ExpertRequest> findByFolio(String folio) {
        return requestsById.values().stream().filter(request -> request.getFolio().equals(folio)).findFirst();
    }

    @Override
    public Optional<ExpertRequest> findByIdempotencyKey(String idempotencyKey) {
        return requestsById.values().stream()
            .filter(request -> request.getIdempotencyKey().equals(idempotencyKey))
            .findFirst();
    }

    @Override
    public synchronized ExpertRequest insert(ExpertRequest request, String actorType, String actorName) {
        Optional<ExpertRequest> existing = findByIdempotencyKey(request.getIdempotencyKey());
        if (existing.isPresent()) {
            return existing.get();
        }
        long id = nextId.getAndIncrement();
        int year = request.getReceivedAt().getYear();
        int sequence = sequences.merge(year, 1, Integer::sum);
        List<RequestAnnex> annexes = new ArrayList<>();
        for (RequestAnnex annex : request.getAnnexes()) {
            annexes.add(annex.withIds(nextAnnexId.getAndIncrement(), id));
        }
        ExpertRequest saved = request.withSaved(id, ExpertRequestFolio.of(year, sequence), annexes);
        requestsById.put(id, saved);
        auditLog.record(AuditEntry.ofRequest(AuditAction.REQUEST_RECEIVED, saved, actorType, actorName, null));
        return saved;
    }

    @Override
    public synchronized void markPending(long id, String actorType, String actorName) {
        ExpertRequest request = requestsById.get(id);
        if (request == null) {
            return;
        }
        ExpertRequest pending = request.withAssignment(RequestStatus.PENDING, null);
        requestsById.put(id, pending);
        auditLog.record(AuditEntry.ofRequest(AuditAction.REQUEST_PENDING, pending, actorType, actorName, null));
    }

    @Override
    public synchronized void assign(long id, AssignmentRecord assignment, AuditAction action, String actorType,
                                    String actorName) {
        ExpertRequest request = requestsById.get(id);
        if (request == null) {
            return;
        }
        ExpertRequest assigned = request.withAssignment(RequestStatus.ASSIGNED, assignment.getExpertId());
        requestsById.put(id, assigned);
        history.add(assignment.withId(nextHistoryId.getAndIncrement()));
        auditLog.record(AuditEntry.ofRequest(action, assigned, actorType, actorName, assignment.getReason()));
    }

    ExpertRequest changeStatus(long id, RequestStatus status) {
        return requestsById.computeIfPresent(id,
            (key, request) -> request.withAssignment(status, request.getExpertId()));
    }

    @Override
    public void recordNotice(long id, String actorType, String actorName) {
        ExpertRequest request = requestsById.get(id);
        if (request != null) {
            auditLog.record(AuditEntry.ofRequest(AuditAction.REQUEST_NOTIFIED, request, actorType, actorName, null));
        }
    }

    @Override
    public List<AssignmentRecord> findHistory(long requestId) {
        return history.stream()
            .filter(record -> record.getRequestId() == requestId)
            .sorted(Comparator.comparing(AssignmentRecord::getAssignedAt).thenComparing(AssignmentRecord::getId))
            .toList();
    }

    @Override
    public List<AssignmentRecord> findAllHistory() {
        return List.copyOf(history);
    }
}
