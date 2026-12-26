package service;

import storage.DataStore;

/**
 * Simple dependency container wiring all services to a shared DataStore.
 * Passed to Swing panels so UI components call services instead of containing business logic.
 */
public class ServiceRegistry {
    public final DataStore store;
    public final AuthService auth;
    public final HistoryService history;
    public final ProjectService projects;
    public final TaskService tasks;
    public final ResearchService research;
    public final DocumentService documents;
    public final BudgetService budget;
    public final MilestoneService milestones;
    public final CommentService comments;
    public final ResourceService resources;
    public final CalendarService calendar;
    public final SearchService search;
    public final NotificationService notifications;
    public final ReportService reports;

    public ServiceRegistry(DataStore store) {
        this.store = store;
        this.auth = new AuthService(store);
        this.history = new HistoryService(store);
        this.projects = new ProjectService(store, history);
        this.tasks = new TaskService(store, projects, history);
        this.research = new ResearchService(store, projects, history);
        this.documents = new DocumentService(store, projects, history);
        this.budget = new BudgetService(store, projects, history);
        this.milestones = new MilestoneService(store, projects, history);
        this.comments = new CommentService(store, projects, history);
        this.resources = new ResourceService(store, projects);
        this.calendar = new CalendarService(store, projects, tasks);
        this.search = new SearchService(store, projects);
        this.notifications = new NotificationService(store, projects, tasks);
        this.reports = new ReportService(store, auth, projects, tasks);
    }
}
