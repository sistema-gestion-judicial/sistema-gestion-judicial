package mx.edu.utez.judicial.oficialia.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import mx.edu.utez.judicial.oficialia.client.HearingDeskClient;
import mx.edu.utez.judicial.oficialia.client.HearingDeskClients;
import mx.edu.utez.judicial.oficialia.dao.DemandRequestDao;
import mx.edu.utez.judicial.oficialia.dao.OficialiaDaos;
import mx.edu.utez.judicial.oficialia.exception.AccessDeniedException;
import mx.edu.utez.judicial.oficialia.exception.BusinessRuleException;
import mx.edu.utez.judicial.oficialia.exception.ServiceUnavailableException;
import mx.edu.utez.judicial.oficialia.model.DemandRequest;
import mx.edu.utez.judicial.oficialia.model.DuplicityMatch;
import mx.edu.utez.judicial.oficialia.model.RequestStatus;
import mx.edu.utez.judicial.oficialia.model.RulingForm;
import mx.edu.utez.judicial.oficialia.model.User;

/**
 * Rules a demand request as admissible or inadmissible (RF 3.5). The ruling cannot be undone.
 */
public class RulingService {

    private static final Logger LOG = Logger.getLogger(RulingService.class.getName());
    private static final HearingDeskClient SHARED_DESK_CLIENT = HearingDeskClients.fromEnvironment(System::getenv);

    private final DemandRequestDao demandRequestDao;
    private final DemandRequestService demandRequestService;
    private final HearingDeskClient hearingDeskClient;
    private final DuplicityService duplicityService;
    private final Clock clock;

    public RulingService() {
        this(OficialiaDaos.demandRequests(), SHARED_DESK_CLIENT, new DuplicityService(), Clock.systemDefaultZone());
    }

    public RulingService(DemandRequestDao demandRequestDao, HearingDeskClient hearingDeskClient, Clock clock) {
        this(demandRequestDao, hearingDeskClient, new DuplicityService(demandRequestDao), clock);
    }

    public RulingService(DemandRequestDao demandRequestDao, HearingDeskClient hearingDeskClient,
                         DuplicityService duplicityService, Clock clock) {
        this.demandRequestDao = demandRequestDao;
        this.duplicityService = duplicityService;
        this.demandRequestService = new DemandRequestService(demandRequestDao);
        this.hearingDeskClient = hearingDeskClient;
        this.clock = clock;
    }

    /**
     * Returns a request the user may rule: from their court, still pending, and the user is the clerk.
     *
     * @throws AccessDeniedException when the user is not the clerk or the request is from another court
     * @throws BusinessRuleException when the request was already ruled
     */
    public DemandRequest getRulable(String folio, User user) {
        if (!user.isClerk()) {
            throw new AccessDeniedException("Solo la Oficial de Partes puede calificar solicitudes.");
        }
        DemandRequest request = demandRequestService.getForCourt(folio, user.getCourtName());
        if (!request.isPending()) {
            throw new BusinessRuleException("La solicitud " + request.getFolio()
                    + " ya fue calificada como " + request.getStatus().getLabel().toLowerCase(Locale.ROOT)
                    + " y su estado no puede cambiar.");
        }
        return request;
    }

    /**
     * Another active lawsuit or pending request with the same party and matter, checked again at ruling time:
     * an equal request registered after this one never warned this one. The clerk decides; it does not block.
     */
    public Optional<DuplicityMatch> duplicityWarning(DemandRequest request) {
        return duplicityService.findMatch(request);
    }

    /**
     * Applies a valid ruling. An admissible request gets its case file number first, saved together with
     * the ruling; the desk is asked for afterwards, outside that transaction, so the case file keeps its
     * number even when the Audiencias system does not answer and the desk stays pending (DFR 3.5).
     */
    public synchronized DemandRequest rule(String folio, User user, RulingForm form) {
        DemandRequest request = getRulable(folio, user);
        LocalDateTime now = LocalDateTime.now(clock);
        if (form.getDecision() == RequestStatus.ADMISSIBLE) {
            String caseFileNumber = demandRequestDao.admit(request, user, now, form.observationsOrNull());
            String desk = askForDesk(caseFileNumber, request.getCourtCode(), request.getMatter());
            if (desk != null) {
                demandRequestDao.assignHearingDesk(caseFileNumber, desk, LocalDateTime.now(clock));
            }
        } else {
            demandRequestDao.reject(request, form.getReason(), user, now, form.observationsOrNull());
        }
        return demandRequestDao.findByFolio(folio).orElseThrow();
    }

    /**
     * Asks the hearings service again for the desk of every admissible request still waiting for one, and
     * records each desk it gives (DFR 3.5). Stops at the first time the service does not answer.
     *
     * @return how many desks were assigned
     */
    public synchronized int assignPendingDesks() {
        int assigned = 0;
        for (DemandRequest request : demandRequestDao.findAll()) {
            if (request.getStatus() != RequestStatus.ADMISSIBLE || !request.isDeskPending()) {
                continue;
            }
            String desk = askForDesk(request.getCaseFileNumber(), request.getCourtCode(), request.getMatter());
            if (desk == null) {
                break;
            }
            demandRequestDao.assignHearingDesk(request.getCaseFileNumber(), desk, LocalDateTime.now(clock));
            assigned++;
        }
        return assigned;
    }

    /**
     * The desk of the court for the subject matter that holds the fewest case files, so the work is shared out;
     * null, and the desk stays pending, when Audiencias does not answer or the court has no desk for the matter.
     */
    private String askForDesk(String caseFileNumber, String courtCode, String matter) {
        try {
            List<String> desks = hearingDeskClient.desksFor(courtCode, matter);
            if (desks.isEmpty()) {
                LOG.warning(() -> "Desk of " + caseFileNumber + " still pending: court " + courtCode
                    + " has no desk for " + matter + " in Audiencias");
                return null;
            }
            Map<String, Long> load = demandRequestDao.findAll().stream()
                .filter(request -> courtCode.equals(request.getCourtCode()) && request.getDeskName() != null)
                .collect(Collectors.groupingBy(DemandRequest::getDeskName, Collectors.counting()));
            // On a tie the order Audiencias gives decides
            return desks.stream().min(Comparator.comparing(desk -> load.getOrDefault(desk, 0L))).orElseThrow();
        } catch (ServiceUnavailableException e) {
            // A wrong key or a subject matter without desks does not fix itself: the log says why it waits
            LOG.warning(() -> "Desk of " + caseFileNumber + " still pending: " + e.getMessage());
            return null;
        }
    }
}
