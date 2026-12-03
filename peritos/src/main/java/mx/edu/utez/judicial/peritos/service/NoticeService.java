package mx.edu.utez.judicial.peritos.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import mx.edu.utez.judicial.peritos.dao.ExpertDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.Notice;

public class NoticeService {

    public static final int EXPIRY_NOTICE_DAYS = 30;

    static final String EXPIRY_TITLE = "Certificación por vencer";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ExpertDao expertDao;
    private final Supplier<LocalDate> today;

    public NoticeService() {
        this(PeritosDaos.experts(), LocalDate::now);
    }

    public NoticeService(ExpertDao expertDao, Supplier<LocalDate> today) {
        this.expertDao = expertDao;
        this.today = today;
    }

    public List<Notice> adminNotices() {
        LocalDate now = today.get();
        return expertDao.findAll().stream()
            .filter(Expert::isActive)
            .filter(expert -> expert.getCertificationExpiry() != null)
            .filter(expert -> !expert.getCertificationExpiry().isBefore(now)
                && !expert.getCertificationExpiry().isAfter(now.plusDays(EXPIRY_NOTICE_DAYS)))
            .map(NoticeService::expiryNotice)
            .sorted(Comparator.comparing(Notice::getDate).reversed())
            .toList();
    }

    private static Notice expiryNotice(Expert expert) {
        LocalDate expiry = expert.getCertificationExpiry();
        return new Notice(EXPIRY_TITLE,
            expert.getFullName() + " \u00b7 su certificación vence el " + expiry.format(DATE),
            expiry.minusDays(EXPIRY_NOTICE_DAYS), "/experts/edit?id=" + expert.getId());
    }
}
