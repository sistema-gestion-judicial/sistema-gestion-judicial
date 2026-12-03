package mx.edu.utez.judicial.peritos.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import mx.edu.utez.judicial.peritos.dao.ExpertDao;
import mx.edu.utez.judicial.peritos.dao.ExpertRequestDao;
import mx.edu.utez.judicial.peritos.dao.InMemoryExpertRequestDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.Notice;

public class NoticeService {

    public static final int EXPIRY_NOTICE_DAYS = 30;

    static final String EXPIRY_TITLE = "Certificación por vencer";
    static final String UNASSIGNED_TITLE = "Solicitud sin perito asignado";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ExpertDao expertDao;
    private final ExpertRequestDao requestDao;
    private final Supplier<LocalDate> today;

    public NoticeService() {
        this(PeritosDaos.experts(), PeritosDaos.requests(), LocalDate::now);
    }

    public NoticeService(ExpertDao expertDao, Supplier<LocalDate> today) {
        this(expertDao, new InMemoryExpertRequestDao(), today);
    }

    public NoticeService(ExpertDao expertDao, ExpertRequestDao requestDao, Supplier<LocalDate> today) {
        this.expertDao = expertDao;
        this.requestDao = requestDao;
        this.today = today;
    }

    public List<Notice> adminNotices() {
        return Stream.concat(expiryNotices().stream(), requestNotices().stream())
            .sorted(Comparator.comparing(Notice::getDate).reversed())
            .toList();
    }

    private List<Notice> requestNotices() {
        return requestDao.findAll().stream()
            .filter(request -> !request.isAssigned() && request.getStatus().isAssignable())
            .map(NoticeService::unassignedNotice)
            .toList();
    }

    private static Notice unassignedNotice(ExpertRequest request) {
        return new Notice(UNASSIGNED_TITLE, request.getFolio() + " \u00b7 expediente " + request.getCaseFileNumber()
            + " \u00b7 " + request.getSpecialty(), request.getReceivedAt().toLocalDate(),
            "/requests/detail?folio=" + request.getFolio(), "bi-file-earmark-text");
    }

    private List<Notice> expiryNotices() {
        LocalDate now = today.get();
        return expertDao.findAll().stream()
            .filter(Expert::isActive)
            .filter(expert -> expert.getCertificationExpiry() != null)
            .filter(expert -> !expert.getCertificationExpiry().isBefore(now)
                && !expert.getCertificationExpiry().isAfter(now.plusDays(EXPIRY_NOTICE_DAYS)))
            .map(NoticeService::expiryNotice)
            .toList();
    }

    private static Notice expiryNotice(Expert expert) {
        LocalDate expiry = expert.getCertificationExpiry();
        return new Notice(EXPIRY_TITLE,
            expert.getFullName() + " \u00b7 su certificación vence el " + expiry.format(DATE),
            expiry.minusDays(EXPIRY_NOTICE_DAYS), "/experts/edit?id=" + expert.getId(), "bi-calendar3");
    }
}
