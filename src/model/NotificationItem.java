package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Deduplicated notification or smart reminder targeted at a specific user.
 */
public class NotificationItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String recipientUserId;
    private final String dedupeKey;
    private final NotificationType type;
    private final String title;
    private final String message;
    private final String projectId;
    private boolean read;
    private boolean dismissed;
    private final LocalDateTime createdAt;

    public NotificationItem(
            String id,
            String recipientUserId,
            String dedupeKey,
            NotificationType type,
            String title,
            String message,
            String projectId) {
        this.id = id;
        this.recipientUserId = recipientUserId;
        this.dedupeKey = dedupeKey;
        this.type = type;
        this.title = title;
        this.message = message;
        this.projectId = projectId;
        this.read = false;
        this.dismissed = false;
        this.createdAt = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getRecipientUserId() { return recipientUserId; }
    public String getDedupeKey() { return dedupeKey; }
    public NotificationType getType() { return type; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getProjectId() { return projectId; }
    public boolean isRead() { return read; }
    public boolean isDismissed() { return dismissed; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setRead(boolean read) { this.read = read; }
    public void setDismissed(boolean dismissed) { this.dismissed = dismissed; }
}
