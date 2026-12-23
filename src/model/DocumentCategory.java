package model;

/**
 * Categories for registered research documents.
 */
public enum DocumentCategory {
    PROTOCOL("Protocol"),
    DATASET("Dataset"),
    REPORT("Report"),
    PAPER("Paper"),
    ETHICS("Ethics & Compliance"),
    OTHER("Other");

    private final String displayName;

    DocumentCategory(String displayName) {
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
