package model;

/**
 * Academic Supervisor account responsible for monitoring progress, reviewing activities,
 * verifying submitted research results, and moderating discussions.
 */
public class Supervisor extends User {
    private static final long serialVersionUID = 1L;

    public Supervisor(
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
        return Role.SUPERVISOR;
    }

    @Override
    public PermissionSet getPermissions() {
        return new PermissionSet(
                false, // canManageProjects
                false, // canArchiveProjects
                false, // canManageMembers
                false, // canAssignTasks
                false, // canUpdateTaskProgress
                false, // canSubmitResearch
                true,  // canVerifyResearch
                false, // canManageDocuments
                false, // canRecordExpense
                false, // canApproveExpenses
                false, // canManageResources
                true,  // canModerateComments
                true,  // canViewAllProjects
                true   // canViewTeamWorkload
        );
    }
}
