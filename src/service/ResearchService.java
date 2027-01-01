package service;

import model.QuantitativeMeasurement;
import model.ResearchActivity;
import model.ResearchProject;
import model.ResearchResult;
import model.ResearchTemplate;
import model.User;
import model.VerificationStatus;
import storage.AppException;
import storage.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Manages reusable research protocol templates, documented research activities,
 * quantitative measurements, and Supervisor-only result verification.
 */
public class ResearchService {
    private final DataStore store;
    private final ProjectService projects;
    private final HistoryService history;

    public ResearchService(DataStore store, ProjectService projects, HistoryService history) {
        this.store = store;
        this.projects = projects;
        this.history = history;
    }

    public List<ResearchTemplate> listTemplates() {
        return new ArrayList<>(store.getState().getTemplates());
    }

    public ResearchTemplate createTemplate(
            User actor,
            String name,
            String category,
            String description,
            String objective,
            String researchQuestion,
            String methodology,
            String materials,
            String procedure,
            String observationsGuide,
            String resultsGuide,
            String conclusionGuide) {
        store.refresh();
        if (!actor.getPermissions().canSubmitResearch()) {
            throw new AppException("Only Project Leaders and Researchers can create research templates.");
        }
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.length() < 2) throw new AppException("Template name is required.");

        String id = "tpl-" + UUID.randomUUID().toString().substring(0, 8);
        ResearchTemplate template = new ResearchTemplate(
                id, cleanName, category, description, objective, researchQuestion,
                methodology, materials, procedure, observationsGuide, resultsGuide,
                conclusionGuide, actor.getId());
        store.getState().getTemplates().add(template);
        store.save();
        return template;
    }

    public void deleteTemplate(User actor, String templateId) {
        store.refresh();
        if (!actor.getPermissions().canManageProjects()) {
            throw new AppException("Only Project Leaders can delete protocol templates.");
        }
        store.getState().getTemplates().removeIf(t -> t.getId().equals(templateId));
        store.save();
    }

    public List<ResearchActivity> listAccessibleActivities(User user) {
        Set<String> allowed = projects.getAccessibleProjectIds(user);
        List<ResearchActivity> list = new ArrayList<>();
        for (ResearchActivity a : store.getState().getActivities()) {
            if (allowed.contains(a.getProjectId())) list.add(a);
        }
        return list;
    }

    public ResearchActivity findById(String activityId) {
        for (ResearchActivity a : store.getState().getActivities()) {
            if (a.getId().equals(activityId)) return a;
        }
        return null;
    }

    public ResearchActivity createActivity(
            User actor,
            String projectId,
            String templateId,
            String title,
            String description,
            String methodology,
            String observations,
            LocalDate date,
            String resultSummary,
            List<QuantitativeMeasurement> measurements) {
        store.refresh();
        if (!actor.getPermissions().canSubmitResearch()) {
            throw new AppException("Only Researchers and Project Leaders can record research activities.");
        }
        ResearchProject project = projects.assertAccess(actor, projectId);
        projects.assertWritable(project);

        String cleanTitle = title == null ? "" : title.trim();
        if (cleanTitle.length() < 2) throw new AppException("Activity title is required.");
        if (date == null) throw new AppException("Activity date is required.");

        String id = "act-" + UUID.randomUUID().toString().substring(0, 8);
        ResearchActivity activity = new ResearchActivity(
                id, projectId, templateId, cleanTitle, description, methodology, observations, date, actor.getId());

        if (resultSummary != null && !resultSummary.trim().isEmpty()) {
            activity.setResult(new ResearchResult(resultSummary.trim(), measurements));
        }

        store.getState().getActivities().add(0, activity);
        history.record(projectId, actor.getId(), "ACTIVITY_RECORDED", "Research Activity Logged",
                "Recorded '" + cleanTitle + "' on " + date + ".");
        store.save();
        return activity;
    }

    public void submitOrUpdateResult(
            User actor,
            String activityId,
            String summary,
            List<QuantitativeMeasurement> measurements) {
        store.refresh();
        if (!actor.getPermissions().canSubmitResearch()) {
            throw new AppException("Only Researchers and Project Leaders can submit research results.");
        }
        ResearchActivity activity = findById(activityId);
        if (activity == null) throw new AppException("Research activity not found.");
        ResearchProject project = projects.assertAccess(actor, activity.getProjectId());
        projects.assertWritable(project);

        if (summary == null || summary.trim().isEmpty()) {
            throw new AppException("Result summary cannot be empty.");
        }

        if (activity.getResult() == null) {
            activity.setResult(new ResearchResult(summary.trim(), measurements));
        } else {
            activity.getResult().updateSubmission(summary.trim(), measurements);
            activity.touch();
        }
        history.record(project.getId(), actor.getId(), "RESULT_SUBMITTED", "Result Submitted for Review",
                "Submitted results for '" + activity.getTitle() + "'.");
        store.save();
    }

    public void verifyResult(User actor, String activityId, VerificationStatus status, String feedback) {
        store.refresh();
        if (!actor.getPermissions().canVerifyResearch()) {
            throw new AppException("Only Supervisors are authorized to verify submitted research results.");
        }
        ResearchActivity activity = findById(activityId);
        if (activity == null) throw new AppException("Research activity not found.");
        ResearchProject project = projects.assertAccess(actor, activity.getProjectId());
        projects.assertWritable(project);

        if (activity.getResult() == null) {
            throw new AppException("No research result has been submitted for this activity yet.");
        }
        if (status == null) {
            throw new AppException("Please choose a verification status.");
        }

        activity.getResult().applyVerification(actor.getId(), status, feedback);
        activity.touch();
        history.record(project.getId(), actor.getId(), "RESULT_VERIFIED", "Result Reviewed",
                "Supervisor marked '" + activity.getTitle() + "' as " + status.getDisplayName() + ".");
        store.save();
    }
}
