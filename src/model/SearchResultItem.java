package model;

import java.time.LocalDate;

/**
 * Unified row returned by GlobalSearchService across all workspace entities.
 */
public class SearchResultItem {
    private final String entityType;
    private final String entityId;
    private final String title;
    private final String projectCode;
    private final String status;
    private final String category;
    private final LocalDate date;
    private final String snippet;
    private final String targetSection;

    public SearchResultItem(
            String entityType,
            String entityId,
            String title,
            String projectCode,
            String status,
            String category,
            LocalDate date,
            String snippet,
            String targetSection) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.title = title;
        this.projectCode = projectCode;
        this.status = status;
        this.category = category;
        this.date = date;
        this.snippet = snippet;
        this.targetSection = targetSection;
    }

    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getTitle() { return title; }
    public String getProjectCode() { return projectCode; }
    public String getStatus() { return status; }
    public String getCategory() { return category; }
    public LocalDate getDate() { return date; }
    public String getSnippet() { return snippet; }
    public String getTargetSection() { return targetSection; }
}
