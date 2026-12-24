package service;

import model.Comment;
import model.Document;
import model.Milestone;
import model.ResearchActivity;
import model.ResearchProject;
import model.SearchResultItem;
import model.Task;
import model.User;
import storage.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Centralized permission-filtered global search across projects, team members,
 * tasks, research activities, results, documents, milestones, and comments.
 */
public class SearchService {
    private final DataStore store;
    private final ProjectService projects;

    public SearchService(DataStore store, ProjectService projects) {
        this.store = store;
        this.projects = projects;
    }

    public List<SearchResultItem> search(User user, String query, String entityTypeFilter, String projectIdFilter) {
        String q = query == null ? "" : query.trim().toLowerCase();
        String typeFilter = entityTypeFilter == null ? "ALL" : entityTypeFilter;

        List<ResearchProject> accessible = projects.getAccessibleProjects(user);
        Map<String, ResearchProject> projMap = new HashMap<>();
        for (ResearchProject p : accessible) projMap.put(p.getId(), p);

        List<SearchResultItem> results = new ArrayList<>();

        if (matchesType(typeFilter, "Project")) {
            for (ResearchProject p : accessible) {
                if (!matchesProject(projectIdFilter, p.getId())) continue;
                String hay = (p.getCode() + " " + p.getName() + " " + p.getDescription() + " " + p.getStatus()).toLowerCase();
                if (q.isEmpty() || hay.contains(q)) {
                    results.add(new SearchResultItem("Project", p.getId(), p.getName(), p.getCode(),
                            p.getStatus().getDisplayName(), "Research Project", p.getStartDate(),
                            p.getDescription(), "PROJECTS"));
                }
            }
        }

        if (matchesType(typeFilter, "Member") && (projectIdFilter == null || projectIdFilter.isEmpty())) {
            for (User u : store.getState().getUsers()) {
                String hay = (u.getFullName() + " " + u.getUsername() + " " + u.getEmail() + " " + u.getDepartment() + " " + u.getRole()).toLowerCase();
                if (q.isEmpty() || hay.contains(q)) {
                    results.add(new SearchResultItem("Member", u.getId(), u.getFullName(), "—",
                            u.getRole().getDisplayName(), u.getDepartment(),
                            u.getCreatedAt().toLocalDate(), "@" + u.getUsername() + " " + u.getEmail(), "TEAM"));
                }
            }
        }

        if (matchesType(typeFilter, "Task")) {
            for (Task t : store.getState().getTasks()) {
                ResearchProject p = projMap.get(t.getProjectId());
                if (p == null || !matchesProject(projectIdFilter, t.getProjectId())) continue;
                String hay = (t.getTitle() + " " + t.getDescription() + " " + t.getEffectiveStatus() + " " + t.getPriority()).toLowerCase();
                if (q.isEmpty() || hay.contains(q)) {
                    results.add(new SearchResultItem("Task", t.getId(), t.getTitle(), p.getCode(),
                            t.getEffectiveStatus().getDisplayName(), t.getPriority().getDisplayName(),
                            t.getDeadline(), t.getDescription(), "TASKS"));
                }
            }
        }

        if (matchesType(typeFilter, "Activity")) {
            for (ResearchActivity a : store.getState().getActivities()) {
                ResearchProject p = projMap.get(a.getProjectId());
                if (p == null || !matchesProject(projectIdFilter, a.getProjectId())) continue;
                String resText = a.getResult() == null ? "" : a.getResult().getSummary();
                String statusText = a.getResult() == null ? "No Result" : a.getResult().getVerificationStatus().getDisplayName();
                String hay = (a.getTitle() + " " + a.getDescription() + " " + a.getMethodology() + " " + a.getObservations() + " " + resText).toLowerCase();
                if (q.isEmpty() || hay.contains(q)) {
                    results.add(new SearchResultItem("Activity", a.getId(), a.getTitle(), p.getCode(),
                            statusText, "Research Activity", a.getDate(),
                            resText.isEmpty() ? a.getMethodology() : resText, "RESEARCH"));
                }
            }
        }

        if (matchesType(typeFilter, "Document")) {
            for (Document d : store.getState().getDocuments()) {
                ResearchProject p = projMap.get(d.getProjectId());
                if (p == null || !matchesProject(projectIdFilter, d.getProjectId())) continue;
                String hay = (d.getTitle() + " " + d.getDescription() + " " + d.getCategory()).toLowerCase();
                if (q.isEmpty() || hay.contains(q)) {
                    results.add(new SearchResultItem("Document", d.getId(), d.getTitle(), p.getCode(),
                            "v" + d.getCurrentVersionNumber(), d.getCategory().getDisplayName(),
                            d.getUpdatedAt().toLocalDate(), d.getDescription(), "DOCUMENTS"));
                }
            }
        }

        if (matchesType(typeFilter, "Milestone")) {
            for (Milestone m : store.getState().getMilestones()) {
                ResearchProject p = projMap.get(m.getProjectId());
                if (p == null || !matchesProject(projectIdFilter, m.getProjectId())) continue;
                String hay = (m.getTitle() + " " + m.getDescription()).toLowerCase();
                if (q.isEmpty() || hay.contains(q)) {
                    results.add(new SearchResultItem("Milestone", m.getId(), m.getTitle(), p.getCode(),
                            m.isCompleted() ? "Completed" : (m.isMissed() ? "Missed" : "Pending"),
                            "Milestone", m.getTargetDate(), m.getDescription(), "MILESTONES"));
                }
            }
        }

        if (matchesType(typeFilter, "Comment")) {
            for (Comment c : store.getState().getComments()) {
                ResearchProject p = projMap.get(c.getProjectId());
                if (p == null || !matchesProject(projectIdFilter, c.getProjectId())) continue;
                String hay = (c.getMessage() + " " + c.getTargetType()).toLowerCase();
                if (q.isEmpty() || hay.contains(q)) {
                    results.add(new SearchResultItem("Comment", c.getId(),
                            "Comment on " + c.getTargetType().getDisplayName(), p.getCode(),
                            "Discussion", c.getTargetType().getDisplayName(),
                            c.getCreatedAt().toLocalDate(), c.getMessage(),
                            c.getTargetType() == model.CommentTargetType.TASK ? "TASKS"
                                    : (c.getTargetType() == model.CommentTargetType.ACTIVITY ? "RESEARCH" : "PROJECTS")));
                }
            }
        }

        results.sort(Comparator.comparing(
                (SearchResultItem r) -> r.getDate() == null ? LocalDate.MIN : r.getDate(),
                Comparator.reverseOrder()));
        return results;
    }

    private boolean matchesType(String filter, String entityType) {
        return filter.equals("ALL") || filter.equalsIgnoreCase(entityType);
    }

    private boolean matchesProject(String filter, String projectId) {
        return filter == null || filter.isEmpty() || filter.equals(projectId);
    }
}
