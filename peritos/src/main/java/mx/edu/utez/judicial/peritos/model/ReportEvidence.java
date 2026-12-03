package mx.edu.utez.judicial.peritos.model;

import java.time.LocalDateTime;

public class ReportEvidence {

    public static final String PDF = "PDF";

    private final Long id;
    private final Long reportId;
    private final String fileName;
    private final String format;
    private final long sizeBytes;
    private final String storedPath;
    private final LocalDateTime uploadedAt;

    public ReportEvidence(Long id, Long reportId, String fileName, String format, long sizeBytes, String storedPath,
                          LocalDateTime uploadedAt) {
        this.id = id;
        this.reportId = reportId;
        this.fileName = fileName;
        this.format = format;
        this.sizeBytes = sizeBytes;
        this.storedPath = storedPath;
        this.uploadedAt = uploadedAt;
    }

    public ReportEvidence withIds(Long newId, Long newReportId) {
        return new ReportEvidence(newId, newReportId, fileName, format, sizeBytes, storedPath, uploadedAt);
    }

    public Long getId() {
        return id;
    }

    public Long getReportId() {
        return reportId;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFormat() {
        return format;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getStoredPath() {
        return storedPath;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }
}
