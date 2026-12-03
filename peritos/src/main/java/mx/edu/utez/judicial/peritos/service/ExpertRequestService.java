package mx.edu.utez.judicial.peritos.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import mx.edu.utez.judicial.peritos.dao.ExpertDao;
import mx.edu.utez.judicial.peritos.dao.ExpertRequestDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.AssignmentRecord;
import mx.edu.utez.judicial.peritos.model.Expert;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestRow;
import mx.edu.utez.judicial.peritos.model.RequestSummary;
import mx.edu.utez.judicial.peritos.model.ResultPage;
import mx.edu.utez.judicial.peritos.util.SearchText;

public class ExpertRequestService {

    public static final int PAGE_SIZE = 5;

    static final String UNKNOWN_REQUEST = "La solicitud que busca no existe.";

    private final ExpertRequestDao requestDao;
    private final ExpertDao expertDao;

    public ExpertRequestService() {
        this(PeritosDaos.requests(), PeritosDaos.experts());
    }

    public ExpertRequestService(ExpertRequestDao requestDao, ExpertDao expertDao) {
        this.requestDao = requestDao;
        this.expertDao = expertDao;
    }

    public ResultPage<RequestRow> search(String text, String subjectCode, String statusCode, LocalDate receivedOn,
                                         int page) {
        String key = SearchText.key(text);
        Map<Long, Expert> experts = expertsById();
        List<RequestRow> matches = requestDao.findAll().stream()
            .filter(request -> isEmpty(subjectCode) || request.getSubject().name().equals(subjectCode))
            .filter(request -> isEmpty(statusCode) || request.getStatus().name().equals(statusCode))
            .filter(request -> receivedOn == null || request.getReceivedAt().toLocalDate().equals(receivedOn))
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

    public List<ExpertRequest> findByCaseFile(String caseFileNumber) {
        return requestDao.findAll().stream()
            .filter(request -> request.getCaseFileNumber().equals(caseFileNumber))
            .toList();
    }

    private Map<Long, Expert> expertsById() {
        return expertDao.findAll().stream().collect(Collectors.toMap(Expert::getId, Function.identity()));
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
