package service;

import model.Comment;
import model.CommentTargetType;
import model.ResearchProject;
import model.User;
import storage.AppException;
import storage.DataStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Local discussion threads on Projects, Tasks, and Research Activities.
 * Authors can edit/delete their own comments; Leaders and Supervisors can moderate.
 */
public class CommentService {
    private final DataStore store;
    private final ProjectService projects;
    private final HistoryService history;

    public CommentService(DataStore store, ProjectService projects, HistoryService history) {
        this.store = store;
        this.projects = projects;
        this.history = history;
    }

    public List<Comment> listAccessibleComments(User user) {
        Set<String> allowed = projects.getAccessibleProjectIds(user);
        List<Comment> list = new ArrayList<>();
        for (Comment c : store.getState().getComments()) {
            if (allowed.contains(c.getProjectId())) list.add(c);
        }
        list.sort(Comparator.comparing(Comment::getCreatedAt));
        return list;
    }

    public List<Comment> listForTarget(User user, String projectId, CommentTargetType type, String targetId) {
        projects.assertAccess(user, projectId);
        List<Comment> list = new ArrayList<>();
        for (Comment c : store.getState().getComments()) {
            if (c.getProjectId().equals(projectId)
                    && c.getTargetType() == type
                    && c.getTargetId().equals(targetId)) {
                list.add(c);
            }
        }
        list.sort(Comparator.comparing(Comment::getCreatedAt));
        return list;
    }

    public Comment addComment(User actor, String projectId, CommentTargetType type, String targetId, String message) {
        store.refresh();
        ResearchProject project = projects.assertAccess(actor, projectId);
        projects.assertWritable(project);

        String cleanMsg = message == null ? "" : message.trim();
        if (cleanMsg.isEmpty()) throw new AppException("Comment message cannot be empty.");

        String id = "cmt-" + UUID.randomUUID().toString().substring(0, 8);
        Comment c = new Comment(id, projectId, type, targetId, actor.getId(), cleanMsg);
        store.getState().getComments().add(c);
        history.record(projectId, actor.getId(), "COMMENT_ADDED", "Discussion Comment",
                actor.getFullName() + " commented on " + type.getDisplayName() + ".");
        store.save();
        return c;
    }

    public void editComment(User actor, String commentId, String newMessage) {
        Comment c = findById(commentId);
        if (c == null) throw new AppException("Comment not found.");
        ResearchProject project = projects.assertAccess(actor, c.getProjectId());
        projects.assertWritable(project);

        if (!c.getAuthorUserId().equals(actor.getId()) && !actor.getPermissions().canModerateComments()) {
            throw new AppException("You can only edit your own comments.");
        }
        String cleanMsg = newMessage == null ? "" : newMessage.trim();
        if (cleanMsg.isEmpty()) throw new AppException("Comment message cannot be empty.");

        c.editMessage(cleanMsg);
        store.save();
    }

    public void deleteComment(User actor, String commentId) {
        store.refresh();
        Comment c = findById(commentId);
        if (c == null) throw new AppException("Comment not found.");
        ResearchProject project = projects.assertAccess(actor, c.getProjectId());
        projects.assertWritable(project);

        if (!c.getAuthorUserId().equals(actor.getId()) && !actor.getPermissions().canModerateComments()) {
            throw new AppException("You can only delete your own comments unless you are a Leader or Supervisor.");
        }
        store.getState().getComments().remove(c);
        store.save();
    }

    private Comment findById(String id) {
        for (Comment c : store.getState().getComments()) {
            if (c.getId().equals(id)) return c;
        }
        return null;
    }
}
