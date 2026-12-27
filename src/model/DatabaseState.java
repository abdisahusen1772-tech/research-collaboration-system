package model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Root serializable container saved to disk via Java Serialization (data/rcpms.ser).
 * Starts completely empty — no default accounts or sample data are preloaded.
 */
public class DatabaseState implements Serializable {
    private static final long serialVersionUID = 1L;

    private final List<User> users = new ArrayList<>();
    private final List<ResearchProject> projects = new ArrayList<>();
    private final List<Task> tasks = new ArrayList<>();
    private final List<ResearchTemplate> templates = new ArrayList<>();
    private final List<ResearchActivity> activities = new ArrayList<>();
    private final List<Document> documents = new ArrayList<>();
    private final List<Expense> expenses = new ArrayList<>();
    private final List<Milestone> milestones = new ArrayList<>();
    private final List<Comment> comments = new ArrayList<>();
    private final List<LabResource> resources = new ArrayList<>();
    private final List<NotificationItem> notifications = new ArrayList<>();
    private final List<ProjectHistoryEntry> history = new ArrayList<>();
    private String defaultCurrency;

    public List<User> getUsers() { return users; }
    public List<ResearchProject> getProjects() { return projects; }
    public List<Task> getTasks() { return tasks; }
    public List<ResearchTemplate> getTemplates() { return templates; }
    public List<ResearchActivity> getActivities() { return activities; }
    public List<Document> getDocuments() { return documents; }
    public List<Expense> getExpenses() { return expenses; }
    public List<Milestone> getMilestones() { return milestones; }
    public List<Comment> getComments() { return comments; }
    public List<LabResource> getResources() { return resources; }
    public List<NotificationItem> getNotifications() { return notifications; }
    public List<ProjectHistoryEntry> getHistory() { return history; }

    public String getDefaultCurrency() {
        return "ETB".equalsIgnoreCase(defaultCurrency) ? "ETB" : "USD";
    }

    public void setDefaultCurrency(String defaultCurrency) {
        this.defaultCurrency = "ETB".equalsIgnoreCase(defaultCurrency) ? "ETB" : "USD";
    }
}
