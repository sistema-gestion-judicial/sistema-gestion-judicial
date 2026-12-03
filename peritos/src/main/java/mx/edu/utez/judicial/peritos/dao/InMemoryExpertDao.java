package mx.edu.utez.judicial.peritos.dao;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.UserRole;

public class InMemoryExpertDao implements ExpertDao {

    private static final InMemoryExpertDao INSTANCE = new InMemoryExpertDao(InMemoryAuditLogDao.getInstance());

    private final ConcurrentMap<Long, Expert> expertsById = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final List<String> statusReasons = new CopyOnWriteArrayList<>();
    private final InMemoryAuditLogDao auditLog;
    private final InMemoryUserDao accounts = new InMemoryUserDao(this::findById);

    public InMemoryExpertDao() {
        this(new InMemoryAuditLogDao());
    }

    public InMemoryExpertDao(InMemoryAuditLogDao auditLog) {
        this.auditLog = auditLog;
    }

    public InMemoryAuditLogDao auditLog() {
        return auditLog;
    }

    public InMemoryUserDao accounts() {
        return accounts;
    }

    public static InMemoryExpertDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<Expert> findAll() {
        return expertsById.values().stream()
            .sorted(Comparator.comparing(Expert::getLastName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Expert::getFirstName, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    @Override
    public Optional<Expert> findById(long id) {
        return Optional.ofNullable(expertsById.get(id));
    }

    @Override
    public synchronized void issueAccountPassword(Expert expert, String passwordHash) {
        accounts.issueExpertPassword(expert, passwordHash);
        auditLog.record(AuditEntry.ofExpert(AuditAction.EXPERT_PASSWORD_ISSUED, expert, null));
    }

    @Override
    public synchronized long insert(Expert expert, String accountPasswordHash) {
        rejectDuplicates(expert, null);
        long id = nextId.getAndIncrement();
        expertsById.put(id, expert.withId(id));
        if (accountPasswordHash != null) {
            accounts.insert(expert.getFirstName(), expert.getLastName(), expert.getEmail(), UserRole.EXPERT, id,
                accountPasswordHash, true);
        }
        auditLog.record(AuditEntry.ofExpert(AuditAction.EXPERT_REGISTERED, expert.withId(id), null));
        return id;
    }

    @Override
    public synchronized void update(Expert expert) {
        if (!expertsById.containsKey(expert.getId())) {
            return;
        }
        rejectDuplicates(expert, expert.getId());
        expertsById.put(expert.getId(), expert);
        accounts.updateExpertAccount(expert);
        auditLog.record(AuditEntry.ofExpert(AuditAction.EXPERT_UPDATED, expert, null));
    }

    @Override
    public synchronized void changeStatus(long id, boolean active, String reason) {
        Expert expert = expertsById.get(id);
        if (expert == null) {
            return;
        }
        expertsById.put(id, expert.withActive(active));
        statusReasons.add(reason);
        auditLog.record(AuditEntry.ofExpert(active ? AuditAction.EXPERT_ACTIVATED : AuditAction.EXPERT_DEACTIVATED,
            expert.withActive(active), reason));
    }

    public List<String> statusReasons() {
        return List.copyOf(statusReasons);
    }

    private void rejectDuplicates(Expert expert, Long ownId) {
        for (Expert existing : expertsById.values()) {
            if (existing.getId().equals(ownId)) {
                continue;
            }
            if (existing.getEmail().equalsIgnoreCase(expert.getEmail())) {
                throw new DuplicateExpertException(DuplicateExpertException.Field.EMAIL, expert.getEmail(), null);
            }
            if (existing.getProfessionalLicense().equals(expert.getProfessionalLicense())) {
                throw new DuplicateExpertException(DuplicateExpertException.Field.PROFESSIONAL_LICENSE,
                    expert.getProfessionalLicense(), null);
            }
        }
    }
}
