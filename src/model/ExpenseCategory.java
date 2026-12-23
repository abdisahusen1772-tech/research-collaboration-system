package model;

/**
 * Expense categories for research project budgets.
 */
public enum ExpenseCategory {
    EQUIPMENT("Equipment"),
    CONSUMABLES("Consumables"),
    TRAVEL("Travel"),
    SOFTWARE("Software & Licenses"),
    PERSONNEL("Personnel"),
    PUBLICATION("Publication Fees"),
    OTHER("Other");

    private final String displayName;

    ExpenseCategory(String displayName) {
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
