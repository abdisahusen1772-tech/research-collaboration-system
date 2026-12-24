package model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Simple laboratory resource / inventory item with low-stock and expiration alert checks.
 */
public class LabResource implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String projectId;
    private String name;
    private String description;
    private ResourceCategory category;
    private double availableQuantity;
    private String unit;
    private double minimumQuantity;
    private LocalDate expirationDate;

    public LabResource(
            String id,
            String projectId,
            String name,
            String description,
            ResourceCategory category,
            double availableQuantity,
            String unit,
            double minimumQuantity,
            LocalDate expirationDate) {
        this.id = id;
        this.projectId = projectId;
        this.name = name;
        this.description = description == null ? "" : description;
        this.category = category == null ? ResourceCategory.OTHER : category;
        this.availableQuantity = availableQuantity;
        this.unit = unit == null ? "units" : unit.trim();
        this.minimumQuantity = minimumQuantity;
        this.expirationDate = expirationDate;
    }

    public boolean isLowStock() {
        return availableQuantity <= minimumQuantity;
    }

    public boolean isExpired() {
        return expirationDate != null && expirationDate.isBefore(LocalDate.now());
    }

    public boolean isExpiringSoon() {
        if (expirationDate == null) return false;
        LocalDate today = LocalDate.now();
        return !expirationDate.isBefore(today) && !expirationDate.isAfter(today.plusDays(30));
    }

    public String getId() { return id; }
    public String getProjectId() { return projectId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public ResourceCategory getCategory() { return category; }
    public double getAvailableQuantity() { return availableQuantity; }
    public String getUnit() { return unit; }
    public double getMinimumQuantity() { return minimumQuantity; }
    public LocalDate getExpirationDate() { return expirationDate; }

    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description == null ? "" : description; }
    public void setCategory(ResourceCategory category) { this.category = category; }
    public void setAvailableQuantity(double qty) { this.availableQuantity = Math.max(0, qty); }
    public void setUnit(String unit) { this.unit = unit == null ? "units" : unit.trim(); }
    public void setMinimumQuantity(double minQty) { this.minimumQuantity = Math.max(0, minQty); }
    public void setExpirationDate(LocalDate expirationDate) { this.expirationDate = expirationDate; }
}
