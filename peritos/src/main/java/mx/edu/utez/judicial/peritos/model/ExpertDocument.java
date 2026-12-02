package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;

public class ExpertDocument {

    private final Long id;
    private final long expertId;
    private final String fileName;
    private final int sizeBytes;
    private final String storedPath;
    private final LocalDateTime uploadedAt;

    public ExpertDocument(Long id, long expertId, String fileName, int sizeBytes, String storedPath,
                          LocalDateTime uploadedAt) {
        this.id = id;
        this.expertId = expertId;
        this.fileName = fileName;
        this.sizeBytes = sizeBytes;
        this.storedPath = storedPath;
        this.uploadedAt = uploadedAt;
    }

    public ExpertDocument withId(Long newId) {
        return new ExpertDocument(newId, expertId, fileName, sizeBytes, storedPath, uploadedAt);
    }

    public Long getId() {
        return id;
    }

    public long getExpertId() {
        return expertId;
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
}
