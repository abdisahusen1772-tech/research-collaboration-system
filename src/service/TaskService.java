package service;

import model.ResearchProject;
import model.Task;
import model.TaskPriority;
import model.TaskStatus;
import model.TeamWorkloadRow;
import model.User;
import storage.AppException;
import storage.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Handles task CRUD, overdue detection, prerequisite dependency validation,
 * circular dependency prevention (DFS), blocked-task checks, and team workload metrics.
 */
public class TaskService {
    private final DataStore store;
    private final ProjectService projects;
    private final HistoryService history;

    public TaskService(DataStore store, ProjectService projects, HistoryService history) {
        this.store = store;
        this.projects = projects;
        this.history = history;
    }

    public List<Task> listAccessibleTasks(User user) {
        Set<String> allowed = projects.getAccessibleProjectIds(user);
        List<Task> result = new ArrayList<>();
        for (Task t : store.getState().getTasks()) {
            if (allowed.contains(t.getProjectId())) {
                result.add(t);
            }
        }
        return result;
    }

    public Task findById(String taskId) {
        for (Task t : store.getState().getTasks()) {
            if (t.getId().equals(taskId)) return t;
        }
        return null;
    }

    public boolean isTaskBlocked(Task task) {
        if (task == null || task.getPrerequisiteTaskIds().isEmpty()) return false;
        for (String prereqId : task.getPrerequisiteTaskIds()) {
            Task prereq = findById(prereqId);
            if (prereq != null && prereq.getStatus() != TaskStatus.COMPLETED) {
                return true;
            }
        }
        return false;
    }

    public List<String> getIncompletePrerequisiteTitles(Task task) {
        List<String> titles = new ArrayList<>();
        for (String prereqId : task.getPrerequisiteTaskIds()) {
            Task prereq = findById(prereqId);
            if (prereq != null && prereq.getStatus() != TaskStatus.COMPLETED) {
                titles.add(prereq.getTitle());
            }
        }
        return titles;
    }

    public Task createTask(
            User actor,
            String projectId,
            String title,
            String description,
            String assigneeId,
            LocalDate deadline,
            TaskPriority priority,
            List<String> prerequisiteIds) {
        store.refresh();
        if (!actor.getPermissions().canAssignTasks()) {
            throw new AppException("Only Project Leaders are authorized to create and assign tasks.");
        }
        ResearchProject project = projects.assertAccess(actor, projectId);
        projects.assertWritable(project);

        String cleanTitle = title == null ? "" : title.trim();
        if (cleanTitle.length() < 2) throw new AppException("Task title is required.");
        if (deadline == null) throw new AppException("Valid task deadline is required.");

        String id = "tsk-" + UUID.randomUUID().toString().substring(0, 8);
        Task task = new Task(id, projectId, cleanTitle, description, assigneeId, deadline, priority);

        if (prerequisiteIds != null && !prerequisiteIds.isEmpty()) {
            validateDependencies(id, projectId, prerequisiteIds);
            task.getPrerequisiteTaskIds().addAll(dedupe(prerequisiteIds));
        }

        store.getState().getTasks().add(task);
        history.record(projectId, actor.getId(), "TASK_CREATED", "Task Created",
                "Created task '" + cleanTitle + "' (due " + deadline + ").");
        store.save();
        return task;
    }

    public Task updateTask(
            User actor,
            String taskId,
            String title,
            String description,
            String assigneeId,
            LocalDate deadline,
            TaskPriority priority,
            TaskStatus newStatus,
            List<String> prerequisiteIds) {
        store.refresh();
        Task task = findById(taskId);
        if (task == null) throw new AppException("Task not found.");
        ResearchProject project = projects.assertAccess(actor, task.getProjectId());
        projects.assertWritable(project);

        boolean canFullEdit = actor.getPermissions().canAssignTasks();
        boolean isAssignee = task.getAssigneeId() != null && task.getAssigneeId().equals(actor.getId());
        if (!canFullEdit && !(actor.getPermissions().canUpdateTaskProgress() && isAssignee)) {
            throw new AppException("You do not have permission to update this task.");
        }

        if (canFullEdit) {
            if (title != null && !title.trim().isEmpty()) task.setTitle(title.trim());
            if (description != null) task.setDescription(description);
            if (assigneeId != null) task.setAssigneeId(assigneeId);
            if (deadline != null) task.setDeadline(deadline);
            if (priority != null) task.setPriority(priority);
            if (prerequisiteIds != null) {
                validateDependencies(taskId, task.getProjectId(), prerequisiteIds);
                task.getPrerequisiteTaskIds().clear();
                task.getPrerequisiteTaskIds().addAll(dedupe(prerequisiteIds));
            }
        }

        if (newStatus != null && newStatus != task.getStatus()) {
            if ((newStatus == TaskStatus.IN_PROGRESS || newStatus == TaskStatus.COMPLETED) && isTaskBlocked(task)) {
                throw new AppException("Task is blocked by incomplete prerequisite(s): "
                        + String.join(", ", getIncompletePrerequisiteTitles(task)));
            }
            TaskStatus normalized = (newStatus == TaskStatus.OVERDUE) ? TaskStatus.PENDING : newStatus;
            TaskStatus oldStatus = task.getStatus();
            task.setStatus(normalized);
            history.record(project.getId(), actor.getId(), "TASK_STATUS_CHANGED", "Task Status Updated",
                    "'" + task.getTitle() + "' moved from " + oldStatus.getDisplayName()
                            + " to " + normalized.getDisplayName() + ".");
        } else {
            history.record(project.getId(), actor.getId(), "TASK_UPDATED", "Task Updated",
                    "Updated details for '" + task.getTitle() + "'.");
        }

        store.save();
        return task;
    }

