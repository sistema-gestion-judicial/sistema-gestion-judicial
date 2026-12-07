package mx.edu.utez.judicial.peritos.service;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import mx.edu.utez.judicial.peritos.client.CaseFileSource;
import mx.edu.utez.judicial.peritos.client.OficialiaCaseFile;
import mx.edu.utez.judicial.peritos.client.OficialiaClient;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.CaseFileDocument;
import mx.edu.utez.judicial.peritos.model.CaseFileRow;
import mx.edu.utez.judicial.peritos.model.CaseFileSummary;
import mx.edu.utez.judicial.peritos.model.ExpertRequest;
import mx.edu.utez.judicial.peritos.model.RequestAnnex;
import mx.edu.utez.judicial.peritos.model.RequestRow;
import mx.edu.utez.judicial.peritos.model.RequestStatus;
import mx.edu.utez.judicial.peritos.model.ResultPage;
import mx.edu.utez.judicial.peritos.util.PdfPages;
import mx.edu.utez.judicial.peritos.util.SearchText;

public class CaseFileService {

    public static final int PAGE_SIZE = 5;

    static final String UNKNOWN_CASE_FILE = "El expediente que busca no tiene solicitudes de peritaje.";
    static final String UNKNOWN_DOCUMENT = "El documento que busca no existe.";

    private final ExpertRequestService requestService;
    private final CaseFileSource caseFiles;
    private final Supplier<LocalDateTime> now;

    public CaseFileService() {
        this(new ExpertRequestService(), OficialiaClient.getInstance(), LocalDateTime::now);
    }

    public CaseFileService(ExpertRequestService requestService, CaseFileSource caseFiles,
                           Supplier<LocalDateTime> now) {
        this.requestService = requestService;
        this.caseFiles = caseFiles;
        this.now = now;
    }

    public ResultPage<CaseFileRow> search(String text, String subjectCode, String statusCode, int page) {
        String key = SearchText.key(text);
        List<CaseFileRow> rows = latestByCaseFile().stream()
            .filter(row -> subjectCode == null || subjectCode.isEmpty()
                || row.getRequest().getSubject().name().equals(subjectCode))
            .filter(row -> statusCode == null || statusCode.isEmpty()
                || row.getRequest().getStatus().name().equals(statusCode))
            .filter(row -> key.isEmpty()
                || SearchText.key(row.getRequest().getCaseFileNumber()).contains(key)
                || SearchText.key(row.getRequest().getFolio()).contains(key))
            .map(row -> new CaseFileRow(row, caseFiles))
            .toList();
        return ResultPage.of(rows, page, PAGE_SIZE);
    }

    public CaseFileSummary summary() {
        List<RequestRow> rows = latestByCaseFile();
        LocalDateTime moment = now.get();
        return new CaseFileSummary(rows.size(),
            count(rows, RequestStatus.ASSIGNED) + count(rows, RequestStatus.IN_PROGRESS),
            (int) rows.stream().filter(row -> !row.getRequest().isAssigned()
                && row.getRequest().getStatus().isAssignable()).count(),
            count(rows, RequestStatus.CONCLUDED),
            (int) rows.stream().filter(row -> row.getRequest().getNextHearingAt() != null
                && !row.getRequest().getNextHearingAt().isBefore(moment)).count());
    }

    public Optional<OficialiaCaseFile> caseFile(String caseFileNumber) {
        return caseFiles.find(caseFileNumber);
    }

    public RequestRow latestRequest(String caseFileNumber) {
        List<ExpertRequest> requests = requestService.findByCaseFile(caseFileNumber == null ? ""
            : caseFileNumber.trim());
        if (requests.isEmpty()) {
            throw new NotFoundException(UNKNOWN_CASE_FILE);
        }
        return requestService.get(requests.get(0).getFolio());
    }

    public List<CaseFileDocument> documents(String caseFileNumber) {
        List<CaseFileDocument> documents = new ArrayList<>();
        for (ExpertRequest request : requestService.findByCaseFile(caseFileNumber)) {
            for (RequestAnnex annex : request.getAnnexes()) {
                documents.add(new CaseFileDocument(annex, request.getFolio(),
                    PdfPages.count(Path.of(annex.getStoredPath()))));
            }
        }
        return documents;
    }

    public CaseFileDocument document(String caseFileNumber, long annexId) {
        return documents(caseFileNumber).stream()
            .filter(document -> document.getAnnex().getId() == annexId)
            .findFirst()
            .orElseThrow(() -> new NotFoundException(UNKNOWN_DOCUMENT));
    }

    private List<RequestRow> latestByCaseFile() {
        Map<String, RequestRow> latest = new LinkedHashMap<>();
        for (RequestRow row : requestService.recent(Integer.MAX_VALUE)) {
            latest.putIfAbsent(row.getRequest().getCaseFileNumber(), row);
        }
        return List.copyOf(latest.values());
    }

    private static int count(List<RequestRow> rows, RequestStatus status) {
        return (int) rows.stream().filter(row -> row.getRequest().getStatus() == status).count();
    }
}
