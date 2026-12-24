package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Abstract base class representing an authenticated system user.
 * Concrete subclasses (ProjectLeader, Researcher, Supervisor) demonstrate
 * inheritance and polymorphism by supplying their own role and permissions.
 */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String username;
    private String email;
    private String fullName;
    private String department;
    private String passwordHash;
    private String passwordSalt;
    private final LocalDateTime createdAt;

    protected User(
            String id,
            String username,
            String email,
            String fullName,
            String department,
            String passwordHash,
            String passwordSalt) {
        this.id = id;
        this.username = username;
        this.email = email == null ? "" : email;
        this.fullName = fullName;
        this.department = (department == null || department.trim().isEmpty()) ? "General Research" : department.trim();
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
        this.createdAt = LocalDateTime.now();
    }

    /** Polymorphic role identifier for this account subtype. */
    public abstract Role getRole();

    /** Polymorphic permission capabilities enforced by backend services. */
    public abstract PermissionSet getPermissions();

    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getDepartment() { return department; }
    public String getPasswordHash() { return passwordHash; }
    public String getPasswordSalt() { return passwordSalt; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setEmail(String email) {
        this.email = email == null ? "" : email.trim();
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public void setDepartment(String department) {
        if (department != null && !department.trim().isEmpty()) {
            this.department = department.trim();
        }
    }

    public void updatePassword(String newHash, String newSalt) {
        this.passwordHash = newHash;
        this.passwordSalt = newSalt;
    }

    @Override
    public String toString() {
        return fullName + " (@" + username + " - " + getRole().getDisplayName() + ")";
    }
}
