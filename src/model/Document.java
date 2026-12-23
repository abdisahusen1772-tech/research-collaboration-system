package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Registered research document with full multi-version history and safe restoration support.
 */
public class Document implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String projectId;
    private String title;
    private String description;
    private DocumentCategory category;
    private int currentVersionNumber;
    private final List<DocumentVersion> versions = new ArrayList<>();
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Document(
            String id,
            String projectId,
            String title,
            String description,
            DocumentCategory category) {
        this.id = id;
        this.projectId = projectId;
        this.title = title;
        this.description = description == null ? "" : description;
        this.category = category == null ? DocumentCategory.OTHER : category;
        this.currentVersionNumber = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public void addVersion(DocumentVersion version) {
        versions.add(version);
        currentVersionNumber = version.getVersionNumber();
        updatedAt = LocalDateTime.now();
    }

    public DocumentVersion getLatestVersion() {
        if (versions.isEmpty()) return null;
        return versions.get(versions.size() - 1);
    }

    public DocumentVersion findVersion(int versionNumber) {
        for (DocumentVersion v : versions) {
            if (v.getVersionNumber() == versionNumber) return v;
        }
        return null;
    }

    public String getId() { return id; }
    public String getProjectId() { return projectId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public DocumentCategory getCategory() { return category; }
    public int getCurrentVersionNumber() { return currentVersionNumber; }
    public List<DocumentVersion> getVersions() { return versions; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setTitle(String title) { this.title = title; this.updatedAt = LocalDateTime.now(); }
    public void setDescription(String description) { this.description = description == null ? "" : description; this.updatedAt = LocalDateTime.now(); }
    public void setCategory(DocumentCategory category) { this.category = category; this.updatedAt = LocalDateTime.now(); }

    @Override
    public String toString() {
        return title + " (v" + currentVersionNumber + ")";
    }
}
