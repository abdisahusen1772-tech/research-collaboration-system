package model;

import java.io.Serializable;

/**
 * Immutable capability flags returned polymorphically by each User subclass.
 * Backend services enforce these flags directly so security never relies on hiding buttons.
 */
public class PermissionSet implements Serializable {
    private static final long serialVersionUID = 1L;

    private final boolean canManageProjects;
    private final boolean canArchiveProjects;
    private final boolean canManageMembers;
    private final boolean canAssignTasks;
    private final boolean canUpdateTaskProgress;
    private final boolean canSubmitResearch;
    private final boolean canVerifyResearch;
    private final boolean canManageDocuments;
    private final boolean canRecordExpense;
    private final boolean canApproveExpenses;
    private final boolean canManageResources;
    private final boolean canModerateComments;
    private final boolean canViewAllProjects;
    private final boolean canViewTeamWorkload;

    public PermissionSet(
            boolean canManageProjects,
            boolean canArchiveProjects,
            boolean canManageMembers,
            boolean canAssignTasks,
            boolean canUpdateTaskProgress,
            boolean canSubmitResearch,
            boolean canVerifyResearch,
            boolean canManageDocuments,
            boolean canRecordExpense,
            boolean canApproveExpenses,
            boolean canManageResources,
            boolean canModerateComments,
            boolean canViewAllProjects,
            boolean canViewTeamWorkload) {
        this.canManageProjects = canManageProjects;
        this.canArchiveProjects = canArchiveProjects;
        this.canManageMembers = canManageMembers;
        this.canAssignTasks = canAssignTasks;
        this.canUpdateTaskProgress = canUpdateTaskProgress;
        this.canSubmitResearch = canSubmitResearch;
        this.canVerifyResearch = canVerifyResearch;
        this.canManageDocuments = canManageDocuments;
        this.canRecordExpense = canRecordExpense;
        this.canApproveExpenses = canApproveExpenses;
        this.canManageResources = canManageResources;
        this.canModerateComments = canModerateComments;
        this.canViewAllProjects = canViewAllProjects;
        this.canViewTeamWorkload = canViewTeamWorkload;
    }

    public boolean canManageProjects() { return canManageProjects; }
    public boolean canArchiveProjects() { return canArchiveProjects; }
    public boolean canManageMembers() { return canManageMembers; }
    public boolean canAssignTasks() { return canAssignTasks; }
    public boolean canUpdateTaskProgress() { return canUpdateTaskProgress; }
    public boolean canSubmitResearch() { return canSubmitResearch; }
    public boolean canVerifyResearch() { return canVerifyResearch; }
    public boolean canManageDocuments() { return canManageDocuments; }
    public boolean canRecordExpense() { return canRecordExpense; }
    public boolean canApproveExpenses() { return canApproveExpenses; }
    public boolean canManageResources() { return canManageResources; }
    public boolean canModerateComments() { return canModerateComments; }
    public boolean canViewAllProjects() { return canViewAllProjects; }
    public boolean canViewTeamWorkload() { return canViewTeamWorkload; }
}
