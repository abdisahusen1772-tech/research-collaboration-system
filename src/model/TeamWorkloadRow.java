package model;

/**
 * Aggregated task workload row shown to Project Leaders and Supervisors in My Work.
 */
public class TeamWorkloadRow {
    private final String userId;
    private final String fullName;
    private final Role role;
    private final String department;
    private final int assignedCount;
    private final int completedCount;
    private final int inProgressCount;
    private final int pendingCount;
    private final int overdueCount;

    public TeamWorkloadRow(
            String userId,
            String fullName,
            Role role,
            String department,
            int assignedCount,
            int completedCount,
            int inProgressCount,
            int pendingCount,
            int overdueCount) {
        this.userId = userId;
        this.fullName = fullName;
        this.role = role;
        this.department = department;
        this.assignedCount = assignedCount;
        this.completedCount = completedCount;
        this.inProgressCount = inProgressCount;
        this.pendingCount = pendingCount;
        this.overdueCount = overdueCount;
    }

    public String getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public String getDepartment() { return department; }
    public int getAssignedCount() { return assignedCount; }
    public int getCompletedCount() { return completedCount; }
    public int getInProgressCount() { return inProgressCount; }
    public int getPendingCount() { return pendingCount; }
    public int getOverdueCount() { return overdueCount; }
}
