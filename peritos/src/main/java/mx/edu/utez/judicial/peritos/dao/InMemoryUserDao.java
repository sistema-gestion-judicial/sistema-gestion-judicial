package mx.edu.utez.judicial.peritos.dao;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongFunction;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.User;
import mx.edu.utez.judicial.peritos.model.UserAccount;
import mx.edu.utez.judicial.peritos.model.UserRole;

public class InMemoryUserDao implements UserDao {

    private final Map<Long, Stored> accountsById = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final Map<Long, LocalDateTime> noticesSeen = new ConcurrentHashMap<>();
    private final LongFunction<Optional<Expert>> experts;

    public InMemoryUserDao() {
        this(id -> Optional.empty());
    }

    InMemoryUserDao(LongFunction<Optional<Expert>> experts) {
        this.experts = experts;
    }

    public static InMemoryUserDao getInstance() {
        return InMemoryExpertDao.getInstance().accounts();
    }

    @Override
    public long count() {
        return accountsById.size();
    }

    @Override
    public Optional<UserAccount> findByEmail(String email) {
        String key = UserDao.normalize(email);
        return accountsById.values().stream()
            .filter(stored -> stored.email().equals(key))
            .findFirst()
            .map(this::toAccount);
    }

    @Override
    public Optional<UserAccount> findById(long id) {
        return Optional.ofNullable(accountsById.get(id)).map(this::toAccount);
    }

    @Override
    public boolean emailTaken(String email, Long ownExpertId) {
        String key = UserDao.normalize(email);
        return accountsById.values().stream()
            .anyMatch(stored -> stored.email().equals(key)
                && (stored.expertId() == null || !stored.expertId().equals(ownExpertId)));
    }

    @Override
    public synchronized long insert(String firstName, String lastName, String email, UserRole role, Long expertId,
                                    String passwordHash, boolean mustChangePassword) {
        if (emailTaken(email, null)) {
            throw new DuplicateExpertException(DuplicateExpertException.Field.EMAIL, email, null);
        }
        long id = nextId.getAndIncrement();
        accountsById.put(id, new Stored(id, firstName, lastName, UserDao.normalize(email), role, expertId,
            passwordHash, mustChangePassword, true));
        return id;
    }

    @Override
    public void updatePassword(long id, String passwordHash, boolean mustChangePassword) {
        accountsById.computeIfPresent(id, (key, stored) -> new Stored(stored.id(), stored.firstName(),
            stored.lastName(), stored.email(), stored.role(), stored.expertId(), passwordHash, mustChangePassword,
            stored.active()));
    }

    @Override
    public Optional<LocalDateTime> noticesSeenAt(long id) {
        return Optional.ofNullable(noticesSeen.get(id));
    }

    @Override
    public void markNoticesSeen(long id, LocalDateTime at) {
        noticesSeen.put(id, at);
    }

    synchronized void issueExpertPassword(Expert expert, String passwordHash) {
        Optional<Stored> account = accountsById.values().stream()
            .filter(stored -> expert.getId().equals(stored.expertId()))
            .findFirst();
        if (account.isPresent()) {
            updatePassword(account.get().id(), passwordHash, true);
        } else {
            insert(expert.getFirstName(), expert.getLastName(), expert.getEmail(), UserRole.EXPERT, expert.getId(),
                passwordHash, true);
        }
    }

    void updateExpertAccount(Expert expert) {
        accountsById.replaceAll((key, stored) -> expert.getId().equals(stored.expertId())
            ? new Stored(stored.id(), expert.getFirstName(), expert.getLastName(),
                UserDao.normalize(expert.getEmail()), stored.role(), stored.expertId(), stored.passwordHash(),
                stored.mustChangePassword(), stored.active())
            : stored);
    }

    private UserAccount toAccount(Stored stored) {
        Optional<Expert> expert = stored.expertId() == null ? Optional.empty() : experts.apply(stored.expertId());
        boolean usable = stored.active() && expert.map(Expert::isActive).orElse(stored.expertId() == null);
        User user = new User(stored.id(), stored.firstName(), stored.lastName(), stored.email(), stored.role(),
            stored.expertId(), stored.mustChangePassword());
        return new UserAccount(user, stored.passwordHash(), usable);
    }

    private record Stored(long id, String firstName, String lastName, String email, UserRole role, Long expertId,
                          String passwordHash, boolean mustChangePassword, boolean active) {
    }
}
