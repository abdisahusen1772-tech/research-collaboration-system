package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Project expenditure record with approval status tracked for budget governance.
 */
public class Expense implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String projectId;
    private ExpenseCategory category;
    private String description;
    private LocalDate date;
    private double amount;
    private ExpenseStatus status;
    private final String recordedByUserId;
    private String reviewedByUserId;
    private String reviewNotes;
    private final LocalDateTime createdAt;
    private LocalDateTime reviewedAt;

    public Expense(
            String id,
            String projectId,
            ExpenseCategory category,
            String description,
            LocalDate date,
            double amount,
            String recordedByUserId) {
        this.id = id;
        this.projectId = projectId;
        this.category = category == null ? ExpenseCategory.OTHER : category;
        this.description = description == null ? "" : description;
        this.date = date;
        this.amount = amount;
        this.status = ExpenseStatus.PENDING;
        this.recordedByUserId = recordedByUserId;
        this.reviewNotes = "";
        this.createdAt = LocalDateTime.now();
    }

    public void review(String reviewerId, ExpenseStatus newStatus, String notes) {
        this.reviewedByUserId = reviewerId;
        this.status = newStatus;
        this.reviewNotes = notes == null ? "" : notes;
        this.reviewedAt = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getProjectId() { return projectId; }
    public ExpenseCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public LocalDate getDate() { return date; }
    public double getAmount() { return amount; }
    public ExpenseStatus getStatus() { return status; }
    public String getRecordedByUserId() { return recordedByUserId; }
    public String getReviewedByUserId() { return reviewedByUserId; }
    public String getReviewNotes() { return reviewNotes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}
