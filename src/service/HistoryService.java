package service;

import model.ProjectHistoryEntry;
import storage.DataStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Records and queries the chronological audit history of all project actions.
 */
public class HistoryService {
    private final DataStore store;

    public HistoryService(DataStore store) {
        this.store = store;
    }

    public ProjectHistoryEntry record(String projectId, String actorId, String actionType, String title, String details) {
        String id = "hist-" + UUID.randomUUID().toString().substring(0, 8);
        ProjectHistoryEntry entry = new ProjectHistoryEntry(id, projectId, actorId, actionType, title, details);
        store.getState().getHistory().add(0, entry);
        return entry;
    }

    public List<ProjectHistoryEntry> listForProjects(Set<String> accessibleProjectIds, String projectIdFilter) {
        List<ProjectHistoryEntry> result = new ArrayList<>();
        for (ProjectHistoryEntry entry : store.getState().getHistory()) {
            if (!accessibleProjectIds.contains(entry.getProjectId())) continue;
            if (projectIdFilter != null && !projectIdFilter.isEmpty() && !projectIdFilter.equals(entry.getProjectId())) {
                continue;
            }
            result.add(entry);
        }
        result.sort(Comparator.comparing(ProjectHistoryEntry::getTimestamp).reversed());
        return result;
    }
}
