package mx.edu.utez.judicial.peritos.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import mx.edu.utez.judicial.peritos.dao.ExpertDao;
import mx.edu.utez.judicial.peritos.dao.ExpertRequestDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.AssignmentType;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.CandidateExpert;
import mx.edu.utez.judicial.peritos.model.CertificationStatus;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.ExpertForm;

public class AssignmentService {

    public static final String AUTOMATIC_REASON = "Asignación automática por materia y especialidad";

    static final String UNKNOWN_REQUEST = "La solicitud que busca no existe.";
    static final String CHOOSE_EXPERT = "Elija un perito de la lista.";
    static final String EXPERT_NOT_ELIGIBLE = "El perito debe estar activo y atender la materia del expediente.";
    static final String SAME_EXPERT = "La solicitud ya está asignada a este perito.";
    static final String NO_EXPERT_TO_NOTIFY = "La solicitud todavía no tiene un perito asignado.";
    static final String NOT_ASSIGNABLE = "La solicitud ya no se puede asignar.";

    private final ExpertRequestDao requestDao;
    private final ExpertDao expertDao;
    private final Supplier<LocalDate> today;

    public AssignmentService() {
        this(PeritosDaos.requests(), PeritosDaos.experts(), LocalDate::now);
    }

    public AssignmentService(ExpertRequestDao requestDao, ExpertDao expertDao, Supplier<LocalDate> today) {
        this.requestDao = requestDao;
        this.expertDao = expertDao;
        this.today = today;
    }

    public ExpertRequest assignAutomatically(long requestId) {
        ExpertRequest request = get(requestId);
        Optional<Expert> chosen = pickAutomatically(request);
        if (chosen.isEmpty()) {
            requestDao.markPending(requestId, AuditEntry.ACTOR_SYSTEM, null);
        } else {
            requestDao.assign(requestId, new AssignmentRecord(null, requestId, chosen.get().getId(),
                    AssignmentType.AUTOMATIC, AUTOMATIC_REASON, LocalDateTime.now()),
                AuditAction.REQUEST_AUTO_ASSIGNED, AuditEntry.ACTOR_SYSTEM, null);
        }
        return get(requestId);
    }

    public Optional<Expert> pickAutomatically(ExpertRequest request) {
        Map<Long, Integer> cases = activeCases();
        Map<Long, LocalDateTime> lastAssigned = lastAssignments();
        return expertDao.findAll().stream()
            .filter(expert -> isEligible(expert, request))
            .min(Comparator.<Expert>comparingInt(expert -> cases.getOrDefault(expert.getId(), 0))
                .thenComparing(expert -> lastAssigned.getOrDefault(expert.getId(), LocalDateTime.MIN))
                .thenComparing(Expert::getId));
    }

    public boolean isEligible(Expert expert, ExpertRequest request) {
        return attendsSubject(expert, request)
            && expert.getSpecialty().equals(request.getSpecialty())
            && expert.certificationStatusOn(today.get()) == CertificationStatus.VALID;
    }

    public List<Expert> candidates(ExpertRequest request) {
        return expertDao.findAll().stream().filter(expert -> attendsSubject(expert, request)).toList();
    }

    public List<CandidateExpert> candidateOptions(ExpertRequest request) {
        Map<Long, Integer> cases = activeCases();
        return candidates(request).stream()
            .map(expert -> new CandidateExpert(expert, cases.getOrDefault(expert.getId(), 0),
                expert.getSpecialty().equals(request.getSpecialty())))
            .toList();
    }

    public Map<String, String> assignManually(long requestId, Long expertId, String reason, String actorName) {
        ExpertRequest request = get(requestId);
        String cleanReason = reason == null ? "" : reason.trim();
        Map<String, String> errors = new LinkedHashMap<>();
        if (!request.getStatus().isAssignable()) {
            errors.put("expertId", NOT_ASSIGNABLE);
        }
        Optional<Expert> expert = expertId == null ? Optional.empty() : expertDao.findById(expertId);
        if (expert.isEmpty()) {
            errors.putIfAbsent("expertId", CHOOSE_EXPERT);
        } else if (!attendsSubject(expert.get(), request)) {
            errors.putIfAbsent("expertId", EXPERT_NOT_ELIGIBLE);
        } else if (expert.get().getId().equals(request.getExpertId())) {
            errors.putIfAbsent("expertId", SAME_EXPERT);
        }
        if (cleanReason.isEmpty()) {
            errors.put("reason", ExpertForm.REQUIRED);
        } else if (cleanReason.length() > ExpertService.MAX_REASON_LENGTH) {
            errors.put("reason", "Use como máximo " + ExpertService.MAX_REASON_LENGTH + " caracteres.");
        }
        if (!errors.isEmpty()) {
            return errors;
        }
        AuditAction action = request.isAssigned() ? AuditAction.REQUEST_REASSIGNED : AuditAction.REQUEST_ASSIGNED;
        requestDao.assign(requestId, new AssignmentRecord(null, requestId, expertId, AssignmentType.MANUAL,
            cleanReason, LocalDateTime.now()), action, AuditEntry.ACTOR_USER, actorName);
        return Map.of();
    }

    public String notifyExpert(long requestId, String actorName) {
        ExpertRequest request = get(requestId);
        if (!request.isAssigned()) {
            return NO_EXPERT_TO_NOTIFY;
        }
        requestDao.recordNotice(requestId, AuditEntry.ACTOR_USER, actorName);
        return null;
    }

    public Map<Long, Integer> activeCases() {
        Map<Long, Integer> cases = new HashMap<>();
        for (ExpertRequest request : requestDao.findAll()) {
            if (request.isAssigned() && request.getStatus().isActiveCase()) {
                cases.merge(request.getExpertId(), 1, Integer::sum);
            }
        }
        return cases;
    }

    public int activeCasesOf(long expertId) {
        return activeCases().getOrDefault(expertId, 0);
    }

    private Map<Long, LocalDateTime> lastAssignments() {
        Map<Long, LocalDateTime> last = new HashMap<>();
        for (AssignmentRecord record : requestDao.findAllHistory()) {
            last.merge(record.getExpertId(), record.getAssignedAt(),
                (current, other) -> current.isAfter(other) ? current : other);
        }
        return last;
    }

    private static boolean attendsSubject(Expert expert, ExpertRequest request) {
        return expert.isActive() && expert.getSubjects().contains(request.getSubject());
    }

    private ExpertRequest get(long requestId) {
        return requestDao.findById(requestId).orElseThrow(() -> new NotFoundException(UNKNOWN_REQUEST));
    }
}
