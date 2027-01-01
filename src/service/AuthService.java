package service;

import model.ProjectLeader;
import model.Researcher;
import model.Role;
import model.Supervisor;
import model.User;
import storage.AppException;
import storage.DataStore;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Handles authentication, first-run account setup, user registration, team member creation,
 * profile edits, and password changes using salted PBKDF2 hashes.
 */
public class AuthService {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-z0-9._-]+$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final DataStore store;
    private User currentUser;

    public AuthService(DataStore store) {
        this.store = store;
    }

    public boolean hasUsers() {
        return !store.getState().getUsers().isEmpty();
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void logout() {
        this.currentUser = null;
    }

    public User login(String identifier, String password) {
        store.refresh();
        String cleanId = identifier == null ? "" : identifier.trim().toLowerCase();
        if (cleanId.isEmpty() || password == null || password.isEmpty()) {
            throw new AppException("Please enter both username/email and password.");
        }
        List<User> users = store.getState().getUsers();
        if (users.isEmpty()) {
            throw new AppException("No accounts exist yet. Please create your first account and password.");
        }

        User matched = null;
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(cleanId)) {
                matched = u;
                break;
            }
        }
        if (matched == null) {
            List<User> emailMatches = new ArrayList<>();
            for (User u : users) {
                if (!u.getEmail().isEmpty() && u.getEmail().equalsIgnoreCase(cleanId)) {
                    emailMatches.add(u);
                }
            }
            if (emailMatches.size() > 1) {
                throw new AppException("Multiple accounts share this email address. Please sign in with your unique username.");
            }
            if (emailMatches.size() == 1) {
                matched = emailMatches.get(0);
            }
        }

        if (matched == null || !PasswordUtil.verifyPassword(password, matched.getPasswordHash(), matched.getPasswordSalt())) {
            throw new AppException("Invalid username or password.");
        }
        this.currentUser = matched;
        return matched;
    }

    public User registerAndSignIn(String fullName, String username, String email, String department, Role role, String password) {
        User created = createUserInternal(fullName, username, email, department, role, password);
        this.currentUser = created;
        return created;
    }

    /**
     * Allows a signed-in Project Leader to add multiple researchers, supervisors, or co-leaders
     * without logging out. Shared or blank emails are permitted as long as usernames remain unique.
     */
    public User addTeamMember(User actor, String fullName, String username, String email, String department, Role role, String password) {
        store.refresh();
        if (actor == null || !actor.getPermissions().canManageMembers()) {
            throw new AppException("Only Project Leaders are authorized to add new team members.");
        }
        return createUserInternal(fullName, username, email, department, role, password);
    }

    private User createUserInternal(String fullName, String username, String email, String department, Role role, String password) {
        String cleanName = fullName == null ? "" : fullName.trim();
        String cleanUser = username == null ? "" : username.trim().toLowerCase();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        String cleanDept = (department == null || department.trim().isEmpty()) ? "General Research" : department.trim();

        if (cleanName.length() < 2) {
            throw new AppException("Full name must be at least 2 characters.");
        }
        if (cleanUser.length() < 3 || !USERNAME_PATTERN.matcher(cleanUser).matches()) {
            throw new AppException("Username must be at least 3 characters (letters, numbers, dots, hyphens, or underscores).");
        }
        if (!cleanEmail.isEmpty() && !EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            throw new AppException("Please enter a valid email address or leave email blank.");
        }
        if (role == null) {
            throw new AppException("Please select a valid role.");
        }
        if (password == null || password.length() < 6) {
            throw new AppException("Password must be at least 6 characters long.");
        }

        for (User existing : store.getState().getUsers()) {
            if (existing.getUsername().equalsIgnoreCase(cleanUser)) {
                throw new AppException("Username '@" + cleanUser + "' is already taken. Choose a different username.");
            }
        }

        String id = "usr-" + UUID.randomUUID().toString().substring(0, 8);
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(password, salt);

        User created;
        if (role == Role.PROJECT_LEADER) {
            created = new ProjectLeader(id, cleanUser, cleanEmail, cleanName, cleanDept, hash, salt);
        } else if (role == Role.SUPERVISOR) {
            created = new Supervisor(id, cleanUser, cleanEmail, cleanName, cleanDept, hash, salt);
        } else {
            created = new Researcher(id, cleanUser, cleanEmail, cleanName, cleanDept, hash, salt);
        }

        store.getState().getUsers().add(created);
        store.save();
        return created;
    }

    public List<User> listUsers() {
        return new ArrayList<>(store.getState().getUsers());
    }

    public User findUserById(String userId) {
        if (userId == null) return null;
        for (User u : store.getState().getUsers()) {
            if (u.getId().equals(userId)) return u;
        }
        return null;
    }

    public String getUserDisplayName(String userId) {
        User u = findUserById(userId);
        return u == null ? "Unassigned" : u.getFullName();
    }

    public void updateProfile(User actor, String fullName, String department, String email) {
        if (actor == null) throw new AppException("Authentication required.");
        String cleanName = fullName == null ? "" : fullName.trim();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        if (cleanName.length() < 2) {
            throw new AppException("Full name cannot be empty.");
        }
        if (!cleanEmail.isEmpty() && !EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            throw new AppException("Please provide a valid email address or leave blank.");
        }
        actor.setFullName(cleanName);
        actor.setDepartment(department);
        actor.setEmail(cleanEmail);
        store.save();
    }

    public void changePassword(User actor, String currentPassword, String newPassword) {
        if (actor == null) throw new AppException("Authentication required.");
        if (!PasswordUtil.verifyPassword(currentPassword, actor.getPasswordHash(), actor.getPasswordSalt())) {
            throw new AppException("Current password is incorrect.");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new AppException("New password must be at least 6 characters long.");
        }
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(newPassword, salt);
        actor.updatePassword(hash, salt);
        store.save();
    }
}
