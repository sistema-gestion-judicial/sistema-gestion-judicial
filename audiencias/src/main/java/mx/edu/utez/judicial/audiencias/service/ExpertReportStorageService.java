package mx.edu.utez.judicial.audiencias.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao.DocumentEntry;
import mx.edu.utez.judicial.audiencias.model.expert.ExpertRequest;

/**
 * Persists an issued expert report (both its structured summary PDF and any attached PDF evidences)
 * into the case file's documents ({@code case_documents}), audit trail, and notifications.
 */
public class ExpertReportStorageService {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy · hh:mm a");

    public record EvidenceUpload(String fileName, byte[] data) {
    }

    private final JdbcWorkspaceDao workspace;
    private final CaseDocumentService documents;

    public ExpertReportStorageService(JdbcWorkspaceDao workspace, CaseDocumentService documents) {
        this.workspace = workspace;
        this.documents = documents;
    }

    public List<Integer> attachToCaseFile(ExpertRequest request, ExpertRequest.ExpertReport report,
                                          List<EvidenceUpload> evidences, String actorName) throws IOException {
        List<DocumentEntry> existing = workspace.findDocuments(request.caseId());
        List<Integer> addedIds = new ArrayList<>();

        String summaryDesc = "Dictamen pericial " + request.folio() + " (" + request.specialty() + ")";
        boolean hasSummary = existing.stream().anyMatch(d -> summaryDesc.equals(d.description()));
        if (!hasSummary) {
            byte[] pdf = buildSummaryPdf(request, report);
            String pdfName = "Dictamen_" + request.folio().replaceAll("[^A-Za-z0-9_-]+", "_") + ".pdf";
            CaseDocumentService.StoredFile stored = documents.storePdf(
                request.caseId(), pdfName, new ByteArrayInputStream(pdf));
            DocumentEntry saved = workspace.saveDocument(request.caseId(), "DICTAMEN_PERICIAL", summaryDesc,
                stored.fileName(), stored.fileSize(), stored.storedPath().toString(), actorName,
                "/audiencia-documentos");
            addedIds.add(saved.id());
        }

        if (evidences != null) {
            for (EvidenceUpload upload : evidences) {
                if (upload == null || upload.data() == null || upload.data().length == 0) {
                    continue;
                }
                String problem = CaseDocumentService.problemWith(upload.fileName(), upload.data());
                if (problem != null) {
                    throw new IllegalArgumentException(upload.fileName() + ": " + problem);
                }
                String desc = "Evidencia pericial " + request.folio() + " - " + upload.fileName();
                boolean exists = existing.stream().anyMatch(d -> desc.equals(d.description()));
                if (exists) {
                    continue;
                }
                CaseDocumentService.StoredFile stored = documents.storePdf(
                    request.caseId(), upload.fileName(), new ByteArrayInputStream(upload.data()));
                DocumentEntry saved = workspace.saveDocument(request.caseId(), "DICTAMEN_PERICIAL", desc,
                    stored.fileName(), stored.fileSize(), stored.storedPath().toString(), actorName,
                    "/audiencia-documentos");
                addedIds.add(saved.id());
            }
        }

        if (!addedIds.isEmpty()) {
            workspace.notifyUsersForCase(request.caseId(), request.caseNumber(), "EXPERT_REPORT_RECEIVED",
                "Dictamen pericial recibido",
                "Se recibió el dictamen " + request.folio() + " (" + request.specialty() + ") para el expediente "
                + request.caseNumber() + ".");
        }
        return addedIds;
    }

    private static byte[] buildSummaryPdf(ExpertRequest request, ExpertRequest.ExpertReport report) {
        String subtitle = "Folio: " + request.folio()
            + " · Especialidad: " + request.specialty()
            + (report.issuedAt() != null ? " · Emitido: " + WHEN.format(report.issuedAt()) : "");
        StringBuilder body = new StringBuilder();
        if (report.methodology() != null && !report.methodology().isBlank()) {
            body.append("METODOLOGIA\n").append(report.methodology().trim()).append("\n\n");
        }
        if (report.answers() != null && !report.answers().isBlank()) {
            body.append("RESPUESTAS Y HALLAZGOS\n").append(report.answers().trim()).append("\n\n");
        }
        body.append("CONCLUSION\n").append(report.conclusion() == null ? "" : report.conclusion().trim());
        return VerbatimPdfBuilder.buildDocument("Dictamen Pericial", request.caseNumber(), subtitle, body.toString());
    }
}
