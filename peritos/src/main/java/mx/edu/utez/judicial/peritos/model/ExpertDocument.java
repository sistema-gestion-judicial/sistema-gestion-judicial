package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ExpertDocument {

    private final Long id;
    private final long expertId;
    private final DocumentKind kind;
    private final String fileName;
    private final int sizeBytes;
    private final String storedPath;
    private final LocalDateTime uploadedAt;

    public ExpertDocument(Long id, long expertId, String fileName, int sizeBytes, String storedPath,
                          LocalDateTime uploadedAt) {
        this(id, expertId, null, fileName, sizeBytes, storedPath, uploadedAt);
    }

    public ExpertDocument(Long id, long expertId, DocumentKind kind, String fileName, int sizeBytes,
                          String storedPath, LocalDateTime uploadedAt) {
        this.id = id;
        this.expertId = expertId;
        this.kind = kind;
        this.fileName = fileName;
        this.sizeBytes = sizeBytes;
        this.storedPath = storedPath;
        this.uploadedAt = uploadedAt;
    }

    public ExpertDocument withId(Long newId) {
        return new ExpertDocument(newId, expertId, kind, fileName, sizeBytes, storedPath, uploadedAt);
    }

    public Long getId() {
        return id;
    }

    public long getExpertId() {
        return expertId;
    }

    /** Null for files uploaded before documents had a kind. */
    public DocumentKind getKind() {
        return kind;
    }

    public String getFileName() {
        return fileName;
    }

    public int getSizeBytes() {
        return sizeBytes;
    }

    public String getStoredPath() {
        return storedPath;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public String getUploadedDateText() {
        return uploadedAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public String getSizeText() {
        return String.format(Locale.ROOT, "%.1f MB", sizeBytes / (1024.0 * 1024.0));
    }
}
