package mx.edu.utez.judicial.peritos.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import mx.edu.utez.judicial.peritos.dao.AuditLogDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.model.AuditEntry;
import mx.edu.utez.judicial.peritos.model.ResultPage;
import mx.edu.utez.judicial.peritos.util.SearchText;

public class AuditLogService {

    public static final int PAGE_SIZE = 5;
    public static final String PERIOD_TODAY = "today";
    public static final String PERIOD_WEEK = "week";

    private final AuditLogDao auditLogDao;
    private final Supplier<LocalDate> today;

    public AuditLogService() {
        this(PeritosDaos.auditLog(), LocalDate::now);
    }

    public AuditLogService(AuditLogDao auditLogDao, Supplier<LocalDate> today) {
        this.auditLogDao = auditLogDao;
        this.today = today;
    }

    public ResultPage<AuditEntry> search(String text, String actor, String action, String period, int page) {
        String key = SearchText.key(text);
        List<AuditEntry> matches = auditLogDao.findAll().stream()
            .filter(entry -> actor == null || actor.isEmpty() || actor.equals(entry.getActorName()))
            .filter(entry -> action == null || action.isEmpty() || action.equals(entry.getAction()))
            .filter(entry -> inPeriod(entry, period))
            .filter(entry -> key.isEmpty()
                || SearchText.key(entry.getFolio()).contains(key)
                || SearchText.key(entry.getActorName()).contains(key)
                || SearchText.key(entry.getEntityLabel()).contains(key))
            .toList();
        return ResultPage.of(matches, page, PAGE_SIZE);
    }

    public List<AuditEntry> recent(int count) {
        return auditLogDao.findAll().stream().limit(count).toList();
    }

    public List<String> actors() {
        return auditLogDao.findAll().stream()
            .map(AuditEntry::getActorName)
            .filter(Objects::nonNull)
            .distinct()
            .sorted()
            .toList();
    }

    public int total() {
        return auditLogDao.findAll().size();
    }

    public int count(String period) {
        return (int) auditLogDao.findAll().stream().filter(entry -> inPeriod(entry, period)).count();
    }

    private boolean inPeriod(AuditEntry entry, String period) {
        LocalDate day = entry.getOccurredAt().toLocalDate();
        LocalDate now = today.get();
        if (PERIOD_TODAY.equals(period)) {
            return day.equals(now);
        }
        if (PERIOD_WEEK.equals(period)) {
            LocalDate monday = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            return !day.isBefore(monday) && !day.isAfter(now);
        }
        return true;
    }
}
