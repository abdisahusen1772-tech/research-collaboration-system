package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Project milestone marking a major research checkpoint and target completion date.
 */
public class Milestone implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String projectId;
    private String title;
    private String description;
    private LocalDate targetDate;
    private boolean completed;
    private LocalDateTime completedAt;
    private String responsibleUserId;

    public Milestone(
            String id,
            String projectId,
            String title,
            String description,
            LocalDate targetDate,
            String responsibleUserId) {
        this.id = id;
        this.projectId = projectId;
        this.title = title;
        this.description = description == null ? "" : description;
        this.targetDate = targetDate;
        this.responsibleUserId = responsibleUserId;
        this.completed = false;
    }

    public boolean isMissed() {
        return !completed && targetDate != null && targetDate.isBefore(LocalDate.now());
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
        this.completedAt = completed ? LocalDateTime.now() : null;
    }

    public String getId() { return id; }
    public String getProjectId() { return projectId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDate getTargetDate() { return targetDate; }
    public boolean isCompleted() { return completed; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public String getResponsibleUserId() { return responsibleUserId; }

    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description == null ? "" : description; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }
    public void setResponsibleUserId(String responsibleUserId) { this.responsibleUserId = responsibleUserId; }
}
