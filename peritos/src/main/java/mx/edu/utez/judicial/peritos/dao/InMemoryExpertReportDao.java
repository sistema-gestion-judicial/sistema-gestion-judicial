package mx.edu.utez.judicial.peritos.dao;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import mx.edu.utez.judicial.peritos.exception.ReportLockedException;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.DeliveryStatus;
import mx.edu.utez.judicial.peritos.model.ExpertReport;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.ReportEvidence;
import mx.edu.utez.judicial.peritos.model.RequestStatus;

public class InMemoryExpertReportDao implements ExpertReportDao {

    private static final InMemoryExpertReportDao INSTANCE =
        new InMemoryExpertReportDao(InMemoryExpertRequestDao.getInstance());

    private final ConcurrentMap<Long, ExpertReport> reportsByRequest = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final AtomicLong nextEvidenceId = new AtomicLong(1);
    private final InMemoryExpertRequestDao requests;

    public InMemoryExpertReportDao(InMemoryExpertRequestDao requests) {
        this.requests = requests;
    }

    public static InMemoryExpertReportDao getInstance() {
        return INSTANCE;
    }

    @Override
    public Optional<ExpertReport> findByRequest(long requestId) {
        return Optional.ofNullable(reportsByRequest.get(requestId));
    }

    @Override
    public List<ExpertReport> findByExpert(long expertId) {
        return findAll().stream().filter(report -> report.getExpertId() == expertId).toList();
    }

    @Override
    public List<ExpertReport> findAll() {
        return reportsByRequest.values().stream()
            .sorted(Comparator.comparing(ExpertReport::getUpdatedAt).thenComparing(ExpertReport::getId).reversed())
            .toList();
    }

    @Override
    public synchronized ExpertReport save(ExpertReport report, List<ReportEvidence> added, boolean issue,
                                          String actorName) {
        ExpertReport current = reportsByRequest.get(report.getRequestId());
        if (current != null && current.isLocked()) {
            throw new ReportLockedException();
        }
        long id = current == null ? nextId.getAndIncrement() : current.getId();
        List<ReportEvidence> files = new ArrayList<>();
        for (ReportEvidence file : added) {
            files.add(file.withIds(nextEvidenceId.getAndIncrement(), id));
        }
        ExpertReport base = current == null ? report : current.withContent(report.getMethodology(),
            report.getAnswers(), report.getConclusion());
        ExpertReport saved = base.withSaved(id, files);
        if (issue) {
            saved = saved.issued(LocalDateTime.now());
        }
        reportsByRequest.put(report.getRequestId(), saved);
        ExpertRequest request = requests.changeStatus(report.getRequestId(),
            issue ? RequestStatus.CONCLUDED : RequestStatus.IN_PROGRESS);
        if (request != null) {
            requests.auditLog().record(AuditEntry.ofRequest(
                issue ? AuditAction.REPORT_ISSUED : AuditAction.REPORT_DRAFT_SAVED, request,
                AuditEntry.ACTOR_USER, actorName, null));
        }
        return saved;
    }

    @Override
    public synchronized Optional<ExpertReport> markDelivered(long requestId, String receipt, String client) {
        ExpertReport current = reportsByRequest.get(requestId);
        if (current == null || current.isDraft()) {
            return Optional.empty();
        }
        if (current.getDelivery().status() == DeliveryStatus.DELIVERED) {
            return Optional.of(current);
        }
        ExpertReport delivered = current.delivered(receipt, LocalDateTime.now());
        reportsByRequest.put(requestId, delivered);
        requests.findById(requestId).ifPresent(request -> requests.auditLog().record(AuditEntry.ofRequest(
            AuditAction.REPORT_DELIVERED, request, AuditEntry.ACTOR_API_CLIENT, client, receipt)));
        return Optional.of(delivered);
    }
}
