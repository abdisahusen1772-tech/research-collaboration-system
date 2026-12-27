package service;

import model.Expense;
import model.ExpenseStatus;
import model.Milestone;
import model.ProjectHealth;
import model.ProjectMetrics;
import model.ProjectStatus;
import model.ResearchProject;
import model.Role;
import model.Task;
import model.TaskStatus;
import model.User;
import storage.AppException;
import storage.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Manages research projects, member assignments, archive/restore governance,
 * data-driven completion metrics, and transparent project health indicators.
 */
public class ProjectService {
    private final DataStore store;
    private final HistoryService history;

    public ProjectService(DataStore store, HistoryService history) {
        this.store = store;
        this.history = history;
    }

    public List<ResearchProject> getAccessibleProjects(User user) {
        List<ResearchProject> all = store.getState().getProjects();
        if (user.getPermissions().canViewAllProjects()) {
            return new ArrayList<>(all);
        }
        List<ResearchProject> mine = new ArrayList<>();
        String uid = user.getId();
        for (ResearchProject p : all) {
            if (p.getLeaderId().equals(uid)
                    || p.getMemberIds().contains(uid)
                    || p.getSupervisorIds().contains(uid)) {
                mine.add(p);
            }
        }
        return mine;
    }

    public Set<String> getAccessibleProjectIds(User user) {
        Set<String> ids = new HashSet<>();
        for (ResearchProject p : getAccessibleProjects(user)) {
            ids.add(p.getId());
        }
        return ids;
    }

    public ResearchProject findById(String projectId) {
        for (ResearchProject p : store.getState().getProjects()) {
            if (p.getId().equals(projectId)) return p;
        }
        return null;
    }

    public ResearchProject assertAccess(User user, String projectId) {
        ResearchProject project = findById(projectId);
        if (project == null) {
            throw new AppException("Research project not found.");
        }
        if (user.getPermissions().canViewAllProjects()) return project;
        String uid = user.getId();
        if (project.getLeaderId().equals(uid)
                || project.getMemberIds().contains(uid)
                || project.getSupervisorIds().contains(uid)) {
            return project;
        }
        throw new AppException("You do not have permission to access this project.");
    }

    public void assertWritable(ResearchProject project) {
        if (project.isArchived()) {
            throw new AppException("Project " + project.getCode()
                    + " is archived and read-only. Restore it before making changes.");
        }
    }

    public ResearchProject createProject(
            User actor,
            String code,
            String name,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            double budget,
            List<String> initialMemberIds) {
        return createProject(actor, code, name, description, startDate, endDate, budget, initialMemberIds, "USD");
    }

    public ResearchProject createProject(
            User actor,
            String code,
            String name,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            double budget,
            List<String> initialMemberIds,
            String currency) {
        if (!actor.getPermissions().canManageProjects()) {
            throw new AppException("Only Project Leaders are authorized to create research projects.");
        }
        String cleanCode = code == null ? "" : code.trim().toUpperCase();
        String cleanName = name == null ? "" : name.trim();
        if (cleanCode.length() < 2) {
            throw new AppException("Unique project code is required (at least 2 characters).");
        }
        if (cleanName.length() < 3) {
            throw new AppException("Project name must be at least 3 characters.");
        }
        if (startDate == null || endDate == null) {
            throw new AppException("Valid start and end dates are required.");
        }
        if (endDate.isBefore(startDate)) {
            throw new AppException("Project end date cannot be earlier than the start date.");
        }
        if (Double.isNaN(budget) || Double.isInfinite(budget) || budget < 0) {
            throw new AppException("Project budget must be a valid non-negative amount.");
        }
        for (ResearchProject p : store.getState().getProjects()) {
            if (p.getCode().equalsIgnoreCase(cleanCode)) {
                throw new AppException("Project code '" + cleanCode + "' is already in use.");
            }
        }

        String id = "proj-" + UUID.randomUUID().toString().substring(0, 8);
        double roundedBudget = Math.round(budget * 100.0) / 100.0;
        ResearchProject project = new ResearchProject(id, cleanCode, cleanName, description, startDate, endDate, roundedBudget, actor.getId());
        project.setCurrency(currency);

        if (initialMemberIds != null) {
            for (String uid : initialMemberIds) {
                User found = findUserById(uid);
                if (found != null && !project.getMemberIds().contains(uid)) {
                    project.getMemberIds().add(uid);
                    if (found.getRole() == Role.SUPERVISOR && !project.getSupervisorIds().contains(uid)) {
                        project.getSupervisorIds().add(uid);
                    }
                }
            }
        }

        store.getState().getProjects().add(project);
        String budgetText = "ETB".equalsIgnoreCase(project.getCurrency())
                ? String.format("ETB %.2f", roundedBudget)
                : String.format("$%.2f", roundedBudget);
        history.record(id, actor.getId(), "PROJECT_CREATED", "Project Created",
                "Created " + cleanCode + " (" + cleanName + ") with budget " + budgetText + ".");
        store.save();
        return project;
    }

