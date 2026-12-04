package com.sit.rct.service;

import com.sit.rct.model.Task;
import com.sit.rct.model.TaskPriority;
import com.sit.rct.model.TaskStatus;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class TaskService {
    private final List<Task> tasks;

    private static final Comparator<Task> PRIORITY_COMPARATOR = Comparator
            .comparingInt((Task t) -> t.getPriority().getRank())
            .thenComparing(Task::getDeadline, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Task::getTitle, String.CASE_INSENSITIVE_ORDER);

    public TaskService() {
        this.tasks = new ArrayList<>();
        seedSampleTasks();
    }

    // Use this constructor if DataStore holds the shared List<Task>
    public TaskService(List<Task> sharedTasks) {
        this.tasks = sharedTasks;
    }

    private void seedSampleTasks() {
        addTask(new Task("Validate sgRNA Primer Annealing Temperatures", "Feruza Wase Muche",
                LocalDate.of(2026, 11, 12), TaskPriority.HIGH, TaskStatus.IN_PROGRESS));
        addTask(new Task("Quantify PEG-6000 Osmotic Germination Rates", "Melikte Yohannes Hagos",
                LocalDate.of(2026, 11, 18), TaskPriority.HIGH, TaskStatus.TODO));
        addTask(new Task("Reconcile Q4 Taq Polymerase & Buffer Receipts", "Namrud Elias Mate",
                LocalDate.of(2026, 11, 20), TaskPriority.MEDIUM, TaskStatus.IN_PROGRESS));
        addTask(new Task("Compile Sequence Alignment Quality Report", "Ruhama Tesfaye Mershaw",
                LocalDate.of(2026, 11, 25), TaskPriority.MEDIUM, TaskStatus.TODO));
    }

    public void addTask(Task task) {
        tasks.add(task);
    }

    public void updateStatus(String taskId, TaskStatus newStatus) {
        for (Task task : tasks) {
            if (task.getId().equals(taskId)) {
                task.setStatus(newStatus);
                break;
            }
        }
    }

    public List<Task> getPrioritizedTasks() {
        PriorityQueue<Task> pq = new PriorityQueue<>(PRIORITY_COMPARATOR);
        pq.addAll(tasks);

        List<Task> sorted = new ArrayList<>();
        while (!pq.isEmpty()) {
            sorted.add(pq.poll());
        }
        return sorted;
    }

    public List<Task> filterByAssignee(String assignee) {
        List<Task> prioritized = getPrioritizedTasks();
        if (assignee == null || assignee.equalsIgnoreCase("All Assignees")) {
            return prioritized;
        }
        return prioritized.stream()
                .filter(t -> t.getAssignee().equalsIgnoreCase(assignee))
                .collect(Collectors.toList());
    }

    public List<Task> getOverdueTasks() {
        return getPrioritizedTasks().stream()
                .filter(Task::isOverdue)
                .collect(Collectors.toList());
    }

    public List<String> getAssignees() {
        return tasks.stream()
                .map(Task::getAssignee)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }
}