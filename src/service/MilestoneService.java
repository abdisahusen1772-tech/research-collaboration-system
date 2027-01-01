package service;

import model.Milestone;
import model.ResearchProject;
import model.User;
import storage.AppException;
import storage.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Manages project milestones and completion tracking.
 */
public class MilestoneService {
    private final DataStore store;
    private final ProjectService projects;
    private final HistoryService history;

    public MilestoneService(DataStore store, ProjectService projects, HistoryService history) {
        this.store = store;
        this.projects = projects;
        this.history = history;
    }

    public List<Milestone> listAccessibleMilestones(User user) {
        Set<String> allowed = projects.getAccessibleProjectIds(user);
        List<Milestone> list = new ArrayList<>();
        for (Milestone m : store.getState().getMilestones()) {
            if (allowed.contains(m.getProjectId())) list.add(m);
        }
        list.sort(Comparator.comparing(Milestone::getTargetDate));
        return list;
    }

    public Milestone createMilestone(
            User actor,
            String projectId,
            String title,
            String description,
            LocalDate targetDate,
            String responsibleUserId) {
        store.refresh();
        if (!actor.getPermissions().canManageProjects()) {
            throw new AppException("Only Project Leaders can create project milestones.");
        }
        ResearchProject project = projects.assertAccess(actor, projectId);
        projects.assertWritable(project);

        String cleanTitle = title == null ? "" : title.trim();
        if (cleanTitle.length() < 2) throw new AppException("Milestone title is required.");
        if (targetDate == null) throw new AppException("Valid target date is required.");

        String id = "ms-" + UUID.randomUUID().toString().substring(0, 8);
        Milestone m = new Milestone(id, projectId, cleanTitle, description, targetDate, responsibleUserId);
        store.getState().getMilestones().add(m);
        history.record(projectId, actor.getId(), "MILESTONE_CREATED", "Milestone Added",
                "Added milestone '" + cleanTitle + "' (target " + targetDate + ").");
        store.save();
        return m;
    }

    public void toggleCompleted(User actor, String milestoneId, boolean completed) {
        if (!actor.getPermissions().canManageProjects() && !actor.getPermissions().canUpdateTaskProgress()) {
            throw new AppException("You do not have permission to update milestones.");
        }
        Milestone found = null;
        for (Milestone m : store.getState().getMilestones()) {
            if (m.getId().equals(milestoneId)) {
                found = m;
                break;
            }
        }
        if (found == null) throw new AppException("Milestone not found.");
        ResearchProject project = projects.assertAccess(actor, found.getProjectId());
        projects.assertWritable(project);

        found.setCompleted(completed);
        history.record(project.getId(), actor.getId(), "MILESTONE_UPDATED",
                completed ? "Milestone Completed" : "Milestone Reopened",
                "Marked '" + found.getTitle() + "' as " + (completed ? "completed." : "pending."));
        store.save();
    }

    public void deleteMilestone(User actor, String milestoneId) {
        store.refresh();
        if (!actor.getPermissions().canManageProjects()) {
            throw new AppException("Only Project Leaders can delete milestones.");
        }
        Milestone found = null;
        for (Milestone m : store.getState().getMilestones()) {
            if (m.getId().equals(milestoneId)) {
                found = m;
                break;
            }
        }
        if (found == null) throw new AppException("Milestone not found.");
        ResearchProject project = projects.assertAccess(actor, found.getProjectId());
        projects.assertWritable(project);

        store.getState().getMilestones().remove(found);
        history.record(project.getId(), actor.getId(), "MILESTONE_DELETED", "Milestone Deleted",
                "Removed milestone '" + found.getTitle() + "'.");
        store.save();
    }
}
