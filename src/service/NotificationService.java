package service;

import model.LabResource;
import model.Milestone;
import model.NotificationItem;
import model.NotificationType;
import model.ProjectMetrics;
import model.ResearchActivity;
import model.ResearchProject;
import model.Task;
import model.TaskStatus;
import model.User;
import model.VerificationStatus;
import storage.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Generates smart, deduplicated reminders for overdue/upcoming tasks, approaching milestones,
 * pending result verifications, low-stock/expiring lab resources, and budget alerts.
 */
public class NotificationService {
    private final DataStore store;
    private final ProjectService projects;
    private final TaskService tasks;

    public NotificationService(DataStore store, ProjectService projects, TaskService tasks) {
        this.store = store;
        this.projects = projects;
        this.tasks = tasks;
    }

    public List<NotificationItem> syncAndListForUser(User user) {
        List<NotificationItem> all = store.getState().getNotifications();
        Set<String> existingKeys = new HashSet<>();
        for (NotificationItem n : all) {
            if (user.getId().equals(n.getRecipientUserId())) {
                existingKeys.add(n.getDedupeKey());
            }
        }

        boolean changed = false;
        LocalDate today = LocalDate.now();
        List<ResearchProject> accessible = projects.getAccessibleProjects(user);

        for (Task t : tasks.listAccessibleTasks(user)) {
            if (t.getStatus() == TaskStatus.COMPLETED) continue;
            boolean relevant = user.getId().equals(t.getAssigneeId())
                    || user.getPermissions().canManageProjects()
                    || user.getPermissions().canVerifyResearch();
            if (!relevant) continue;

            if (t.getEffectiveStatus() == TaskStatus.OVERDUE) {
                changed |= addIfNew(all, existingKeys, user.getId(), "task-overdue-" + t.getId(),
                        NotificationType.TASK_OVERDUE, "Overdue Task",
                        "'" + t.getTitle() + "' was due on " + t.getDeadline() + ".", t.getProjectId());
            } else if (t.getDeadline() != null && !t.getDeadline().isAfter(today.plusDays(3))) {
                changed |= addIfNew(all, existingKeys, user.getId(), "task-due-" + t.getId(),
                        NotificationType.DEADLINE_UPCOMING, "Upcoming Deadline",
                        "'" + t.getTitle() + "' is due on " + t.getDeadline() + ".", t.getProjectId());
            }
        }

        for (ResearchProject p : accessible) {
            ProjectMetrics m = projects.computeMetrics(p.getId());
            if (m.getTotalApprovedSpend() > p.getBudget() && p.getBudget() >= 0 && m.getTotalApprovedSpend() > 0) {
                changed |= addIfNew(all, existingKeys, user.getId(), "budget-over-" + p.getId(),
                        NotificationType.OVER_BUDGET, "Over Budget Alert",
                        p.getCode() + " approved spending exceeds its allocated budget.", p.getId());
            } else if (m.getBudgetUtilizationPct() >= 80 && p.getBudget() > 0) {
                changed |= addIfNew(all, existingKeys, user.getId(), "budget-80-" + p.getId(),
                        NotificationType.BUDGET_THRESHOLD, "Budget Threshold Reached",
                        p.getCode() + " has utilized " + m.getBudgetUtilizationPct() + "% of its budget.", p.getId());
            }
        }

        if (user.getPermissions().canVerifyResearch()) {
            Set<String> allowedIds = projects.getAccessibleProjectIds(user);
            for (ResearchActivity a : store.getState().getActivities()) {
                if (!allowedIds.contains(a.getProjectId())) continue;
                if (a.getResult() != null && a.getResult().getVerificationStatus() == VerificationStatus.PENDING_REVIEW) {
                    changed |= addIfNew(all, existingKeys, user.getId(), "verify-" + a.getId(),
                            NotificationType.RESULT_VERIFICATION, "Result Awaiting Verification",
                            "'" + a.getTitle() + "' is ready for Supervisor review.", a.getProjectId());
                }
            }
        }

        Set<String> allowedIds = projects.getAccessibleProjectIds(user);
        for (Milestone ms : store.getState().getMilestones()) {
            if (!allowedIds.contains(ms.getProjectId()) || ms.isCompleted()) continue;
            if (ms.getTargetDate() != null && !ms.getTargetDate().isAfter(today.plusDays(7))) {
                changed |= addIfNew(all, existingKeys, user.getId(), "ms-" + ms.getId(),
                        NotificationType.MILESTONE_APPROACHING,
                        ms.isMissed() ? "Missed Milestone" : "Approaching Milestone",
                        "'" + ms.getTitle() + "' target date is " + ms.getTargetDate() + ".", ms.getProjectId());
            }
        }

        for (LabResource r : store.getState().getResources()) {
            if (r.getProjectId() != null && !r.getProjectId().isEmpty() && !allowedIds.contains(r.getProjectId())) continue;
            if (r.isLowStock()) {
                changed |= addIfNew(all, existingKeys, user.getId(), "res-low-" + r.getId(),
                        NotificationType.LOW_RESOURCE, "Low Resource Stock",
                        r.getName() + " is at " + r.getAvailableQuantity() + " " + r.getUnit()
                                + " (min " + r.getMinimumQuantity() + ").", r.getProjectId());
            }
            if (r.isExpired() || r.isExpiringSoon()) {
                changed |= addIfNew(all, existingKeys, user.getId(), "res-exp-" + r.getId(),
                        NotificationType.RESOURCE_EXPIRING,
                        r.isExpired() ? "Expired Lab Resource" : "Resource Expiring Soon",
                        r.getName() + " expiration date: " + r.getExpirationDate() + ".", r.getProjectId());
            }
        }

        if (changed) store.save();

        List<NotificationItem> mine = new ArrayList<>();
        for (NotificationItem n : all) {
            if (user.getId().equals(n.getRecipientUserId()) && !n.isDismissed()) {
                mine.add(n);
            }
        }
        mine.sort(Comparator.comparing(NotificationItem::getCreatedAt).reversed());
        return mine;
    }

    private boolean addIfNew(
            List<NotificationItem> all,
            Set<String> existingKeys,
            String userId,
            String key,
            NotificationType type,
            String title,
            String message,
            String projectId) {
        if (existingKeys.contains(key)) return false;
        String id = "ntf-" + UUID.randomUUID().toString().substring(0, 8);
        all.add(new NotificationItem(id, userId, key, type, title, message, projectId));
        existingKeys.add(key);
        return true;
    }

    public void markRead(User user, String notificationId) {
        for (NotificationItem n : store.getState().getNotifications()) {
            if (n.getId().equals(notificationId) && user.getId().equals(n.getRecipientUserId())) {
                n.setRead(true);
                store.save();
                return;
            }
        }
    }

    public void markAllRead(User user) {
        for (NotificationItem n : store.getState().getNotifications()) {
            if (user.getId().equals(n.getRecipientUserId())) {
                n.setRead(true);
            }
        }
        store.save();
    }

    public void dismiss(User user, String notificationId) {
        for (NotificationItem n : store.getState().getNotifications()) {
            if (n.getId().equals(notificationId) && user.getId().equals(n.getRecipientUserId())) {
                n.setDismissed(true);
                store.save();
                return;
            }
        }
    }
}
