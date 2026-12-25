package ui;

import model.Comment;
import model.CommentTargetType;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.List;

/**
 * Reusable modal discussion thread attached to a Project, Task, or ResearchActivity.
 */
public class CommentDialog extends JDialog {
    private final ServiceRegistry services;
    private final User currentUser;
    private final String projectId;
    private final CommentTargetType targetType;
    private final String targetId;
    private final boolean readOnly;
    private final Runnable onChanged;

    private final JPanel listPanel = new JPanel();
    private final JTextArea txtMessage = StyledControls.createTextArea(3, 36);

    public CommentDialog(
            Window owner,
            ServiceRegistry services,
            User currentUser,
            String projectId,
            CommentTargetType targetType,
            String targetId,
            String title,
            boolean readOnly,
            Runnable onChanged) {
        super(owner, "Discussion — " + title, ModalityType.APPLICATION_MODAL);
        this.services = services;
        this.currentUser = currentUser;
        this.projectId = projectId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.readOnly = readOnly;
        this.onChanged = onChanged;

        buildUi();
        reloadComments();
        setSize(600, 520);
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(ThemeManager.bgApp());
        root.setBorder(new EmptyBorder(16, 18, 16, 18));

        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(ThemeManager.bgApp());
        JScrollPane scroll = StyledControls.wrapScroll(listPanel);

        JPanel composer = StyledControls.createCard();
        composer.setLayout(new BorderLayout(8, 8));
        if (readOnly) {
            composer.add(StyledControls.createSubtitle("This project is archived (read-only). Comments cannot be modified."), BorderLayout.CENTER);
        } else {
            composer.add(StyledControls.createFieldLabel("Post a local comment"), BorderLayout.NORTH);
            composer.add(StyledControls.wrapScroll(txtMessage), BorderLayout.CENTER);
            JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            btnRow.setOpaque(false);
            JButton btnClose = StyledControls.createButton("Close", StyledControls.ButtonVariant.SECONDARY);
            JButton btnPost = StyledControls.createButton("Post Comment", StyledControls.ButtonVariant.PRIMARY);
            btnClose.addActionListener(e -> dispose());
            btnPost.addActionListener(e -> postComment());
            btnRow.add(btnClose);
            btnRow.add(btnPost);
            composer.add(btnRow, BorderLayout.SOUTH);
        }

        root.add(scroll, BorderLayout.CENTER);
        root.add(composer, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void reloadComments() {
        listPanel.removeAll();
        List<Comment> items = services.comments.listForTarget(currentUser, projectId, targetType, targetId);
        if (items.isEmpty()) {
            listPanel.add(StyledControls.createEmptyState("No comments yet", "Start the local research discussion below."));
        } else {
            for (Comment c : items) {
                JPanel card = StyledControls.createCard();
                card.setLayout(new BorderLayout(6, 6));
                card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));

                String authorName = services.auth.getUserDisplayName(c.getAuthorUserId());
                String stamp = UiUtil.fmtDateTime(c.getCreatedAt()) + (c.getEditedAt() != null ? " (edited)" : "");
                JLabel header = new JLabel(authorName + "  ·  " + stamp);
                header.setFont(ThemeManager.fontSmall());
                header.setForeground(ThemeManager.textSecondary());

                JTextArea body = StyledControls.createTextArea(2, 36);
                body.setText(c.getMessage());
                body.setEditable(false);
                body.setOpaque(false);
                body.setBorder(null);

                card.add(header, BorderLayout.NORTH);
                card.add(body, BorderLayout.CENTER);

                boolean canModify = !readOnly && (c.getAuthorUserId().equals(currentUser.getId())
                        || currentUser.getPermissions().canModerateComments());
                if (canModify) {
                    JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
                    actions.setOpaque(false);
                    JButton btnEdit = StyledControls.createButton("Edit", StyledControls.ButtonVariant.GHOST);
                    JButton btnDel = StyledControls.createButton("Delete", StyledControls.ButtonVariant.GHOST);
                    btnEdit.addActionListener(e -> editComment(c));
                    btnDel.addActionListener(e -> deleteComment(c));
                    actions.add(btnEdit);
                    actions.add(btnDel);
                    card.add(actions, BorderLayout.SOUTH);
                }

                listPanel.add(card);
                listPanel.add(Box.createVerticalStrut(8));
            }
        }
        listPanel.revalidate();
        listPanel.repaint();
    }

    private void postComment() {
        try {
            services.comments.addComment(currentUser, projectId, targetType, targetId, txtMessage.getText());
            txtMessage.setText("");
            reloadComments();
            if (onChanged != null) onChanged.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void editComment(Comment c) {
        String updated = JOptionPane.showInputDialog(this, "Edit comment:", c.getMessage());
        if (updated == null) return;
        try {
            services.comments.editComment(currentUser, c.getId(), updated);
            reloadComments();
            if (onChanged != null) onChanged.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void deleteComment(Comment c) {
        if (!UiUtil.confirm(this, "Delete Comment", "Remove this comment permanently?")) return;
        try {
            services.comments.deleteComment(currentUser, c.getId());
            reloadComments();
            if (onChanged != null) onChanged.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }
}
