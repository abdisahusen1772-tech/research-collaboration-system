package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Represents one immutable snapshot in a document's version history.
 * Stores the archived physical file path created by java.nio.file.Files.copy
 * and honestly records whether a full physical backup succeeded.
 */
public class DocumentVersion implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int versionNumber;
    private final String originalFileName;
    private final String originalFilePath;
    private final String archivedFilePath;
    private final boolean physicalBackupCreated;
    private final String backupNote;
    private final long fileSizeBytes;
    private final String updatedByUserId;
    private final LocalDateTime updatedAt;
    private final String changeNotes;

    public DocumentVersion(
            int versionNumber,
            String originalFileName,
            String originalFilePath,
            String archivedFilePath,
            boolean physicalBackupCreated,
            String backupNote,
            long fileSizeBytes,
            String updatedByUserId,
            String changeNotes) {
        this.versionNumber = versionNumber;
        this.originalFileName = originalFileName == null ? "" : originalFileName;
        this.originalFilePath = originalFilePath == null ? "" : originalFilePath;
        this.archivedFilePath = archivedFilePath == null ? "" : archivedFilePath;
        this.physicalBackupCreated = physicalBackupCreated;
        this.backupNote = backupNote == null ? "" : backupNote;
        this.fileSizeBytes = Math.max(0L, fileSizeBytes);
        this.updatedByUserId = updatedByUserId;
        this.updatedAt = LocalDateTime.now();
        this.changeNotes = changeNotes == null ? "" : changeNotes;
    }

    public int getVersionNumber() { return versionNumber; }
    public String getOriginalFileName() { return originalFileName; }
    public String getOriginalFilePath() { return originalFilePath; }
    public String getArchivedFilePath() { return archivedFilePath; }
    public boolean isPhysicalBackupCreated() { return physicalBackupCreated; }
    public String getBackupNote() { return backupNote; }
    public long getFileSizeBytes() { return fileSizeBytes; }
    public String getUpdatedByUserId() { return updatedByUserId; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public String getChangeNotes() { return changeNotes; }
}
