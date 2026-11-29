package com.sit.rct.model;

public class Researcher extends User {
    private static final long serialVersionUID = 1L;

    public Researcher(String id, String studentId, String name, String email, String password) {
        super(id, studentId, name, email, password);
    }

    @Override public UserRole getRole() { return UserRole.RESEARCHER; }
    @Override public boolean canCreateProject() { return false; }
    @Override public boolean canArchiveProject() { return false; }
    @Override public boolean canApproveExpense() { return false; }
    @Override public boolean canReviewResearch() { return false; }
}
