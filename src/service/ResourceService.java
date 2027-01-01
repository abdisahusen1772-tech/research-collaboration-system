package service;

import model.LabResource;
import model.ResearchProject;
import model.ResourceCategory;
import model.User;
import storage.AppException;
import storage.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Simple laboratory resource and inventory tracking service with low-stock and expiration checks.
 */
public class ResourceService {
    private final DataStore store;
    private final ProjectService projects;

    public ResourceService(DataStore store, ProjectService projects) {
        this.store = store;
        this.projects = projects;
    }

    public List<LabResource> listAccessibleResources(User user) {
        Set<String> allowed = projects.getAccessibleProjectIds(user);
        List<LabResource> list = new ArrayList<>();
        for (LabResource r : store.getState().getResources()) {
            if (r.getProjectId() == null || r.getProjectId().isEmpty() || allowed.contains(r.getProjectId())) {
                list.add(r);
            }
        }
        return list;
    }

    public LabResource addResource(
            User actor,
            String projectId,
            String name,
            String description,
            ResourceCategory category,
            double quantity,
            String unit,
            double minQuantity,
            LocalDate expirationDate) {
        store.refresh();
        if (!actor.getPermissions().canManageResources()) {
            throw new AppException("Only Project Leaders and Researchers can manage lab resources.");
        }
        if (projectId != null && !projectId.isEmpty()) {
            ResearchProject project = projects.assertAccess(actor, projectId);
            projects.assertWritable(project);
        }
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.length() < 2) throw new AppException("Resource name is required.");
        if (Double.isNaN(quantity) || quantity < 0) throw new AppException("Available quantity must be non-negative.");
        if (Double.isNaN(minQuantity) || minQuantity < 0) throw new AppException("Minimum threshold must be non-negative.");

        String id = "res-" + UUID.randomUUID().toString().substring(0, 8);
        LabResource r = new LabResource(id, projectId, cleanName, description, category, quantity, unit, minQuantity, expirationDate);
        store.getState().getResources().add(r);
        store.save();
        return r;
    }

    public void adjustQuantity(User actor, String resourceId, double newQuantity) {
        if (!actor.getPermissions().canManageResources()) {
            throw new AppException("You do not have permission to adjust resource quantities.");
        }
        if (Double.isNaN(newQuantity) || newQuantity < 0) {
            throw new AppException("Quantity cannot be negative.");
        }
        LabResource found = findById(resourceId);
        if (found == null) throw new AppException("Resource not found.");
        found.setAvailableQuantity(newQuantity);
        store.save();
    }

    public void deleteResource(User actor, String resourceId) {
        store.refresh();
        if (!actor.getPermissions().canManageResources()) {
            throw new AppException("You do not have permission to delete resources.");
        }
        LabResource found = findById(resourceId);
        if (found == null) throw new AppException("Resource not found.");
        store.getState().getResources().remove(found);
        store.save();
    }

    private LabResource findById(String id) {
        for (LabResource r : store.getState().getResources()) {
            if (r.getId().equals(id)) return r;
        }
        return null;
    }
}
