package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Documented research experiment or activity, optionally linked to a ResearchTemplate and a ResearchResult.
 */
public class ResearchActivity implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String projectId;
    private final String templateId;
    private String title;
    private String description;
    private String methodology;
    private String observations;
    private LocalDate date;
    private final String researcherId;
    private ResearchResult result;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ResearchActivity(
            String id,
            String projectId,
            String templateId,
            String title,
            String description,
            String methodology,
            String observations,
            LocalDate date,
            String researcherId) {
        this.id = id;
        this.projectId = projectId;
        this.templateId = templateId;
        this.title = title;
        this.description = description == null ? "" : description;
        this.methodology = methodology == null ? "" : methodology;
        this.observations = observations == null ? "" : observations;
        this.date = date;
        this.researcherId = researcherId;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public String getId() { return id; }
    public String getProjectId() { return projectId; }
    public String getTemplateId() { return templateId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getMethodology() { return methodology; }
    public String getObservations() { return observations; }
    public LocalDate getDate() { return date; }
    public String getResearcherId() { return researcherId; }
    public ResearchResult getResult() { return result; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setTitle(String title) { this.title = title; touch(); }
    public void setDescription(String description) { this.description = description == null ? "" : description; touch(); }
    public void setMethodology(String methodology) { this.methodology = methodology == null ? "" : methodology; touch(); }
    public void setObservations(String observations) { this.observations = observations == null ? "" : observations; touch(); }
    public void setDate(LocalDate date) { this.date = date; touch(); }
    public void setResult(ResearchResult result) { this.result = result; touch(); }
    public void touch() { this.updatedAt = LocalDateTime.now(); }

    @Override
    public String toString() {
        return title + " (" + date + ")";
    }
}
