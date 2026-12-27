package ui;

import model.ProjectStatus;
import model.ResearchProject;
import model.Role;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/**
 * Reusable modal dialog allowing a Project Leader to add multiple team members
 * without logging out, optionally assigning each new member to a project right away.
 */
public class MemberDialog extends JDialog {
    private final ServiceRegistry services;
    private final User actor;
    private final Runnable onChanged;

    private final JTextField txtName = StyledControls.createTextField(20);
    private final JTextField txtUsername = StyledControls.createTextField(20);
    private final JTextField txtEmail = StyledControls.createTextField(20);
    private final JTextField txtDept = StyledControls.createTextField(20);
    private final JComboBox<Role> cbRole = StyledControls.createComboBox(Role.values());
    private final JComboBox<ProjectChoice> cbProject;
    private final JPasswordField txtPass = StyledControls.createPasswordField(20);
    private final JPasswordField txtConfirm = StyledControls.createPasswordField(20);
    private final JLabel lblStatus = new JLabel(" ");

    public MemberDialog(Window owner, ServiceRegistry services, User actor, String defaultProjectId, Runnable onChanged) {
        super(owner, "Add Team Member", ModalityType.APPLICATION_MODAL);
        this.services = services;
        this.actor = actor;
        this.onChanged = onChanged;

        List<ProjectChoice> choices = new ArrayList<>();
        choices.add(new ProjectChoice("", "Directory only (assign later)"));
        int selectIdx = 0;
        for (ResearchProject p : services.projects.getAccessibleProjects(actor)) {
            if (p.getStatus() == ProjectStatus.ARCHIVED) continue;
            choices.add(new ProjectChoice(p.getId(), p.getCode() + " - " + p.getName()));
            if (p.getId().equals(defaultProjectId)) selectIdx = choices.size() - 1;
        }
        this.cbProject = StyledControls.createComboBox(choices.toArray(new ProjectChoice[0]));
        this.cbProject.setSelectedIndex(selectIdx);
        this.cbRole.setSelectedItem(Role.RESEARCHER);

        buildUi();
        pack();
        setMinimumSize(new java.awt.Dimension(500, 440));
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(ThemeManager.bgSurface());
        root.setBorder(new EmptyBorder(20, 22, 18, 22));

        JPanel head = new JPanel(new BorderLayout(4, 4));
        head.setOpaque(false);
        JLabel title = new JLabel("Add Team Member");
        title.setFont(ThemeManager.fontSectionTitle());
        title.setForeground(ThemeManager.textPrimary());
        JLabel sub = StyledControls.createSubtitle("Each member needs a unique username and password. Email is optional/shared.");
        head.add(title, BorderLayout.NORTH);
        head.add(sub, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 4, 5, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;

        addRow(form, g, 0, "Full Name *", txtName);
        addRow(form, g, 1, "Unique Username *", txtUsername);
        addRow(form, g, 2, "Email / Gmail (Optional)", txtEmail);
        addRow(form, g, 3, "Department", txtDept);
        addRow(form, g, 4, "System Role *", cbRole);
        addRow(form, g, 5, "Assign to Project", cbProject);
        addRow(form, g, 6, "Password (min 6 chars) *", txtPass);
        addRow(form, g, 7, "Confirm Password *", txtConfirm);

        lblStatus.setFont(ThemeManager.fontSmall());
        lblStatus.setForeground(ThemeManager.danger());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton btnCancel = StyledControls.createButton("Cancel", StyledControls.ButtonVariant.SECONDARY);
        JButton btnSaveAnother = StyledControls.createButton("Save & Add Another", StyledControls.ButtonVariant.SECONDARY);
        JButton btnSave = StyledControls.createButton("Add Member", StyledControls.ButtonVariant.PRIMARY);

        btnCancel.addActionListener(e -> dispose());
        btnSaveAnother.addActionListener(e -> saveMember(true));
        btnSave.addActionListener(e -> saveMember(false));

        footer.add(btnCancel);
        footer.add(btnSaveAnother);
        footer.add(btnSave);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(lblStatus, BorderLayout.NORTH);
        south.add(footer, BorderLayout.SOUTH);

        root.add(head, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void addRow(JPanel panel, GridBagConstraints g, int row, String label, Component comp) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.35;
        panel.add(StyledControls.createFieldLabel(label), g);
        g.gridx = 1; g.weightx = 0.65;
        panel.add(comp, g);
    }

    private void saveMember(boolean keepOpen) {
        String pass = new String(txtPass.getPassword());
        String confirm = new String(txtConfirm.getPassword());
        if (!pass.equals(confirm)) {
            lblStatus.setForeground(ThemeManager.danger());
            lblStatus.setText("Passwords do not match.");
            return;
        }
        try {
            User created = services.auth.addTeamMember(
                    actor,
                    txtName.getText(),
                    txtUsername.getText(),
                    txtEmail.getText(),
                    txtDept.getText(),
                    (Role) cbRole.getSelectedItem(),
                    pass);
            ProjectChoice pc = (ProjectChoice) cbProject.getSelectedItem();
            if (pc != null && !pc.id.isEmpty()) {
                services.projects.assignMember(actor, pc.id, created.getId());
            }
            if (onChanged != null) onChanged.run();

            if (keepOpen) {
                lblStatus.setForeground(ThemeManager.success());
                lblStatus.setText("Added " + created.getFullName() + " (@" + created.getUsername() + "). Ready for next member.");
                txtName.setText("");
                txtUsername.setText("");
                txtEmail.setText("");
                txtPass.setText("");
                txtConfirm.setText("");
                txtName.requestFocusInWindow();
            } else {
                UiUtil.showSuccess(this, "Added team member " + created.getFullName() + " (@" + created.getUsername() + ").");
                dispose();
            }
        } catch (AppException ex) {
            lblStatus.setForeground(ThemeManager.danger());
            lblStatus.setText(ex.getMessage());
        }
    }

    private static class ProjectChoice {
        final String id;
        final String label;
        ProjectChoice(String id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label; }
    }
}
