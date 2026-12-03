package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;

public class RequestAnnex {

    private final Long id;
    private final Long requestId;
    private final String fileName;
    private final long sizeBytes;
    private final String storedPath;
    private final LocalDateTime uploadedAt;

    public RequestAnnex(Long id, Long requestId, String fileName, long sizeBytes, String storedPath,
                        LocalDateTime uploadedAt) {
        this.id = id;
        this.requestId = requestId;
        this.fileName = fileName;
        this.sizeBytes = sizeBytes;
        this.storedPath = storedPath;
        this.uploadedAt = uploadedAt;
    }

    public RequestAnnex withIds(Long newId, Long newRequestId) {
        return new RequestAnnex(newId, newRequestId, fileName, sizeBytes, storedPath, uploadedAt);
    }

    public Long getId() {
        return id;
    }

    public Long getRequestId() {
        return requestId;
    }

    public String getFileName() {
        return fileName;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSizeText() {
        if (sizeBytes < 1024 * 1024) {
            return Math.max(1, Math.round(sizeBytes / 1024.0)) + " KB";
        }
        return String.format("%.1f MB", sizeBytes / (1024.0 * 1024.0));
    }

    public String getStoredPath() {
        return storedPath;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }
}
