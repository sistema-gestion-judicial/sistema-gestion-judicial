package mx.edu.utez.judicial.peritos.dao;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import mx.edu.utez.judicial.peritos.model.Expert;

public class InMemoryExpertDao implements ExpertDao {

    private static final InMemoryExpertDao INSTANCE = new InMemoryExpertDao();

    private final ConcurrentMap<Long, Expert> expertsById = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final List<String> statusReasons = new CopyOnWriteArrayList<>();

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
    public synchronized long insert(Expert expert) {
        rejectDuplicates(expert, null);
        long id = nextId.getAndIncrement();
        expertsById.put(id, expert.withId(id));
        return id;
    }

    @Override
    public synchronized void update(Expert expert) {
        if (!expertsById.containsKey(expert.getId())) {
            return;
        }
        rejectDuplicates(expert, expert.getId());
        expertsById.put(expert.getId(), expert);
    }

    @Override
    public synchronized void changeStatus(long id, boolean active, String reason) {
        Expert expert = expertsById.get(id);
        if (expert == null) {
            return;
        }
        expertsById.put(id, expert.withActive(active));
        statusReasons.add(reason);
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
