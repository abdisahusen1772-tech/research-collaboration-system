package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a project task with priority, deadline, status, assignee, and prerequisite dependencies.
 */
public class Task implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String projectId;
    private String title;
    private String description;
    private String assigneeId;
    private LocalDate deadline;
    private TaskPriority priority;
    private TaskStatus status;
    private final List<String> prerequisiteTaskIds = new ArrayList<>();
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Task(
            String id,
            String projectId,
            String title,
            String description,
            String assigneeId,
            LocalDate deadline,
            TaskPriority priority) {
        this.id = id;
        this.projectId = projectId;
        this.title = title;
        this.description = description == null ? "" : description;
        this.assigneeId = assigneeId;
        this.deadline = deadline;
        this.priority = priority == null ? TaskPriority.MEDIUM : priority;
        this.status = TaskStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    /**
     * Computes effective status dynamically: non-completed tasks past their deadline appear OVERDUE.
     */
    public TaskStatus getEffectiveStatus() {
        if (status != TaskStatus.COMPLETED && deadline != null && deadline.isBefore(LocalDate.now())) {
            return TaskStatus.OVERDUE;
        }
        return status;
    }

    public String getId() { return id; }
    public String getProjectId() { return projectId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getAssigneeId() { return assigneeId; }
    public LocalDate getDeadline() { return deadline; }
    public TaskPriority getPriority() { return priority; }
    public TaskStatus getStatus() { return status; }
    public List<String> getPrerequisiteTaskIds() { return prerequisiteTaskIds; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setTitle(String title) { this.title = title; touch(); }
    public void setDescription(String description) { this.description = description == null ? "" : description; touch(); }
    public void setAssigneeId(String assigneeId) { this.assigneeId = assigneeId; touch(); }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; touch(); }
    public void setPriority(TaskPriority priority) { this.priority = priority; touch(); }
    public void setStatus(TaskStatus status) { this.status = status; touch(); }
    public void touch() { this.updatedAt = LocalDateTime.now(); }

    @Override
    public String toString() {
        return title + " (Due " + deadline + ")";
    }
}
