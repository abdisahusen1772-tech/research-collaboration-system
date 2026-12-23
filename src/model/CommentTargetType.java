package model;

/**
 * Entity type that a local discussion comment belongs to.
 */
public enum CommentTargetType {
    PROJECT("Project"),
    TASK("Task"),
    ACTIVITY("Research Activity");

    private final String displayName;

    CommentTargetType(String displayName) {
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
