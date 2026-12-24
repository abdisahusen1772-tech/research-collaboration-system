package model;

/**
 * User roles supported by the Research Collaboration & Project Management System.
 */
public enum Role {
    PROJECT_LEADER("Project Leader"),
    RESEARCHER("Researcher"),
    SUPERVISOR("Supervisor");

    private final String displayName;

    Role(String displayName) {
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
