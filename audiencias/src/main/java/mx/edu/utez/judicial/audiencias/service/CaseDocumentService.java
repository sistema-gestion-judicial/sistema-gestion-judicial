package mx.edu.utez.judicial.audiencias.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

/**
 * Validates and stores PDF uploads for Audiencias (signed minutes, consolidated final files, and actuaciones).
 * Only genuine PDFs up to 20 MB are accepted.
 */
public class CaseDocumentService {

    public static final long MAX_BYTES = 20L * 1024 * 1024;

    private final Path uploadDir;

    public CaseDocumentService() {
        this(defaultUploadDir());
    }

    public CaseDocumentService(Path uploadDir) {
        this.uploadDir = uploadDir.toAbsolutePath().normalize();
    }

    public record StoredFile(String fileName, long fileSize, Path storedPath) {
    }

    public StoredFile storePdf(int caseId, String submittedName, InputStream content) throws IOException {
        String fileName = baseName(submittedName);
        byte[] data = content.readNBytes((int) MAX_BYTES + 1);
        String problem = problemWith(fileName, data);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        Path folder = uploadDir.resolve(String.valueOf(caseId));
        Files.createDirectories(folder);
        Path target = folder.resolve(UUID.randomUUID() + ".pdf").normalize();
        Files.write(target, data);
        return new StoredFile(fileName, data.length, target);
    }

    public byte[] readStoredPdf(String storagePath) throws IOException {
        if (storagePath == null || storagePath.isBlank()) {
            return null;
        }
        Path path = Path.of(storagePath).toAbsolutePath().normalize();
        if (!path.startsWith(uploadDir) || !Files.isRegularFile(path)) {
            return null;
        }
        return Files.readAllBytes(path);
    }

    public static String problemWith(String submittedName, byte[] data) {
        String fileName = baseName(submittedName);
        if (fileName.isEmpty()) {
            return "Seleccione un archivo PDF.";
        }
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            return "Solo se admite formato PDF.";
        }
        if (data.length > MAX_BYTES) {
            return "El archivo excede el tamaño máximo permitido de 20 MB.";
        }
        if (data.length < 5 || !new String(data, 0, 5, StandardCharsets.ISO_8859_1).startsWith("%PDF")) {
            return "El archivo seleccionado no es un PDF válido.";
        }
        return null;
    }

    static Path defaultUploadDir() {
        String configured = System.getenv("AUDIENCIAS_UPLOAD_DIR");
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured.trim());
        }
        return Path.of(System.getProperty("java.io.tmpdir"), "audiencias-uploads");
    }

    private static String baseName(String submittedName) {
        if (submittedName == null) {
            return "";
        }
        int slash = Math.max(submittedName.lastIndexOf('/'), submittedName.lastIndexOf('\\'));
        return submittedName.substring(slash + 1).trim();
    }
}