    public ResearchProject updateProject(
            User actor,
            String projectId,
            String name,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            double budget,
            ProjectStatus status) {
        if (!actor.getPermissions().canManageProjects()) {
            throw new AppException("Only Project Leaders are authorized to edit projects.");
        }
        ResearchProject project = assertAccess(actor, projectId);
        assertWritable(project);

        String cleanName = name == null ? "" : name.trim();
        if (cleanName.length() < 3) throw new AppException("Project name must be at least 3 characters.");
        if (startDate == null || endDate == null) throw new AppException("Valid dates are required.");
        if (endDate.isBefore(startDate)) throw new AppException("End date cannot be earlier than start date.");
        if (Double.isNaN(budget) || Double.isInfinite(budget) || budget < 0) {
            throw new AppException("Budget must be a valid non-negative amount.");
        }

        project.setName(cleanName);
        project.setDescription(description);
        project.setStartDate(startDate);
        project.setEndDate(endDate);
        project.setBudget(Math.round(budget * 100.0) / 100.0);
        if (status == ProjectStatus.ACTIVE || status == ProjectStatus.COMPLETED) {
            project.setStatus(status);
        }

        history.record(projectId, actor.getId(), "PROJECT_UPDATED", "Project Updated",
                "Updated metadata and budget for " + project.getCode() + ".");
        store.save();
        return project;
    }

    public void assignMember(User actor, String projectId, String memberUserId) {
        if (!actor.getPermissions().canManageMembers()) {
            throw new AppException("Only Project Leaders can assign project members.");
        }
        ResearchProject project = assertAccess(actor, projectId);
        assertWritable(project);

        User target = findUserById(memberUserId);
        if (target == null) throw new AppException("Selected user does not exist.");
        if (project.getMemberIds().contains(memberUserId)) {
            throw new AppException(target.getFullName() + " is already assigned to " + project.getCode() + ".");
        }

        project.getMemberIds().add(memberUserId);
        if (target.getRole() == Role.SUPERVISOR && !project.getSupervisorIds().contains(memberUserId)) {
            project.getSupervisorIds().add(memberUserId);
        }
        project.touch();
        history.record(projectId, actor.getId(), "MEMBER_ASSIGNED", "Member Assigned",
                "Assigned " + target.getFullName() + " (" + target.getRole().getDisplayName() + ") to " + project.getCode() + ".");
        store.save();
    }

    public void removeMember(User actor, String projectId, String memberUserId) {
        if (!actor.getPermissions().canManageMembers()) {
            throw new AppException("Only Project Leaders can remove project members.");
        }
        ResearchProject project = assertAccess(actor, projectId);
        assertWritable(project);

        if (project.getLeaderId().equals(memberUserId)) {
            throw new AppException("Cannot remove the project leader from their own project.");
        }
        User target = findUserById(memberUserId);
        project.getMemberIds().remove(memberUserId);
        project.getSupervisorIds().remove(memberUserId);
        project.touch();
        history.record(projectId, actor.getId(), "MEMBER_REMOVED", "Member Removed",
                "Removed " + (target == null ? memberUserId : target.getFullName()) + " from " + project.getCode() + ".");
        store.save();
    }

    public void archiveProject(User actor, String projectId) {
        if (!actor.getPermissions().canArchiveProjects()) {
            throw new AppException("Only Project Leaders can archive projects.");
        }
        ResearchProject project = assertAccess(actor, projectId);
        project.setStatus(ProjectStatus.ARCHIVED);
        history.record(projectId, actor.getId(), "PROJECT_ARCHIVED", "Project Archived",
                "Archived " + project.getCode() + ". Modifications are now locked (read-only).");
        store.save();
    }

