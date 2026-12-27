package ui;

import model.CommentTargetType;
import model.ProjectHistoryEntry;
import model.ProjectMetrics;
import model.ProjectStatus;
import model.ResearchProject;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.charts.HealthIndicatorPanel;
import ui.charts.ProgressRingPanel;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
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
import java.util.Collections;
import java.util.List;

/**
 * Research project management screen: create, edit, inspect workspace, manage team members,
 * create and assign new members inline, archive (read-only), restore, and view health/timeline.
 */
public class ProjectsPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Runnable onGlobalRefresh;

    private final JComboBox<String> cbFilter = StyledControls.createComboBox(new String[]{"ALL", "ACTIVE", "COMPLETED", "ARCHIVED"});
    private final JPanel tableContainer = new JPanel(new BorderLayout());
    private List<ResearchProject> displayed = new ArrayList<>();
    private JTable table;

    public ProjectsPanel(ServiceRegistry services, User currentUser, Runnable onGlobalRefresh) {
        this.services = services;
        this.currentUser = currentUser;
        this.onGlobalRefresh = onGlobalRefresh;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());
        buildHeader();
        add(tableContainer, BorderLayout.CENTER);
        cbFilter.addActionListener(e -> refreshData());
    }

    private void buildHeader() {
        JPanel top = new JPanel(new BorderLayout(10, 8));
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(StyledControls.createPageTitle("Research Projects"));
        titles.add(StyledControls.createSubtitle("Create, edit, inspect health metrics, assign members, archive, or restore projects."));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        controls.add(StyledControls.createFieldLabel("Status:"));
        controls.add(cbFilter);

        if (currentUser.getPermissions().canManageProjects()) {
            JButton btnNew = StyledControls.createButton("+ Create Project", StyledControls.ButtonVariant.PRIMARY);
            btnNew.addActionListener(e -> openProjectDialog(null));
            controls.add(btnNew);
        }
        top.add(titles, BorderLayout.WEST);
        top.add(controls, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
    }

    @Override
    public void refreshData() {
        tableContainer.removeAll();
        tableContainer.setOpaque(false);
        String filter = (String) cbFilter.getSelectedItem();
        displayed = new ArrayList<>();
        for (ResearchProject p : services.projects.getAccessibleProjects(currentUser)) {
            if ("ALL".equals(filter) || p.getStatus().name().equals(filter)) {
                displayed.add(p);
            }
        }

        if (displayed.isEmpty()) {
            tableContainer.add(StyledControls.createEmptyState("No research projects found",
                    "Create a project or adjust your status filter to view research workspaces."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Code", "Project Name", "Status", "Health", "Progress", "Budget", "Team", "Timeline"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (ResearchProject p : displayed) {
                ProjectMetrics m = services.projects.computeMetrics(p.getId());
                model.addRow(new Object[]{
                        p.getCode(),
                        p.getName(),
                        p.getStatus().getDisplayName(),
                        m.getHealth().toString(),
                        m.getCompletionPercentage() + "% (" + m.getCompletedTasks() + "/" + m.getTotalTasks() + ")",
                        UiUtil.fmtCurrency(p.getBudget(), p.getCurrency()) + " (" + m.getBudgetUtilizationPct() + "%)",
                        p.getMemberIds().size() + " members",
                        UiUtil.fmtDate(p.getStartDate()) + " – " + UiUtil.fmtDate(p.getEndDate())
                });
            }
            table = new JTable(model);
            StyledControls.styleTable(table);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            actions.setOpaque(false);
            JButton btnInspect = StyledControls.createButton("Inspect Workspace", StyledControls.ButtonVariant.PRIMARY);
            JButton btnEdit = StyledControls.createButton("Edit", StyledControls.ButtonVariant.SECONDARY);
            JButton btnArchive = StyledControls.createButton("Archive", StyledControls.ButtonVariant.DESTRUCTIVE);
            JButton btnRestore = StyledControls.createButton("Restore", StyledControls.ButtonVariant.SECONDARY);

            btnInspect.addActionListener(e -> withSelected(this::openInspectDialog));
            btnEdit.addActionListener(e -> withSelected(this::openProjectDialog));
            btnArchive.addActionListener(e -> withSelected(this::archiveSelected));
            btnRestore.addActionListener(e -> withSelected(this::restoreSelected));

            actions.add(btnInspect);
            if (currentUser.getPermissions().canManageProjects()) actions.add(btnEdit);
            if (currentUser.getPermissions().canArchiveProjects()) {
                actions.add(btnArchive);
                actions.add(btnRestore);
            }

            tableContainer.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
            tableContainer.add(actions, BorderLayout.SOUTH);
        }

        tableContainer.revalidate();
        tableContainer.repaint();
    }

    private void withSelected(java.util.function.Consumer<ResearchProject> action) {
        if (table == null || table.getSelectedRow() < 0) {
            UiUtil.showError(this, "Please select a project row first.");
            return;
        }
        action.accept(displayed.get(table.getSelectedRow()));
    }

    private void archiveSelected(ResearchProject p) {
        if (p.isArchived()) {
            UiUtil.showError(this, "Project is already archived.");
            return;
        }
        if (!UiUtil.confirm(this, "Archive Project?",
                "Archiving " + p.getCode() + " locks all tasks, activities, documents, and expenses as read-only until restored.")) {
            return;
        }
        try {
            services.projects.archiveProject(currentUser, p.getId());
            onGlobalRefresh.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void restoreSelected(ResearchProject p) {
        if (!p.isArchived()) {
            UiUtil.showError(this, "Only archived projects need to be restored.");
            return;
        }
        try {
            services.projects.restoreProject(currentUser, p.getId());
            onGlobalRefresh.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void openProjectDialog(ResearchProject editing) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                editing == null ? "Create Research Project" : "Edit Project " + editing.getCode(),
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(ThemeManager.bgSurface());
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 4, 5, 8);
        g.fill = GridBagConstraints.HORIZONTAL;

        JTextField txtCode = StyledControls.createTextField(16);
        txtCode.setText(editing == null ? "RC-" + LocalDate.now().getYear() + "-" + String.format("%02d", displayed.size() + 1) : editing.getCode());
        txtCode.setEnabled(editing == null);

        JTextField txtName = StyledControls.createTextField(22);
        if (editing != null) txtName.setText(editing.getName());
        JTextArea txtDesc = StyledControls.createTextArea(3, 22);
        if (editing != null) txtDesc.setText(editing.getDescription());
        JTextField txtStart = StyledControls.createTextField(14);
        txtStart.setText(editing == null ? LocalDate.now().toString() : editing.getStartDate().toString());
        JTextField txtEnd = StyledControls.createTextField(14);
        txtEnd.setText(editing == null ? LocalDate.now().plusDays(90).toString() : editing.getEndDate().toString());
        JComboBox<String> cbCurrency = StyledControls.createComboBox(UiUtil.SUPPORTED_CURRENCIES);
        cbCurrency.setSelectedItem(editing == null ? UiUtil.getDefaultCurrency() : editing.getCurrency());
        JTextField txtBudget = StyledControls.createTextField(14);
        txtBudget.setText(editing == null ? "10000" : String.valueOf(editing.getBudget()));
        JLabel lblBudgetField = StyledControls.createFieldLabel("Budget (" + cbCurrency.getSelectedItem() + ") *");
        cbCurrency.addActionListener(e -> lblBudgetField.setText("Budget (" + cbCurrency.getSelectedItem() + ") *"));
        JComboBox<ProjectStatus> cbStatus = StyledControls.createComboBox(new ProjectStatus[]{ProjectStatus.ACTIVE, ProjectStatus.COMPLETED});
        if (editing != null) cbStatus.setSelectedItem(editing.getStatus());

        int r = 0;
        addFormRow(form, g, r++, "Unique Project Code *", txtCode);
        addFormRow(form, g, r++, "Project Name *", txtName);
        addFormRow(form, g, r++, "Description", StyledControls.wrapScroll(txtDesc));
        addFormRow(form, g, r++, "Start Date (YYYY-MM-DD) *", txtStart);
        addFormRow(form, g, r++, "End Date (YYYY-MM-DD) *", txtEnd);
        addFormRow(form, g, r++, "Currency *", cbCurrency);
        g.gridx = 0; g.gridy = r; g.weightx = 0.3;
        form.add(lblBudgetField, g);
        g.gridx = 1; g.weightx = 0.7;
        form.add(txtBudget, g);
        r++;
        if (editing != null) addFormRow(form, g, r, "Project Status", cbStatus);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton cancel = StyledControls.createButton("Cancel", StyledControls.ButtonVariant.SECONDARY);
        JButton save = StyledControls.createButton(editing == null ? "Create Project" : "Save Changes", StyledControls.ButtonVariant.PRIMARY);
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                LocalDate sd = UiUtil.parseDateOrNull(txtStart.getText());
                LocalDate ed = UiUtil.parseDateOrNull(txtEnd.getText());
                double bVal = Double.parseDouble(txtBudget.getText().trim());
                String selectedCurrency = (String) cbCurrency.getSelectedItem();
                if (editing == null) {
                    services.projects.createProject(currentUser, txtCode.getText(), txtName.getText(),
                            txtDesc.getText(), sd, ed, bVal, Collections.emptyList(), selectedCurrency);
                } else {
                    editing.setCurrency(selectedCurrency);
                    services.projects.updateProject(currentUser, editing.getId(), txtName.getText(),
                            txtDesc.getText(), sd, ed, bVal, (ProjectStatus) cbStatus.getSelectedItem());
                }
                dlg.dispose();
                onGlobalRefresh.run();
            } catch (NumberFormatException nfe) {
                UiUtil.showError(dlg, "Please enter a valid numeric budget amount.");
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
        dlg.setMinimumSize(new Dimension(520, 440));
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void openInspectDialog(ResearchProject p) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                p.getCode() + " — " + p.getName(), java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(ThemeManager.bgApp());
        root.setBorder(new EmptyBorder(16, 18, 16, 18));

        ProjectMetrics m = services.projects.computeMetrics(p.getId());
        JPanel topCard = StyledControls.createCard();
        topCard.setLayout(new BorderLayout(14, 8));
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);
        JLabel title = StyledControls.createPageTitle(p.getCode() + " — " + p.getName());
        JLabel meta = StyledControls.createSubtitle("Leader: " + services.auth.getUserDisplayName(p.getLeaderId())
                + " · Status: " + p.getStatus().getDisplayName()
                + " · Spend: " + UiUtil.fmtCurrency(m.getTotalApprovedSpend(), p.getCurrency())
                + " / " + UiUtil.fmtCurrency(p.getBudget(), p.getCurrency()));
        JLabel reasons = new JLabel("Health basis: " + String.join(" ", m.getHealthReasons()));
        reasons.setFont(ThemeManager.fontSmall());
        reasons.setForeground(ThemeManager.textSecondary());
        info.add(title);
        info.add(Box.createVerticalStrut(4));
        info.add(meta);
        info.add(Box.createVerticalStrut(6));
        info.add(new HealthIndicatorPanel(m.getHealth()));
        info.add(Box.createVerticalStrut(4));
        info.add(reasons);

        ProgressRingPanel ring = new ProgressRingPanel(m.getCompletionPercentage(),
                m.getCompletedTasks() + "/" + m.getTotalTasks() + " tasks", ThemeManager.primary());
        topCard.add(info, BorderLayout.CENTER);
        topCard.add(ring, BorderLayout.EAST);

        // Team management panel
        JPanel teamCard = StyledControls.createCard();
        teamCard.setLayout(new BorderLayout(8, 8));
        teamCard.add(StyledControls.createFieldLabel("Project Team Members (" + p.getMemberIds().size() + ")"), BorderLayout.NORTH);
        DefaultListModel<String> memModel = new DefaultListModel<>();
        Runnable fillMembers = () -> {
            memModel.clear();
            for (String mid : p.getMemberIds()) {
                User u = services.auth.findUserById(mid);
                if (u != null) memModel.addElement(u.getFullName() + " (@" + u.getUsername() + " · " + u.getRole().getDisplayName() + ")");
            }
        };
        fillMembers.run();
        JList<String> memList = new JList<>(memModel);
        StyledControls.styleList(memList);
        memList.setFont(ThemeManager.fontBody());
        teamCard.add(StyledControls.wrapScroll(memList), BorderLayout.CENTER);

        if (currentUser.getPermissions().canManageMembers() && !p.isArchived()) {
            JPanel memActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            memActions.setOpaque(false);
            JButton btnAssign = StyledControls.createButton("Assign Existing User", StyledControls.ButtonVariant.SECONDARY);
            JButton btnCreateAssign = StyledControls.createButton("Create & Assign Member", StyledControls.ButtonVariant.PRIMARY);
            JButton btnRemove = StyledControls.createButton("Remove Selected", StyledControls.ButtonVariant.GHOST);

            btnAssign.addActionListener(e -> {
                List<User> available = new ArrayList<>();
                for (User u : services.auth.listUsers()) {
                    if (!p.getMemberIds().contains(u.getId())) available.add(u);
                }
                if (available.isEmpty()) {
                    UiUtil.showError(dlg, "All existing users are already assigned. Use 'Create & Assign Member' to add a new person.");
                    return;
                }
                User chosen = (User) javax.swing.JOptionPane.showInputDialog(dlg, "Choose member:", "Assign Member",
                        javax.swing.JOptionPane.PLAIN_MESSAGE, null, available.toArray(), available.get(0));
                if (chosen == null) return;
                try {
                    services.projects.assignMember(currentUser, p.getId(), chosen.getId());
                    fillMembers.run();
                    onGlobalRefresh.run();
                } catch (AppException ex) {
                    UiUtil.showError(dlg, ex.getMessage());
                }
            });
            btnCreateAssign.addActionListener(e -> {
                new MemberDialog(dlg, services, currentUser, p.getId(), () -> {
                    fillMembers.run();
                    onGlobalRefresh.run();
                }).setVisible(true);
            });
            btnRemove.addActionListener(e -> {
                int idx = memList.getSelectedIndex();
                if (idx < 0) return;
                try {
                    services.projects.removeMember(currentUser, p.getId(), p.getMemberIds().get(idx));
                    fillMembers.run();
                    onGlobalRefresh.run();
                } catch (AppException ex) {
                    UiUtil.showError(dlg, ex.getMessage());
                }
            });

            memActions.add(btnAssign);
            memActions.add(btnCreateAssign);
            memActions.add(btnRemove);
            teamCard.add(memActions, BorderLayout.SOUTH);
        }

        // Chronological timeline
        JPanel histCard = StyledControls.createCard();
        histCard.setLayout(new BorderLayout(8, 8));
        histCard.add(StyledControls.createFieldLabel("Chronological Project Timeline"), BorderLayout.NORTH);
        DefaultListModel<String> hModel = new DefaultListModel<>();
        List<ProjectHistoryEntry> hist = services.history.listForProjects(Collections.singleton(p.getId()), p.getId());
        for (ProjectHistoryEntry h : hist) {
            hModel.addElement(UiUtil.fmtDateTime(h.getTimestamp()) + " — " + h.getTitle() + ": " + h.getDetails());
        }
        JList<String> hList = new JList<>(hModel);
        StyledControls.styleList(hList);
        hList.setFont(ThemeManager.fontSmall());
        histCard.add(StyledControls.wrapScroll(hList), BorderLayout.CENTER);

        JPanel center = new JPanel(new GridLayout(1, 2, 12, 12));
        center.setOpaque(false);
        center.add(teamCard);
        center.add(histCard);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton btnComments = StyledControls.createButton("Project Discussion", StyledControls.ButtonVariant.SECONDARY);
        btnComments.addActionListener(e -> new CommentDialog(dlg, services, currentUser, p.getId(),
                CommentTargetType.PROJECT, p.getId(), p.getCode(), p.isArchived(), onGlobalRefresh).setVisible(true));
        JButton btnClose = StyledControls.createButton("Close", StyledControls.ButtonVariant.PRIMARY);
        btnClose.addActionListener(e -> dlg.dispose());
        footer.add(btnComments);
        footer.add(btnClose);

        root.add(topCard, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        dlg.setContentPane(root);
        dlg.setSize(860, 560);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void addFormRow(JPanel panel, GridBagConstraints g, int row, String label, java.awt.Component comp) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.3;
        panel.add(StyledControls.createFieldLabel(label), g);
        g.gridx = 1; g.weightx = 0.7;
        panel.add(comp, g);
    }
}