    public void deleteTask(User actor, String taskId) {
        store.refresh();
        if (!actor.getPermissions().canAssignTasks()) {
            throw new AppException("Only Project Leaders are authorized to delete tasks.");
        }
        Task task = findById(taskId);
        if (task == null) throw new AppException("Task not found.");
        ResearchProject project = projects.assertAccess(actor, task.getProjectId());
        projects.assertWritable(project);

        store.getState().getTasks().remove(task);
        for (Task other : store.getState().getTasks()) {
            other.getPrerequisiteTaskIds().remove(taskId);
        }
        history.record(project.getId(), actor.getId(), "TASK_DELETED", "Task Deleted",
                "Deleted task '" + task.getTitle() + "'.");
        store.save();
    }

    private List<String> dedupe(List<String> ids) {
        List<String> clean = new ArrayList<>();
        for (String id : ids) {
            if (id != null && !id.isEmpty() && !clean.contains(id)) clean.add(id);
        }
        return clean;
    }

    /**
     * Validates that prerequisites belong to the same project, are not self-references,
     * and do not introduce circular dependency cycles (detected using DFS).
     */
    private void validateDependencies(String taskId, String projectId, List<String> proposedPrereqs) {
        for (String prereqId : proposedPrereqs) {
            if (taskId.equals(prereqId)) {
                throw new AppException("A task cannot depend on itself.");
            }
            Task prereq = findById(prereqId);
            if (prereq == null || !projectId.equals(prereq.getProjectId())) {
                throw new AppException("All prerequisite tasks must belong to the same research project.");
            }
        }

        Map<String, List<String>> graph = new HashMap<>();
        for (Task t : store.getState().getTasks()) {
            if (!projectId.equals(t.getProjectId())) continue;
            graph.put(t.getId(), new ArrayList<>(t.getPrerequisiteTaskIds()));
        }
        graph.put(taskId, new ArrayList<>(dedupe(proposedPrereqs)));

        for (String prereqId : proposedPrereqs) {
            Set<String> visited = new HashSet<>();
            if (canReach(graph, prereqId, taskId, visited)) {
                throw new AppException("Circular task dependency detected. Please choose prerequisites that do not loop back.");
            }
        }
    }

    private boolean canReach(Map<String, List<String>> graph, String current, String target, Set<String> visited) {
        if (current.equals(target)) return true;
        if (!visited.add(current)) return false;
        List<String> next = graph.get(current);
        if (next == null) return false;
        for (String dep : next) {
            if (canReach(graph, dep, target, visited)) return true;
        }
        return false;
    }

    public List<TeamWorkloadRow> getTeamWorkload(User actor) {
        if (!actor.getPermissions().canViewTeamWorkload()) {
            return new ArrayList<>();
        }
        List<Task> accessible = listAccessibleTasks(actor);
        List<TeamWorkloadRow> rows = new ArrayList<>();
        for (User u : store.getState().getUsers()) {
            int assigned = 0, completed = 0, inProgress = 0, pending = 0, overdue = 0;
            for (Task t : accessible) {
                if (!u.getId().equals(t.getAssigneeId())) continue;
                assigned++;
                TaskStatus eff = t.getEffectiveStatus();
                if (eff == TaskStatus.COMPLETED) completed++;
                else if (eff == TaskStatus.OVERDUE) overdue++;
                else if (eff == TaskStatus.IN_PROGRESS) inProgress++;
                else pending++;
            }
            if (assigned > 0 || u.getRole() != model.Role.SUPERVISOR) {
                rows.add(new TeamWorkloadRow(
                        u.getId(), u.getFullName(), u.getRole(), u.getDepartment(),
                        assigned, completed, inProgress, pending, overdue));
            }
        }
        return rows;
    }
}
