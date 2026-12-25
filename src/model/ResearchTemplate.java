package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Reusable research protocol or experiment template used to pre-fill new research activities.
 */
public class ResearchTemplate implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private String category;
    private String description;
    private String objective;
    private String researchQuestion;
    private String methodology;
    private String materials;
    private String procedure;
    private String observationsGuide;
    private String resultsGuide;
    private String conclusionGuide;
    private final String createdByUserId;
    private final LocalDateTime createdAt;

    public ResearchTemplate(
            String id,
            String name,
            String category,
            String description,
            String objective,
            String researchQuestion,
            String methodology,
            String materials,
            String procedure,
            String observationsGuide,
            String resultsGuide,
            String conclusionGuide,
            String createdByUserId) {
        this.id = id;
        this.name = name;
        this.category = category == null ? "General Research Activity" : category;
        this.description = safe(description);
        this.objective = safe(objective);
        this.researchQuestion = safe(researchQuestion);
        this.methodology = safe(methodology);
        this.materials = safe(materials);
        this.procedure = safe(procedure);
        this.observationsGuide = safe(observationsGuide);
        this.resultsGuide = safe(resultsGuide);
        this.conclusionGuide = safe(conclusionGuide);
        this.createdByUserId = createdByUserId;
        this.createdAt = LocalDateTime.now();
    }

    private String safe(String val) {
        return val == null ? "" : val;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getObjective() { return objective; }
    public String getResearchQuestion() { return researchQuestion; }
    public String getMethodology() { return methodology; }
    public String getMaterials() { return materials; }
    public String getProcedure() { return procedure; }
    public String getObservationsGuide() { return observationsGuide; }
    public String getResultsGuide() { return resultsGuide; }
    public String getConclusionGuide() { return conclusionGuide; }
    public String getCreatedByUserId() { return createdByUserId; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return name + " (" + category + ")";
    }
}
