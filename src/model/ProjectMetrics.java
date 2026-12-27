package model;

import java.util.List;

/**
 * Calculated, read-only snapshot of a project's progress, budget utilization, and transparent health.
 */
public class ProjectMetrics {
    private final String projectId;
    private final int totalTasks;
    private final int completedTasks;
    private final int pendingTasks;
    private final int inProgressTasks;
    private final int overdueTasks;
    private final int completionPercentage;
    private final int missedMilestones;
    private final int upcomingMilestones;
    private final double totalRecordedSpend;
    private final double totalApprovedSpend;
    private final double remainingBudget;
    private final int budgetUtilizationPct;
    private final ProjectHealth health;
    private final List<String> healthReasons;

    public ProjectMetrics(
            String projectId,
            int totalTasks,
            int completedTasks,
            int pendingTasks,
            int inProgressTasks,
            int overdueTasks,
            int completionPercentage,
            int missedMilestones,
            int upcomingMilestones,
            double totalRecordedSpend,
            double totalApprovedSpend,
            double remainingBudget,
            int budgetUtilizationPct,
            ProjectHealth health,
            List<String> healthReasons) {
        this.projectId = projectId;
        this.totalTasks = totalTasks;
        this.completedTasks = completedTasks;
        this.pendingTasks = pendingTasks;
        this.inProgressTasks = inProgressTasks;
        this.overdueTasks = overdueTasks;
        this.completionPercentage = completionPercentage;
        this.missedMilestones = missedMilestones;
        this.upcomingMilestones = upcomingMilestones;
        this.totalRecordedSpend = totalRecordedSpend;
        this.totalApprovedSpend = totalApprovedSpend;
        this.remainingBudget = remainingBudget;
        this.budgetUtilizationPct = budgetUtilizationPct;
        this.health = health;
        this.healthReasons = healthReasons;
    }

    public String getProjectId() { return projectId; }
    public int getTotalTasks() { return totalTasks; }
    public int getCompletedTasks() { return completedTasks; }
    public int getPendingTasks() { return pendingTasks; }
    public int getInProgressTasks() { return inProgressTasks; }
    public int getOverdueTasks() { return overdueTasks; }
    public int getCompletionPercentage() { return completionPercentage; }
    public int getMissedMilestones() { return missedMilestones; }
    public int getUpcomingMilestones() { return upcomingMilestones; }
    public double getTotalRecordedSpend() { return totalRecordedSpend; }
    public double getTotalApprovedSpend() { return totalApprovedSpend; }
    public double getRemainingBudget() { return remainingBudget; }
    public int getBudgetUtilizationPct() { return budgetUtilizationPct; }
    public ProjectHealth getHealth() { return health; }
    public List<String> getHealthReasons() { return healthReasons; }
}
