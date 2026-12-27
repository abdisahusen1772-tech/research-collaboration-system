package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Chronological audit entry recording important actions inside a research project.
 */
public class ProjectHistoryEntry implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String projectId;
    private final String actorUserId;
    private final String actionType;
    private final String title;
    private final String details;
    private final LocalDateTime timestamp;

    public ProjectHistoryEntry(
            String id,
            String projectId,
            String actorUserId,
            String actionType,
            String title,
            String details) {
        this.id = id;
        this.projectId = projectId;
        this.actorUserId = actorUserId;
        this.actionType = actionType;
        this.title = title;
        this.details = details == null ? "" : details;
        this.timestamp = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getProjectId() { return projectId; }
    public String getActorUserId() { return actorUserId; }
    public String getActionType() { return actionType; }
    public String getTitle() { return title; }
    public String getDetails() { return details; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
