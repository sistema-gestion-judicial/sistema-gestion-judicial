package mx.edu.utez.judicial.audiencias.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import mx.edu.utez.judicial.audiencias.dao.HearingsDaos;
import mx.edu.utez.judicial.audiencias.dao.board.CaseBoardDao;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao.CaseDetail;
import mx.edu.utez.judicial.audiencias.dao.workspace.JdbcWorkspaceDao.DocumentEntry;
import mx.edu.utez.judicial.audiencias.security.AuthSession;
import mx.edu.utez.judicial.audiencias.security.CsrfTokens;
import mx.edu.utez.judicial.audiencias.security.SessionUser;
import mx.edu.utez.judicial.audiencias.service.CaseDocumentService;
import mx.edu.utez.judicial.audiencias.service.CaseDocumentService.StoredFile;

/**
 * PDF upload and streaming endpoint ({@code /audiencia-documentos}) for signed minutes ({@code ACTA}),
 * drafts ({@code ACTA_BORRADOR}, {@code EXPEDIENTE_FINAL_BORRADOR}), consolidated final case files
 * ({@code EXPEDIENTE_FINAL}), and general actuaciones ({@code ACTUACION}).
 */
@WebServlet("/audiencia-documentos")
@MultipartConfig(maxFileSize = 21L * 1024 * 1024, maxRequestSize = 22L * 1024 * 1024)
public class CaseDocumentController extends HttpServlet {

    private static final Map<String, String> KIND_DESCRIPTIONS = Map.of(
        "ACTA", "Acta firmada de la audiencia",
        "ACTA_BORRADOR", "Borrador de acta de la audiencia",
        "EXPEDIENTE_FINAL", "Expediente final consolidado",
        "EXPEDIENTE_FINAL_BORRADOR", "Borrador de expediente consolidado",
        "ACTUACION", "Actuación del expediente"
    );

    private final CaseDocumentService documentService = new CaseDocumentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Optional<SessionUser> user = AuthSession.current(request);
        if (user.isEmpty()) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        if (HearingsDaos.database().isEmpty()) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }
        int docId;
        try {
            docId = Integer.parseInt(request.getParameter("id"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        var db = HearingsDaos.database().get();
        JdbcWorkspaceDao workspace = new JdbcWorkspaceDao(db);
        Optional<DocumentEntry> found = workspace.findDocumentById(docId);
        if (found.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        DocumentEntry doc = found.get();
        CaseBoardDao board = new CaseBoardDao(db);
        CaseBoardDao.Scope scope = board.scopeOf(user.get().getId());
        Optional<CaseDetail> detail = board.casesFor(new CaseBoardDao.Scope(null, null, null), true).stream()
            .filter(r -> r.caseId() == doc.caseId())
            .findFirst()
            .flatMap(r -> workspace.findCaseDetail(r.caseNumber()));
        if (detail.isEmpty() || !workspace.isCaseAccessible(detail.get(), scope, user.get().isAdmin())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        byte[] bytes = documentService.readStoredPdf(doc.storagePath());
        if (bytes == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String fileName = (doc.fileName() == null || doc.fileName().isBlank() ? "documento.pdf" : doc.fileName())
            .replace("\"", "");
        String disposition = "true".equals(request.getParameter("download")) ? "attachment" : "inline";
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", disposition + "; filename=\"" + fileName + "\"");
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
        throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        Optional<SessionUser> user = AuthSession.current(request);
        if (user.isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_UNAUTHORIZED, "Sesión no iniciada.");
            return;
        }
        if (!CsrfTokens.isValid(request)) {
            BoardJson.error(response, HttpServletResponse.SC_FORBIDDEN,
                "La sesión de la página caducó. Recarga la página e inténtalo de nuevo.");
            return;
        }
        if (HearingsDaos.database().isEmpty()) {
            BoardJson.error(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "La base de datos no está configurada.");
            return;
        }
        Part filePart;
        try {
            filePart = request.getPart("file");
        } catch (IllegalStateException e) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST,
                "El archivo excede el tamaño máximo permitido de 20 MB.");
            return;
        }
        CaseDetail detail = WorkspaceController.loadAccessibleCase(request.getParameter("expediente"), user.get(), response);
        if (detail == null) {
            return;
        }
        if (!detail.open()) {
            BoardJson.error(response, HttpServletResponse.SC_CONFLICT, "El expediente ya está cerrado.");
            return;
        }
        String kind = normalizeKind(request.getParameter("kind"));
        String customDesc = request.getParameter("description");
        String description = (customDesc != null && !customDesc.isBlank())
            ? customDesc.trim() : KIND_DESCRIPTIONS.get(kind);
        if (filePart == null || filePart.getSize() == 0) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, "Seleccione un archivo PDF.");
            return;
        }

        StoredFile stored;
        try (InputStream in = filePart.getInputStream()) {
            stored = documentService.storePdf(detail.caseId(), filePart.getSubmittedFileName(), in);
        } catch (IllegalArgumentException e) {
            BoardJson.error(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
            return;
        }

        JdbcWorkspaceDao workspace = new JdbcWorkspaceDao(HearingsDaos.database().get());
        DocumentEntry saved = workspace.saveDocument(detail.caseId(), kind, description, stored.fileName(),
            stored.fileSize(), stored.storedPath().toString(), user.get().getFullName(),
            "/audiencia-documentos");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("message", description + " guardado correctamente.");
        body.put("documentId", saved.id());
        body.put("documents", WorkspaceController.toDocumentList(workspace.findDocuments(detail.caseId())));
        body.put("audit", WorkspaceController.toAuditList(workspace.findAuditLog(detail.caseId())));
        BoardJson.send(response, HttpServletResponse.SC_CREATED, body);
    }

    private static String normalizeKind(String raw) {
        if (raw == null) {
            return "ACTUACION";
        }
        String upper = raw.trim().toUpperCase();
        return KIND_DESCRIPTIONS.containsKey(upper) ? upper : "ACTUACION";
    }
}