    public void restoreProject(User actor, String projectId) {
        if (!actor.getPermissions().canArchiveProjects()) {
            throw new AppException("Only Project Leaders can restore archived projects.");
        }
        ResearchProject project = assertAccess(actor, projectId);
        project.setStatus(ProjectStatus.ACTIVE);
        history.record(projectId, actor.getId(), "PROJECT_RESTORED", "Project Restored",
                "Restored " + project.getCode() + " to Active status.");
        store.save();
    }

    /**
     * Calculates progress strictly from real tasks, milestones, and expenses.
     * Transparent health rules:
     * - AT_RISK: budget >= 100%, OR overdue tasks >= 2, OR missed milestones >= 2.
     * - NEEDS_ATTENTION: budget >= 80%, OR overdue tasks >= 1, OR missed milestones >= 1.
     * - HEALTHY: otherwise.
     */
    public ProjectMetrics computeMetrics(String projectId) {
        ResearchProject project = findById(projectId);
        if (project == null) {
            return new ProjectMetrics(projectId, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                    ProjectHealth.HEALTHY, List.of("Project not found."));
        }

        int totalTasks = 0, completed = 0, pending = 0, inProgress = 0, overdue = 0;
        for (Task t : store.getState().getTasks()) {
            if (!projectId.equals(t.getProjectId())) continue;
            totalTasks++;
            TaskStatus eff = t.getEffectiveStatus();
            if (eff == TaskStatus.COMPLETED) completed++;
            else if (eff == TaskStatus.OVERDUE) overdue++;
            else if (eff == TaskStatus.IN_PROGRESS) inProgress++;
            else pending++;
        }
        int completionPct = totalTasks == 0 ? 0 : (int) Math.round((completed * 100.0) / totalTasks);

        int missedMilestones = 0, upcomingMilestones = 0;
        LocalDate today = LocalDate.now();
        for (Milestone m : store.getState().getMilestones()) {
            if (!projectId.equals(m.getProjectId())) continue;
            if (m.isCompleted()) continue;
            if (m.isMissed()) missedMilestones++;
            else if (m.getTargetDate() != null && !m.getTargetDate().isAfter(today.plusDays(14))) {
                upcomingMilestones++;
            }
        }

        double recordedSpend = 0.0, approvedSpend = 0.0;
        for (Expense e : store.getState().getExpenses()) {
            if (!projectId.equals(e.getProjectId())) continue;
            recordedSpend += e.getAmount();
            if (e.getStatus() == ExpenseStatus.APPROVED) {
                approvedSpend += e.getAmount();
            }
        }
        double remaining = project.getBudget() - approvedSpend;
        int utilPct = project.getBudget() <= 0
                ? (approvedSpend > 0 ? 100 : 0)
                : (int) Math.round((approvedSpend * 100.0) / project.getBudget());

        List<String> reasons = new ArrayList<>();
        ProjectHealth health;
        if (utilPct > 100 || (project.getBudget() > 0 && approvedSpend > project.getBudget())) {
            reasons.add("Approved spending exceeds allocated budget (" + utilPct + "%).");
        }
        if (overdue > 0) {
            reasons.add(overdue + " overdue task" + (overdue == 1 ? "" : "s") + ".");
        }
        if (missedMilestones > 0) {
            reasons.add(missedMilestones + " missed milestone" + (missedMilestones == 1 ? "" : "s") + ".");
        }
        if (utilPct >= 80 && utilPct <= 100) {
            reasons.add("Budget utilization is high (" + utilPct + "%).");
        }

        if (approvedSpend > project.getBudget() || overdue >= 2 || missedMilestones >= 2) {
            health = ProjectHealth.AT_RISK;
        } else if (utilPct >= 80 || overdue >= 1 || missedMilestones >= 1) {
            health = ProjectHealth.NEEDS_ATTENTION;
        } else {
            health = ProjectHealth.HEALTHY;
            if (reasons.isEmpty()) {
                reasons.add("No overdue tasks, missed milestones, or budget alerts.");
            }
        }

        return new ProjectMetrics(
                projectId, totalTasks, completed, pending, inProgress, overdue,
                completionPct, missedMilestones, upcomingMilestones,
                recordedSpend, approvedSpend, remaining, utilPct, health, reasons);
    }

    private User findUserById(String userId) {
        for (User u : store.getState().getUsers()) {
            if (u.getId().equals(userId)) return u;
        }
        return null;
    }
}
