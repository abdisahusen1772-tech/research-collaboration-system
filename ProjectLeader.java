package com.sit.rct.model;

public class ProjectLeader extends User {
    private static final long serialVersionUID = 1L;

    public ProjectLeader(String id, String studentId, String name, String email, String password) {
        super(id, studentId, name, email, password);
    }

    @Override public UserRole getRole() { return UserRole.PROJECT_LEADER; }
    @Override public boolean canCreateProject() { return true; }
    @Override public boolean canArchiveProject() { return true; }
    @Override public boolean canApproveExpense() { return true; }
    @Override public boolean canReviewResearch() { return true; }
}
