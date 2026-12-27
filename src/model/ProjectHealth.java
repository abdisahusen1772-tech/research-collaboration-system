package model;

/**
 * Transparent, data-driven project health status (no AI predictions).
 */
public enum ProjectHealth {
    HEALTHY("Healthy", "[OK]"),
    NEEDS_ATTENTION("Needs Attention", "[!]"),
    AT_RISK("At Risk", "[X]");

    private final String displayName;
    private final String symbol;

    ProjectHealth(String displayName, String symbol) {
        this.displayName = displayName;
        this.symbol = symbol;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getSymbol() {
        return symbol;
    }

    @Override
    public String toString() {
        return symbol + " " + displayName;
    }
}
