package model;

/**
 * Supervisor verification status for submitted research results.
 */
public enum VerificationStatus {
    PENDING_REVIEW("Pending Review", "[?]"),
    VERIFIED("Verified", "[+]"),
    NEEDS_REVISION("Needs Revision", "[!]");

    private final String displayName;
    private final String symbol;

    VerificationStatus(String displayName, String symbol) {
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
