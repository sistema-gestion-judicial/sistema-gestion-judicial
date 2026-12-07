package mx.edu.utez.judicial.peritos.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import mx.edu.utez.judicial.peritos.dao.ExpertRequestDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.ExpertCase;
import mx.edu.utez.judicial.peritos.model.ExpertCaseSummary;
import mx.edu.utez.judicial.peritos.model.ResultPage;
import mx.edu.utez.judicial.peritos.util.SearchText;

public class ExpertCaseService {

    public static final int PAGE_SIZE = 5;

    static final String UNKNOWN_CASE = "El peritaje que busca no existe o no está asignado a usted.";

    private final ExpertRequestDao requestDao;

    public ExpertCaseService() {
        this(PeritosDaos.requests());
    }

    public ExpertCaseService(ExpertRequestDao requestDao) {
        this.requestDao = requestDao;
    }

    public List<ExpertCase> cases(long expertId) {
        Map<Long, LocalDateTime> assignedAt = requestDao.findAllHistory().stream()
            .filter(record -> record.getExpertId() == expertId)
            .collect(Collectors.toMap(AssignmentRecord::getRequestId, AssignmentRecord::getAssignedAt,
                (first, second) -> second.isAfter(first) ? second : first));
        return requestDao.findAll().stream()
            .filter(request -> request.getExpertId() != null && request.getExpertId() == expertId)
            .map(request -> new ExpertCase(request, assignedAt.get(request.getId())))
            .sorted(Comparator.comparing(ExpertCase::getAssignedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
    }

    public ExpertCaseSummary summary(long expertId) {
        return ExpertCaseSummary.of(cases(expertId));
    }

    public ResultPage<ExpertCase> search(long expertId, String text, String subjectCode, String stageCode, int page) {
        String key = SearchText.key(text);
        List<ExpertCase> matches = cases(expertId).stream()
            .filter(item -> isEmpty(subjectCode) || item.request().getSubject().name().equals(subjectCode))
            .filter(item -> isEmpty(stageCode) || item.getStage().name().equals(stageCode))
            .filter(item -> key.isEmpty()
                || SearchText.key(item.request().getFolio()).contains(key)
                || SearchText.key(item.request().getCaseFileNumber()).contains(key))
            .toList();
        return ResultPage.of(matches, page, PAGE_SIZE);
    }

    public ExpertCase get(long expertId, String folio) {
        String wanted = folio == null ? "" : folio.trim();
        return cases(expertId).stream()
            .filter(item -> item.request().getFolio().equals(wanted))
            .findFirst()
            .orElseThrow(() -> new NotFoundException(UNKNOWN_CASE));
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
