package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Local discussion comment attached to a Project, Task, or ResearchActivity.
 */
public class Comment implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String projectId;
    private final CommentTargetType targetType;
    private final String targetId;
    private final String authorUserId;
    private String message;
    private final LocalDateTime createdAt;
    private LocalDateTime editedAt;

    public Comment(
            String id,
            String projectId,
            CommentTargetType targetType,
            String targetId,
            String authorUserId,
            String message) {
        this.id = id;
        this.projectId = projectId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.authorUserId = authorUserId;
        this.message = message;
        this.createdAt = LocalDateTime.now();
    }

    public void editMessage(String newMessage) {
        this.message = newMessage;
        this.editedAt = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getProjectId() { return projectId; }
    public CommentTargetType getTargetType() { return targetType; }
    public String getTargetId() { return targetId; }
    public String getAuthorUserId() { return authorUserId; }
    public String getMessage() { return message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getEditedAt() { return editedAt; }
}
