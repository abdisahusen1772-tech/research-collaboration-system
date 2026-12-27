package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a research project with unique code, timeline, budget, status, and members.
 */
public class ResearchProject implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String code;
    private String name;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private double budget;
    private String currency;
    private ProjectStatus status;
    private final String leaderId;
    private final List<String> memberIds = new ArrayList<>();
    private final List<String> supervisorIds = new ArrayList<>();
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ResearchProject(
            String id,
            String code,
            String name,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            double budget,
            String leaderId) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description == null ? "" : description;
        this.startDate = startDate;
        this.endDate = endDate;
        this.budget = budget;
        this.currency = "USD";
        this.status = ProjectStatus.ACTIVE;
        this.leaderId = leaderId;
        this.memberIds.add(leaderId);
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public String getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public double getBudget() { return budget; }
    public String getCurrency() { return "ETB".equalsIgnoreCase(currency) ? "ETB" : "USD"; }
    public ProjectStatus getStatus() { return status; }
    public String getLeaderId() { return leaderId; }
    public List<String> getMemberIds() { return memberIds; }
    public List<String> getSupervisorIds() { return supervisorIds; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setName(String name) { this.name = name; touch(); }
    public void setDescription(String description) { this.description = description == null ? "" : description; touch(); }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; touch(); }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; touch(); }
    public void setBudget(double budget) { this.budget = budget; touch(); }
    public void setCurrency(String currency) {
        this.currency = "ETB".equalsIgnoreCase(currency) ? "ETB" : "USD";
        touch();
    }
    public void setStatus(ProjectStatus status) { this.status = status; touch(); }
    public void touch() { this.updatedAt = LocalDateTime.now(); }

    public boolean isArchived() {
        return status == ProjectStatus.ARCHIVED;
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
