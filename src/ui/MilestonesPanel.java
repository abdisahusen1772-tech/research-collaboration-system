package ui;

import model.Milestone;
import model.ResearchProject;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Project Milestones tracking panel.
 */
public class MilestonesPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Runnable onGlobalRefresh;
    private final JPanel body = new JPanel(new BorderLayout());

    public MilestonesPanel(ServiceRegistry services, User currentUser, Runnable onGlobalRefresh) {
        this.services = services;
        this.currentUser = currentUser;
        this.onGlobalRefresh = onGlobalRefresh;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(StyledControls.createPageTitle("Project Milestones"));
        titles.add(StyledControls.createSubtitle("Major research checkpoints feeding transparently into Project Health."));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        if (currentUser.getPermissions().canManageProjects()) {
            JButton btnAdd = StyledControls.createButton("+ Add Milestone", StyledControls.ButtonVariant.PRIMARY);
            btnAdd.addActionListener(e -> openAddDialog());
            controls.add(btnAdd);
        }
        top.add(titles, BorderLayout.WEST);
        top.add(controls, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        body.removeAll();
        body.setOpaque(false);
        List<Milestone> list = services.milestones.listAccessibleMilestones(currentUser);
        if (list.isEmpty()) {
            body.add(StyledControls.createEmptyState("No milestones created yet",
                    "Add checkpoints such as Proposal Completed, Literature Review, Data Collection, or Final Report."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Project", "Milestone", "Target Date", "Status", "Responsible", "Description"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (Milestone m : list) {
                ResearchProject p = services.projects.findById(m.getProjectId());
                String st = m.isCompleted() ? "[+] Completed" : (m.isMissed() ? "[!] Missed" : "[ ] Pending");
                model.addRow(new Object[]{
                        p == null ? "" : p.getCode(), m.getTitle(), UiUtil.fmtDate(m.getTargetDate()),
                        st, services.auth.getUserDisplayName(m.getResponsibleUserId()), m.getDescription()
                });
            }
            JTable table = new JTable(model);
            StyledControls.styleTable(table);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 8));
            actions.setOpaque(false);
            JButton btnToggle = StyledControls.createButton("Toggle Complete", StyledControls.ButtonVariant.PRIMARY);
            btnToggle.addActionListener(e -> {
                if (table.getSelectedRow() < 0) return;
                Milestone m = list.get(table.getSelectedRow());
                try {
                    services.milestones.toggleCompleted(currentUser, m.getId(), !m.isCompleted());
                    onGlobalRefresh.run();
                } catch (AppException ex) {
                    UiUtil.showError(this, ex.getMessage());
                }
            });
            actions.add(btnToggle);
            if (currentUser.getPermissions().canManageProjects()) {
                JButton btnDel = StyledControls.createButton("Delete", StyledControls.ButtonVariant.DESTRUCTIVE);
                btnDel.addActionListener(e -> {
                    if (table.getSelectedRow() < 0) return;
                    Milestone m = list.get(table.getSelectedRow());
                    if (!UiUtil.confirm(this, "Delete Milestone?", "Remove '" + m.getTitle() + "'?")) return;
                    try {
                        services.milestones.deleteMilestone(currentUser, m.getId());
                        onGlobalRefresh.run();
                    } catch (AppException ex) {
                        UiUtil.showError(this, ex.getMessage());
                    }
                });
                actions.add(btnDel);
            }
            body.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
            body.add(actions, BorderLayout.SOUTH);
        }
        body.revalidate();
        body.repaint();
    }

    private void openAddDialog() {
        List<ResearchProject> writable = new ArrayList<>();
        for (ResearchProject p : services.projects.getAccessibleProjects(currentUser)) {
            if (!p.isArchived()) writable.add(p);
        }
        if (writable.isEmpty()) {
            UiUtil.showError(this, "Create an active project first.");
            return;
        }
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Add Milestone",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(ThemeManager.bgSurface());
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        JComboBox<ResearchProject> cbProj = StyledControls.createComboBox(writable.toArray(new ResearchProject[0]));
        JTextField txtTitle = StyledControls.createTextField(20);
        JTextField txtDesc = StyledControls.createTextField(20);
        JTextField txtDate = StyledControls.createTextField(14);
        txtDate.setText(LocalDate.now().plusDays(30).toString());
        JComboBox<User> cbResp = StyledControls.createComboBox(services.auth.listUsers().toArray(new User[0]));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(form, g, r++, "Project *", cbProj);
        addRow(form, g, r++, "Milestone Title *", txtTitle);
        addRow(form, g, r++, "Description", txtDesc);
        addRow(form, g, r++, "Target Date (YYYY-MM-DD) *", txtDate);
        addRow(form, g, r, "Responsible Person", cbResp);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton cancel = StyledControls.createButton("Cancel", StyledControls.ButtonVariant.SECONDARY);
        JButton save = StyledControls.createButton("Add Milestone", StyledControls.ButtonVariant.PRIMARY);
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                ResearchProject p = (ResearchProject) cbProj.getSelectedItem();
                User u = (User) cbResp.getSelectedItem();
                services.milestones.createMilestone(currentUser, p.getId(), txtTitle.getText(),
                        txtDesc.getText(), UiUtil.parseDateOrNull(txtDate.getText()), u == null ? null : u.getId());
                dlg.dispose();
                onGlobalRefresh.run();
            } catch (AppException ex) {
                UiUtil.showError(dlg, ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(save);
        root.add(form, BorderLayout.CENTER);
        root.add(btns, BorderLayout.SOUTH);
        dlg.setContentPane(root);
        dlg.pack();
        dlg.setMinimumSize(new Dimension(500, 340));
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void addRow(JPanel panel, GridBagConstraints g, int row, String label, java.awt.Component comp) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.34;
        panel.add(StyledControls.createFieldLabel(label), g);
        g.gridx = 1; g.weightx = 0.66;
        panel.add(comp, g);
    }
}
