package service;

import model.CalendarEvent;
import model.Milestone;
import model.ResearchActivity;
import model.ResearchProject;
import model.Task;
import model.TaskStatus;
import model.User;
import storage.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * Aggregates project start/end dates, task deadlines, overdue tasks, milestones,
 * and research activity dates into LocalDate calendar events.
 */
public class CalendarService {
    private final DataStore store;
    private final ProjectService projects;
    private final TaskService tasks;

    public CalendarService(DataStore store, ProjectService projects, TaskService tasks) {
        this.store = store;
        this.projects = projects;
        this.tasks = tasks;
    }

    public List<CalendarEvent> getEvents(User user, String projectIdFilter) {
        List<ResearchProject> accessible = projects.getAccessibleProjects(user);
        Map<String, ResearchProject> projMap = new HashMap<>();
        for (ResearchProject p : accessible) {
            projMap.put(p.getId(), p);
        }

        List<CalendarEvent> events = new ArrayList<>();
        for (ResearchProject p : accessible) {
            if (projectIdFilter != null && !projectIdFilter.isEmpty() && !projectIdFilter.equals(p.getId())) continue;
            if (p.getStartDate() != null) {
                events.add(new CalendarEvent(p.getStartDate(), "Project Start",
                        "Start: " + p.getName(), p.getId(), p.getCode(), p.getDescription(), "PROJECTS", false));
            }
            if (p.getEndDate() != null) {
                events.add(new CalendarEvent(p.getEndDate(), "Project End",
                        "End: " + p.getName(), p.getId(), p.getCode(), p.getDescription(), "PROJECTS", false));
            }
        }

        for (Task t : tasks.listAccessibleTasks(user)) {
            if (projectIdFilter != null && !projectIdFilter.isEmpty() && !projectIdFilter.equals(t.getProjectId())) continue;
            ResearchProject p = projMap.get(t.getProjectId());
            if (t.getDeadline() != null) {
                boolean overdue = t.getEffectiveStatus() == TaskStatus.OVERDUE;
                events.add(new CalendarEvent(t.getDeadline(),
                        overdue ? "Overdue Task" : "Task Deadline",
                        t.getTitle(), t.getProjectId(), p == null ? "" : p.getCode(),
                        "Status: " + t.getEffectiveStatus().getDisplayName() + " | Priority: " + t.getPriority().getDisplayName(),
                        "TASKS", overdue));
            }
        }

        for (Milestone m : store.getState().getMilestones()) {
            ResearchProject p = projMap.get(m.getProjectId());
            if (p == null) continue;
            if (projectIdFilter != null && !projectIdFilter.isEmpty() && !projectIdFilter.equals(m.getProjectId())) continue;
            if (m.getTargetDate() != null) {
                events.add(new CalendarEvent(m.getTargetDate(),
                        m.isMissed() ? "Missed Milestone" : "Milestone",
                        m.getTitle(), m.getProjectId(), p.getCode(),
                        (m.isCompleted() ? "Completed" : "Pending") + " - " + m.getDescription(),
                        "MILESTONES", m.isMissed()));
            }
        }

        for (ResearchActivity a : store.getState().getActivities()) {
            ResearchProject p = projMap.get(a.getProjectId());
            if (p == null) continue;
            if (projectIdFilter != null && !projectIdFilter.isEmpty() && !projectIdFilter.equals(a.getProjectId())) continue;
            LocalDate d = a.getDate();
            if (d != null) {
                events.add(new CalendarEvent(d, "Research Activity",
                        a.getTitle(), a.getProjectId(), p.getCode(), a.getMethodology(), "RESEARCH", false));
            }
        }

        events.sort(Comparator.comparing(CalendarEvent::getDate));
        return events;
    }
}
