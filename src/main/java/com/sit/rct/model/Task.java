package com.sit.rct.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

public class Task implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String title;
    private String assignee;
    private LocalDate deadline;
    private TaskPriority priority;
    private TaskStatus status;

    public Task(String title, String assignee, LocalDate deadline,
                TaskPriority priority, TaskStatus status) {
        this.id = UUID.randomUUID().toString();
        this.title = title;
        this.assignee = assignee;
        this.deadline = deadline;
        this.priority = priority;
        this.status = status;
    }

    public boolean isOverdue() {
        return status != TaskStatus.DONE
                && deadline != null
                && deadline.isBefore(LocalDate.now());
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }

    public TaskPriority getPriority() { return priority; }
    public void setPriority(TaskPriority priority) { this.priority = priority; }

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
}