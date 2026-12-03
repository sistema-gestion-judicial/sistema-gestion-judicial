package mx.edu.utez.judicial.peritos.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import mx.edu.utez.judicial.peritos.dao.ExpertDao;
import mx.edu.utez.judicial.peritos.dao.ExpertRequestDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestAnnex;
import mx.edu.utez.judicial.peritos.model.RequestRow;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.RequestSummary;
import mx.edu.utez.judicial.peritos.model.ResultPage;
import mx.edu.utez.judicial.peritos.util.SearchText;

public class ExpertRequestService {

    public static final int PAGE_SIZE = 5;

    static final String UNKNOWN_REQUEST = "La solicitud que busca no existe.";
    static final String UNKNOWN_ANNEX = "El anexo que busca no existe.";

    private final ExpertRequestDao requestDao;
    private final ExpertDao expertDao;
    private final Supplier<LocalDate> today;

    public ExpertRequestService() {
        this(PeritosDaos.requests(), PeritosDaos.experts(), LocalDate::now);
    }

    public ExpertRequestService(ExpertRequestDao requestDao, ExpertDao expertDao, Supplier<LocalDate> today) {
        this.requestDao = requestDao;
        this.expertDao = expertDao;
        this.today = today;
    }

    public ResultPage<RequestRow> search(String text, String subjectCode, String statusCode, String period,
                                         int page) {
        String key = SearchText.key(text);
        Map<Long, Expert> experts = expertsById();
        List<RequestRow> matches = requestDao.findAll().stream()
            .filter(request -> isEmpty(subjectCode) || request.getSubject().name().equals(subjectCode))
            .filter(request -> isEmpty(statusCode) || request.getStatus().name().equals(statusCode))
            .filter(request -> inPeriod(request.getReceivedAt().toLocalDate(), period))
            .filter(request -> key.isEmpty()
                || SearchText.key(request.getFolio()).contains(key)
                || SearchText.key(request.getCaseFileNumber()).contains(key))
            .map(request -> new RequestRow(request, experts.get(request.getExpertId())))
            .toList();
        return ResultPage.of(matches, page, PAGE_SIZE);
    }

    public List<RequestRow> recent(int count) {
        Map<Long, Expert> experts = expertsById();
        return requestDao.findAll().stream()
            .limit(count)
            .map(request -> new RequestRow(request, experts.get(request.getExpertId())))
            .toList();
    }

    public Optional<ExpertRequest> nextHearing(LocalDateTime now) {
        return requestDao.findAll().stream()
            .filter(request -> request.getNextHearingAt() != null && !request.getNextHearingAt().isBefore(now))
            .filter(request -> request.getStatus() != RequestStatus.CANCELLED
                && request.getStatus() != RequestStatus.CONCLUDED)
            .min(Comparator.comparing(ExpertRequest::getNextHearingAt));
    }

    public RequestSummary summary() {
        return RequestSummary.of(requestDao.findAll());
    }

    public RequestRow get(String folio) {
        ExpertRequest request = requestDao.findByFolio(folio == null ? "" : folio.trim())
            .orElseThrow(() -> new NotFoundException(UNKNOWN_REQUEST));
        return new RequestRow(request, request.getExpertId() == null ? null
            : expertDao.findById(request.getExpertId()).orElse(null));
    }

    public List<AssignmentRecord> history(long requestId) {
        return requestDao.findHistory(requestId);
    }

    public RequestAnnex annex(String folio, long annexId) {
        return get(folio).getRequest().getAnnexes().stream()
            .filter(annex -> annex.getId() == annexId)
            .findFirst()
            .orElseThrow(() -> new NotFoundException(UNKNOWN_ANNEX));
    }

    public List<ExpertRequest> findByCaseFile(String caseFileNumber) {
        return requestDao.findAll().stream()
            .filter(request -> request.getCaseFileNumber().equals(caseFileNumber))
            .toList();
    }

    private boolean inPeriod(LocalDate day, String period) {
        LocalDate now = today.get();
        if (AuditLogService.PERIOD_TODAY.equals(period)) {
            return day.equals(now);
        }
        if (AuditLogService.PERIOD_WEEK.equals(period)) {
            LocalDate monday = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            return !day.isBefore(monday) && !day.isAfter(now);
        }
        return true;
    }

    private Map<Long, Expert> expertsById() {
        return expertDao.findAll().stream().collect(Collectors.toMap(Expert::getId, Function.identity()));
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
