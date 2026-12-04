package mx.edu.utez.judicial.peritos.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import mx.edu.utez.judicial.peritos.dao.AuditLogDao;
import mx.edu.utez.judicial.peritos.dao.ExpertReportDao;
import mx.edu.utez.judicial.peritos.dao.ExpertRequestDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.dao.UserDao;
import mx.edu.utez.judicial.peritos.model.AuditAction;
import mx.edu.utez.judicial.peritos.model.DeliveryStatus;
import mx.edu.utez.judicial.peritos.model.ExpertCase;
import mx.edu.utez.judicial.peritos.model.ExpertNotice;
import mx.edu.utez.judicial.peritos.model.ExpertReport;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;

public class ExpertNoticeService {

    public static final int HEARING_NOTICE_DAYS = 7;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ExpertCaseService caseService;
    private final ExpertReportDao reportDao;
    private final AuditLogDao auditLogDao;
    private final UserDao userDao;
    private final Supplier<LocalDateTime> now;

    public ExpertNoticeService() {
        this(PeritosDaos.requests(), PeritosDaos.reports(), PeritosDaos.auditLog(), PeritosDaos.users(),
            LocalDateTime::now);
    }

    public ExpertNoticeService(ExpertRequestDao requestDao, ExpertReportDao reportDao, AuditLogDao auditLogDao,
                               UserDao userDao, Supplier<LocalDateTime> now) {
        this.caseService = new ExpertCaseService(requestDao);
        this.reportDao = reportDao;
        this.auditLogDao = auditLogDao;
        this.userDao = userDao;
        this.now = now;
    }

    public List<ExpertNotice> notices(long userId, long expertId) {
        List<ExpertCase> cases = caseService.cases(expertId);
        Map<String, ExpertCase> byFolio = cases.stream()
            .collect(Collectors.toMap(item -> item.request().getFolio(), item -> item));
        List<ExpertNotice> notices = new ArrayList<>();
        for (ExpertCase item : cases) {
            ExpertRequest request = item.request();
            if (item.assignedAt() != null) {
                notices.add(notice("Nuevo peritaje asignado", request.getFolio() + " · Expediente "
                    + request.getCaseFileNumber() + " · " + request.getSubject().getLabel() + " · "
                    + item.assignedAt().format(DATE), item.assignedAt(), request, "bi-file-earmark-text"));
            }
            LocalDateTime hearing = request.getNextHearingAt();
            LocalDateTime current = now.get();
            if (!item.isDelivered() && hearing != null && hearing.isAfter(current)
                && !hearing.isAfter(current.plusDays(HEARING_NOTICE_DAYS))) {
                notices.add(notice("Audiencia próxima", "Entregue el dictamen de " + request.getFolio()
                    + " antes de la audiencia del " + hearing.format(DATE) + ".",
                    hearing.minusDays(HEARING_NOTICE_DAYS), request, "bi-calendar3"));
            }
        }
        auditLogDao.findAll().stream()
            .filter(entry -> AuditAction.REQUEST_NOTIFIED.name().equals(entry.getAction()))
            .filter(entry -> byFolio.containsKey(entry.getFolio()))
            .filter(entry -> {
                LocalDateTime assignedAt = byFolio.get(entry.getFolio()).assignedAt();
                return assignedAt == null || !entry.getOccurredAt().isBefore(assignedAt);
            })
            .forEach(entry -> notices.add(notice("Mensaje de la administración",
                entry.getActorName() + " le envió un aviso sobre " + entry.getFolio() + " · "
                    + entry.getOccurredAt().format(DATE_TIME), entry.getOccurredAt(),
                byFolio.get(entry.getFolio()).request(), "bi-chat-left-text")));
        for (ExpertReport report : reportDao.findByExpert(expertId)) {
            ExpertCase item = cases.stream()
                .filter(candidate -> candidate.request().getId().equals(report.getRequestId()))
                .findFirst().orElse(null);
            if (item == null || report.isDraft()) {
                continue;
            }
            ExpertRequest request = item.request();
            notices.add(notice("Dictamen enviado", request.getFolio() + " · Usted envió el dictamen · "
                + report.getIssuedAt().format(DATE_TIME), report.getIssuedAt(), request, "bi-send"));
            if (report.getDelivery().status() == DeliveryStatus.DELIVERED
                && report.getDelivery().deliveredAt() != null) {
                LocalDateTime delivered = report.getDelivery().deliveredAt();
                notices.add(notice("Dictamen recibido en audiencia", request.getFolio() + " · Expediente "
                    + request.getCaseFileNumber() + " · " + delivered.format(DATE_TIME), delivered, request,
                    "bi-check2-circle"));
            }
        }
        LocalDateTime seenAt = userDao.noticesSeenAt(userId).orElse(null);
        return notices.stream()
            .map(notice -> notice.seen(seenAt))
            .sorted(Comparator.comparing(ExpertNotice::at).reversed())
            .toList();
    }

    public long unreadCount(List<ExpertNotice> notices) {
        return notices.stream().filter(ExpertNotice::unread).count();
    }

    public void markSeen(long userId) {
        userDao.markNoticesSeen(userId, now.get());
    }

    private static ExpertNotice notice(String title, String detail, LocalDateTime at, ExpertRequest request,
                                       String icon) {
        return new ExpertNotice(title, detail, at, "/my-cases/report?folio=" + request.getFolio(), icon, true);
    }
}
