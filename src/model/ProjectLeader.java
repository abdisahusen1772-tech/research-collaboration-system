package model;

/**
 * Project Leader account with full management over projects, budgets, members, tasks, and archives.
 */
public class ProjectLeader extends User {
    private static final long serialVersionUID = 1L;

    public ProjectLeader(
            String id,
            String username,
            String email,
            String fullName,
            String department,
            String passwordHash,
            String passwordSalt) {
        super(id, username, email, fullName, department, passwordHash, passwordSalt);
    }

    @Override
    public Role getRole() {
        return Role.PROJECT_LEADER;
    }

    @Override
    public PermissionSet getPermissions() {
        return new PermissionSet(
                true,  // canManageProjects
                true,  // canArchiveProjects
                true,  // canManageMembers
                true,  // canAssignTasks
                true,  // canUpdateTaskProgress
                true,  // canSubmitResearch
                false, // canVerifyResearch (reserved for Supervisor)
                true,  // canManageDocuments
                true,  // canRecordExpense
                true,  // canApproveExpenses
                true,  // canManageResources
                true,  // canModerateComments
                true,  // canViewAllProjects
                true   // canViewTeamWorkload
        );
    }
}
