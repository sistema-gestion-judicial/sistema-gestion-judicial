package mx.edu.utez.judicial.peritos.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import mx.edu.utez.judicial.peritos.dao.ExpertDao;
import mx.edu.utez.judicial.peritos.dao.ExpertDocumentDao;
import mx.edu.utez.judicial.peritos.dao.PeritosDaos;
import mx.edu.utez.judicial.peritos.exception.BusinessRuleException;
import mx.edu.utez.judicial.peritos.exception.NotFoundException;
import mx.edu.utez.judicial.peritos.model.DocumentKind;
import mx.edu.utez.judicial.peritos.model.ExpertDocument;

public class ExpertDocumentService {

    public static final long MAX_BYTES = 10L * 1024 * 1024;

    static final String NO_FILE = "Seleccione un archivo.";
    static final String ONLY_PDF = "Solo se permiten archivos PDF.";
    public static final String TOO_LARGE = "El archivo excede el máximo de 10 MB.";
    public static final String REQUEST_TOO_LARGE = "Los archivos juntos superan el máximo de 60 MB.";
    static final String NOT_A_PDF = "El archivo no es un PDF válido.";
    static final String UNKNOWN_EXPERT = "El perito que busca no existe.";
    static final String UNKNOWN_DOCUMENT = "El documento que busca no existe.";

    private final ExpertDao expertDao;
    private final ExpertDocumentDao documentDao;
    private final Path uploadDir;

    public ExpertDocumentService() {
        this(PeritosDaos.experts(), PeritosDaos.documents(), defaultUploadDir());
    }

    public ExpertDocumentService(ExpertDao expertDao, ExpertDocumentDao documentDao, Path uploadDir) {
        this.expertDao = expertDao;
        this.documentDao = documentDao;
        this.uploadDir = uploadDir;
    }

    public List<ExpertDocument> list(long expertId) {
        return documentDao.findByExpert(expertId);
    }

    /** The latest file of each kind; a new upload of a kind replaces the one shown. */
    public Map<DocumentKind, ExpertDocument> current(long expertId) {
        Map<DocumentKind, ExpertDocument> current = new EnumMap<>(DocumentKind.class);
        for (ExpertDocument document : documentDao.findByExpert(expertId)) {
            if (document.getKind() != null) {
                current.put(document.getKind(), document);
            }
        }
        return current;
    }

    /** Files uploaded before documents had a kind. */
    public List<ExpertDocument> others(long expertId) {
        return documentDao.findByExpert(expertId).stream()
            .filter(document -> document.getKind() == null)
            .toList();
    }

    public ExpertDocument document(long expertId, long documentId) {
        return documentDao.findByExpert(expertId).stream()
            .filter(document -> document.getId() == documentId)
            .findFirst()
            .orElseThrow(() -> new NotFoundException(UNKNOWN_DOCUMENT));
    }

    public ExpertDocument upload(long expertId, String submittedName, InputStream content) throws IOException {
        return upload(expertId, null, submittedName, content);
    }

    public ExpertDocument upload(long expertId, DocumentKind kind, String submittedName, InputStream content)
            throws IOException {
        if (expertDao.findById(expertId).isEmpty()) {
            throw new NotFoundException(UNKNOWN_EXPERT);
        }
        String fileName = baseName(submittedName);
        byte[] data = content.readNBytes((int) MAX_BYTES + 1);
        String problem = problemWith(fileName, data);
        if (problem != null) {
            throw new BusinessRuleException(problem);
        }
        Path folder = uploadDir.resolve(String.valueOf(expertId));
        Files.createDirectories(folder);
        Path file = folder.resolve(UUID.randomUUID() + ".pdf");
        Files.write(file, data);
        ExpertDocument document = new ExpertDocument(null, expertId, kind, fileName, data.length, file.toString(),
            LocalDateTime.now());
        return document.withId(documentDao.insert(document));
    }

    public String problemWith(String submittedName, byte[] data) {
        String fileName = baseName(submittedName);
        if (fileName.isEmpty()) {
            return NO_FILE;
        }
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            return ONLY_PDF;
        }
        if (data.length > MAX_BYTES) {
            return TOO_LARGE;
        }
        if (data.length < 5 || !new String(data, 0, 5, StandardCharsets.ISO_8859_1).startsWith("%PDF")) {
            return NOT_A_PDF;
        }
        return null;
    }

    static Path defaultUploadDir() {
        String configured = System.getenv("PERITOS_UPLOAD_DIR");
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured.trim());
        }
        return Path.of(System.getProperty("java.io.tmpdir"), "peritos-uploads");
    }

    private static String baseName(String submittedName) {
        if (submittedName == null) {
            return "";
        }
        String name = submittedName.substring(Math.max(submittedName.lastIndexOf('/'),
            submittedName.lastIndexOf('\\')) + 1);
        return name.trim();
    }
}
