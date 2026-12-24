package model;

/**
 * Workflow status for project tasks. OVERDUE is computed automatically when past deadline.
 */
public enum TaskStatus {
    PENDING("Pending", "[ ]"),
    IN_PROGRESS("In Progress", "[>]"),
    COMPLETED("Completed", "[+]"),
    OVERDUE("Overdue", "[!]");

    private final String displayName;
    private final String symbol;

    TaskStatus(String displayName, String symbol) {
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
