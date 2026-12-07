package mx.edu.utez.judicial.peritos.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import mx.edu.utez.judicial.peritos.dao.ExpertReportDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.exception.BusinessRuleException;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.exception.ReportLockedException;
import mx.edu.utez.judicial.peritos.model.ExpertCase;
import mx.edu.utez.judicial.peritos.model.ExpertReport;
import mx.edu.utez.judicial.peritos.model.ReportEvidence;
import mx.edu.utez.judicial.peritos.model.ReportForm;
import mx.edu.utez.judicial.peritos.model.SentReport;

public class ExpertReportService {

    public static final int MAX_TEXT = 15000;

    static final String REQUIRED = "Este campo es obligatorio.";
    static final String TOO_LONG = "El texto no puede superar los 15,000 caracteres.";
    static final String UNKNOWN_EVIDENCE = "El anexo que busca no existe.";

    public record Upload(String fileName, byte[] data) {
    }

    private final ExpertReportDao reportDao;
    private final ExpertDocumentService documentService;
    private final Path uploadDir;

    public ExpertReportService() {
        this(PeritosDaos.reports(), new ExpertDocumentService(), ExpertDocumentService.defaultUploadDir());
    }

    public ExpertReportService(ExpertReportDao reportDao, ExpertDocumentService documentService, Path uploadDir) {
        this.reportDao = reportDao;
        this.documentService = documentService;
        this.uploadDir = uploadDir;
    }

    public List<SentReport> sent(List<ExpertCase> cases) {
        Map<Long, ExpertCase> byRequest = new LinkedHashMap<>();
        cases.forEach(item -> byRequest.put(item.request().getId(), item));
        return reportDao.findAll().stream()
            .filter(ExpertReport::isLocked)
            .filter(report -> byRequest.containsKey(report.getRequestId()))
            .sorted(Comparator.comparing(ExpertReport::getIssuedAt).reversed())
            .map(report -> new SentReport(byRequest.get(report.getRequestId()), report))
            .toList();
    }

    public Optional<ExpertReport> report(ExpertCase item) {
        return reportDao.findByRequest(item.request().getId());
    }

    public Map<String, String> validate(ReportForm form, List<Upload> uploads, boolean issue) {
        Map<String, String> errors = new LinkedHashMap<>();
        checkLength(errors, "methodology", form.getMethodology());
        checkLength(errors, "answers", form.getAnswers());
        if (issue && form.getConclusion().isEmpty()) {
            errors.put("conclusion", REQUIRED);
        }
        checkLength(errors, "conclusion", form.getConclusion());
        for (Upload upload : uploads) {
            String problem = documentService.problemWith(upload.fileName(), upload.data());
            if (problem != null) {
                errors.putIfAbsent("evidence", upload.fileName() + ": " + problem);
            }
        }
        return errors;
    }

    public static long missingCount(Map<String, String> errors) {
        return errors.values().stream().filter(REQUIRED::equals).count();
    }

    public ExpertReport save(ExpertCase item, long expertId, ReportForm form, List<Upload> uploads, boolean issue,
                             String actorName) throws IOException {
        Map<String, String> errors = validate(form, uploads, issue);
        if (!errors.isEmpty()) {
            throw new BusinessRuleException(errors.values().iterator().next());
        }
        long requestId = item.request().getId();
        if (reportDao.findByRequest(requestId).map(ExpertReport::isLocked).orElse(item.isDelivered())) {
            throw new ReportLockedException();
        }
        List<ReportEvidence> added = new ArrayList<>();
        Path folder = uploadDir.resolve("reports").resolve(String.valueOf(requestId));
        for (Upload upload : uploads) {
            Files.createDirectories(folder);
            Path file = folder.resolve(UUID.randomUUID() + ".pdf");
            Files.write(file, upload.data());
            added.add(new ReportEvidence(null, null, baseName(upload.fileName()), ReportEvidence.PDF,
                upload.data().length, file.toString(), LocalDateTime.now()));
        }
        ExpertReport report = ExpertReport.draft(requestId, expertId, blankToNull(form.getMethodology()),
            blankToNull(form.getAnswers()), blankToNull(form.getConclusion()));
        return reportDao.save(report, added, issue, actorName);
    }

    public Optional<ExpertReport> sentReport(long requestId) {
        return reportDao.findByRequest(requestId).filter(ExpertReport::isLocked);
    }

    public ReportEvidence evidence(ExpertCase item, long evidenceId) {
        return evidence(report(item), evidenceId);
    }

    public ReportEvidence sentEvidence(long requestId, long evidenceId) {
        return evidence(sentReport(requestId), evidenceId);
    }

    private static ReportEvidence evidence(Optional<ExpertReport> found, long evidenceId) {
        return found.stream()
            .flatMap(report -> report.getEvidence().stream())
            .filter(file -> file.getId() == evidenceId)
            .findFirst()
            .orElseThrow(() -> new NotFoundException(UNKNOWN_EVIDENCE));
    }

    private static void checkLength(Map<String, String> errors, String field, String value) {
        if (value.length() > MAX_TEXT) {
            errors.putIfAbsent(field, TOO_LONG);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private static String baseName(String submittedName) {
        String name = submittedName.substring(Math.max(submittedName.lastIndexOf('/'),
            submittedName.lastIndexOf('\\')) + 1);
        return name.trim();
    }
}
