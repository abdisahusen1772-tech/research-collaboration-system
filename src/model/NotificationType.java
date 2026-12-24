package model;

/**
 * Types of smart deduplicated reminders and workspace notifications.
 */
public enum NotificationType {
    DEADLINE_UPCOMING("Upcoming Deadline"),
    TASK_OVERDUE("Overdue Task"),
    TASK_COMPLETED("Task Completed"),
    BUDGET_THRESHOLD("Budget Threshold"),
    OVER_BUDGET("Over Budget"),
    RESULT_VERIFICATION("Pending Verification"),
    MILESTONE_APPROACHING("Approaching Milestone"),
    LOW_RESOURCE("Low Resource Stock"),
    RESOURCE_EXPIRING("Expiring Resource"),
    PROJECT_UPDATE("Project Update"),
    COMMENT("Discussion Comment");

    private final String displayName;

    NotificationType(String displayName) {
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
