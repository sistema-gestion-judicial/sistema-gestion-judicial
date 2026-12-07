package mx.edu.utez.judicial.oficialia.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import mx.edu.utez.judicial.oficialia.dao.CaseFileDao;
import mx.edu.utez.judicial.oficialia.dao.DemandRequestDao;
import mx.edu.utez.judicial.oficialia.dao.InMemoryCaseFileDao;
import mx.edu.utez.judicial.oficialia.dao.OficialiaDaos;
import mx.edu.utez.judicial.oficialia.model.ActiveDemand;
import mx.edu.utez.judicial.oficialia.model.CaseFileState;
import mx.edu.utez.judicial.oficialia.model.DemandRequest;
import mx.edu.utez.judicial.oficialia.model.DuplicityCheckForm;
import mx.edu.utez.judicial.oficialia.model.DuplicityMatch;
import mx.edu.utez.judicial.oficialia.model.PartyRole;
import mx.edu.utez.judicial.oficialia.model.RequestStatus;

/**
 * Looks for an active lawsuit in any court with the same RFC or CURP in the same role and the same matter.
 * Active lawsuits are the admissible requests of SCD-2026, the requests still waiting to be ruled (so two equal
 * requests registered before either is ruled warn each other), plus sample lawsuits of other courts, until the
 * shared database of the 30 courts is available.
 */
public class DuplicityService {

    private static final List<ActiveDemand> OTHER_COURTS = List.of(
            new ActiveDemand("Juzgado de Jojutla", "Familiar", "Primera instancia", "TOSA850312ML4",
                    "PEGL800101HD1"),
            new ActiveDemand("Juzgado de Yautepec", "Civil", "Segunda instancia", "RUHJ900415ABC",
                    "MSU010203KL9"),
            new ActiveDemand("Juzgado de Cuernavaca", "Mercantil", "Primera instancia", "GAV020304QW1",
                    "FSU990101AA2"));

    private final Supplier<List<ActiveDemand>> activeDemands;

    public DuplicityService() {
        this(OficialiaDaos.demandRequests(), OficialiaDaos.caseFiles());
    }

    public DuplicityService(DemandRequestDao demandRequestDao) {
        this(demandRequestDao, new InMemoryCaseFileDao(demandRequestDao));
    }

    /**
     * Pending requests count from the moment they are registered. Admissible requests count as active lawsuits
     * as soon as they are ruled (RF 3.5), until another system reports that their case file concluded (DFR 3.6).
     */
    public DuplicityService(DemandRequestDao demandRequestDao, CaseFileDao caseFileDao) {
        this.activeDemands = () -> {
            List<ActiveDemand> demands = new ArrayList<>(OTHER_COURTS);
            Map<String, CaseFileState> states = caseFileDao.findStates();
            demandRequestDao.findAll().stream()
                    .filter(request -> request.isPending() || (request.getStatus() == RequestStatus.ADMISSIBLE
                            && !isConcluded(states.get(request.getCaseFileNumber()))))
                    .map(DuplicityService::toActiveDemand)
                    .forEach(demands::add);
            return demands;
        };
    }

    public DuplicityService(List<ActiveDemand> activeDemands) {
        List<ActiveDemand> copy = List.copyOf(activeDemands);
        this.activeDemands = () -> copy;
    }

    private static boolean isConcluded(CaseFileState state) {
        return state != null && state.concludedAt() != null;
    }

    public Optional<DuplicityMatch> findMatch(DuplicityCheckForm form) {
        return findMatch(form, null);
    }

    /**
     * Same check, leaving out the request with the given folio: a request being corrected is not a duplicate
     * of itself.
     */
    public Optional<DuplicityMatch> findMatch(DuplicityCheckForm form, String excludedFolio) {
        String plaintiffId = form.isPlaintiffAnonymous() ? null : form.getPlaintiffId();
        String defendantId = form.isDefendantUnknown() ? null : form.getDefendantId();
        return findMatch(form.getMatter(), plaintiffId, defendantId, excludedFolio);
    }

    /**
     * Checks a registered request against every other active lawsuit, so the clerk is warned again when ruling
     * it: the equal request may have been registered after this one.
     */
    public Optional<DuplicityMatch> findMatch(DemandRequest request) {
        return findMatch(request.getMatter(), request.getPlaintiff().getPersonId(),
                request.getDefendant().getPersonId(), request.getFolio());
    }

    private Optional<DuplicityMatch> findMatch(String matter, String plaintiffId, String defendantId,
                                               String excludedFolio) {
        for (ActiveDemand demand : activeDemands.get()) {
            if (demand.getFolio() != null && demand.getFolio().equals(excludedFolio)) {
                continue;
            }
            if (matter == null || !demand.getMatter().equalsIgnoreCase(matter)) {
                continue;
            }
            if (sameId(plaintiffId, demand.getPlaintiffId())) {
                return Optional.of(new DuplicityMatch(demand, PartyRole.PLAINTIFF));
            }
            if (sameId(defendantId, demand.getDefendantId())) {
                return Optional.of(new DuplicityMatch(demand, PartyRole.DEFENDANT));
            }
        }
        return Optional.empty();
    }

    private static boolean sameId(String id, String otherId) {
        return id != null && !id.isBlank() && id.trim().equalsIgnoreCase(otherId == null ? "" : otherId.trim());
    }

    private static ActiveDemand toActiveDemand(DemandRequest request) {
        String instance = request.isPending() ? "Solicitud sin calificar" : "Primera instancia";
        return new ActiveDemand(request.getCourtName(), request.getMatter(), instance,
                request.getPlaintiff().getPersonId(), request.getDefendant().getPersonId(), request.getFolio());
    }
}
