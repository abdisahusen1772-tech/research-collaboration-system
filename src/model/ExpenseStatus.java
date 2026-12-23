package model;

/**
 * Approval workflow states for recorded project expenses.
 */
public enum ExpenseStatus {
    PENDING("Pending Approval", "[?]"),
    APPROVED("Approved", "[+]"),
    REJECTED("Rejected", "[X]");

    private final String displayName;
    private final String symbol;

    ExpenseStatus(String displayName, String symbol) {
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
