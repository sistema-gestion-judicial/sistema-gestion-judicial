package mx.edu.utez.judicial.oficialia.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.edu.utez.judicial.oficialia.dao.DemandRequestDao;
import mx.edu.utez.judicial.oficialia.dao.OficialiaDaos;
import mx.edu.utez.judicial.oficialia.dao.UserDao;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.model.ClerkWorkload;
import mx.edu.utez.judicial.oficialia.model.DemandRequest;
import mx.edu.utez.judicial.oficialia.model.RequestStatus;
import mx.edu.utez.judicial.oficialia.model.User;
import mx.edu.utez.judicial.oficialia.model.UserRole;
import mx.edu.utez.judicial.oficialia.model.UserSummary;

/**
 * Summary of the work of each Oficial de Partes for the administrator of their court: how many requests each
 * one registered and ruled, and how many were admissible. Only counts leave this class; the administrator
 * never sees the requests themselves (they are confidential, RF 3).
 */
public class WorkloadService {

    private final DemandRequestDao demandRequestDao;
    private final UserDao userDao;

    public WorkloadService() {
        this(OficialiaDaos.demandRequests(), OficialiaDaos.users());
    }

    public WorkloadService(DemandRequestDao demandRequestDao, UserDao userDao) {
        this.demandRequestDao = demandRequestDao;
        this.userDao = userDao;
    }

    /**
     * Every clerk of the administrator's court, including those with no work yet, plus anyone who no longer
     * has an account there but did work in the court. Ordered by the most requests handled.
     *
     * @throws AccessDeniedException when the user is not the administrator of a court
     */
    public List<ClerkWorkload> summaryFor(User admin) {
        if (admin == null || !admin.isCourtAdmin() || admin.getCourtName() == null) {
            throw new AccessDeniedException("Solo el administrador del juzgado ve la carga de trabajo.");
        }
        Map<String, Counter> counters = new LinkedHashMap<>();
        for (UserSummary user : userDao.findByCourt(admin.getCourtName())) {
            if (user.getRole() == UserRole.CLERK) {
                counters.put(user.getFullName(), new Counter(user.isActive()));
            }
        }
        for (DemandRequest request : demandRequestDao.findAll()) {
            if (!admin.getCourtName().equals(request.getCourtName())) {
                continue;
            }
            if (request.getCapturedBy() != null) {
                Counter capturer = counters.computeIfAbsent(request.getCapturedBy(), name -> new Counter(false));
                capturer.registered++;
                if (request.isPending()) {
                    capturer.pending++;
                }
            }
            if (!request.isPending() && request.getRuledBy() != null) {
                Counter ruler = counters.computeIfAbsent(request.getRuledBy(), name -> new Counter(false));
                ruler.ruled++;
                if (request.getStatus() == RequestStatus.ADMISSIBLE) {
                    ruler.admissible++;
                } else {
                    ruler.inadmissible++;
                }
            }
        }
        List<ClerkWorkload> summary = new ArrayList<>();
        counters.forEach((name, c) -> summary.add(
            new ClerkWorkload(name, c.active, c.registered, c.ruled, c.admissible, c.inadmissible, c.pending)));
        summary.sort(Comparator.comparingInt((ClerkWorkload w) -> w.registered() + w.ruled()).reversed()
            .thenComparing(ClerkWorkload::clerkName));
        return summary;
    }

    private static final class Counter {
        private final boolean active;
        private int registered;
        private int ruled;
        private int admissible;
        private int inadmissible;
        private int pending;

        private Counter(boolean active) {
            this.active = active;
        }
    }
}
