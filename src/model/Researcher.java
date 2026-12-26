package model;

/**
 * Researcher account focused on assigned projects, task progress, experiments, documents, and discussions.
 */
public class Researcher extends User {
    private static final long serialVersionUID = 1L;

    public Researcher(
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
        return Role.RESEARCHER;
    }

    @Override
    public PermissionSet getPermissions() {
        return new PermissionSet(
                false, // canManageProjects
                false, // canArchiveProjects
                false, // canManageMembers
                false, // canAssignTasks
                true,  // canUpdateTaskProgress
                true,  // canSubmitResearch
                false, // canVerifyResearch
                true,  // canManageDocuments
                true,  // canRecordExpense
                false, // canApproveExpenses
                true,  // canManageResources
                false, // canModerateComments
                false, // canViewAllProjects (assigned only)
                false  // canViewTeamWorkload
        );
    }
}
