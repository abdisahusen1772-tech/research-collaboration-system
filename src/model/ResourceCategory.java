package model;

/**
 * Categories for basic laboratory resource and inventory tracking.
 */
public enum ResourceCategory {
    REAGENT("Reagent"),
    CONSUMABLE("Consumable"),
    EQUIPMENT("Equipment"),
    SAMPLE("Sample"),
    OTHER("Other");

    private final String displayName;

    ResourceCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
