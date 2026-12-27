package ui;

import model.CommentTargetType;
import model.ResearchProject;
import model.Task;
import model.TaskPriority;
import model.TaskStatus;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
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
import java.util.Comparator;
import java.util.List;

/**
 * Full Task Management panel with filtering, sorting, overdue detection,
 * blocked prerequisite indicators, circular-dependency-safe editing, and discussions.
 */
public class TasksPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Runnable onGlobalRefresh;

    private final JComboBox<String> cbStatus = StyledControls.createComboBox(
            new String[]{"ALL", "PENDING", "IN_PROGRESS", "COMPLETED", "OVERDUE"});
    private final JComboBox<String> cbSort = StyledControls.createComboBox(
            new String[]{"Deadline (Earliest)", "Priority (Highest)"});
    private final JPanel body = new JPanel(new BorderLayout());
    private List<Task> displayed = new ArrayList<>();
    private JTable table;

    public TasksPanel(ServiceRegistry services, User currentUser, Runnable onGlobalRefresh) {
        this.services = services;
        this.currentUser = currentUser;
        this.onGlobalRefresh = onGlobalRefresh;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel top = new JPanel(new BorderLayout(10, 8));
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(StyledControls.createPageTitle("Task Management"));
        titles.add(StyledControls.createSubtitle("Track priorities, deadlines, overdue alerts, and prerequisite task dependencies."));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        controls.setOpaque(false);
        controls.add(cbStatus);
        controls.add(cbSort);
        if (currentUser.getPermissions().canAssignTasks()) {
            JButton btnNew = StyledControls.createButton("+ Add Task", StyledControls.ButtonVariant.PRIMARY);
            btnNew.addActionListener(e -> openTaskDialog(null));
            controls.add(btnNew);
        }
        top.add(titles, BorderLayout.WEST);
        top.add(controls, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        cbStatus.addActionListener(e -> refreshData());
        cbSort.addActionListener(e -> refreshData());
    }

    @Override
    public void refreshData() {
        body.removeAll();
        body.setOpaque(false);
        String stFilter = (String) cbStatus.getSelectedItem();
        displayed = new ArrayList<>();
        for (Task t : services.tasks.listAccessibleTasks(currentUser)) {
            if ("ALL".equals(stFilter) || t.getEffectiveStatus().name().equals(stFilter)) {
                displayed.add(t);
            }
        }
        if (cbSort.getSelectedIndex() == 1) {
            displayed.sort(Comparator.comparingInt((Task t) -> t.getPriority().getRank()).reversed());
        } else {
            displayed.sort(Comparator.comparing(Task::getDeadline, Comparator.nullsLast(Comparator.naturalOrder())));
        }

        if (displayed.isEmpty()) {
            body.add(StyledControls.createEmptyState("No tasks match this view",
                    "Create a project first, then add tasks with deadlines, priorities, and optional prerequisites."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Project", "Title", "Assignee", "Priority", "Status", "Deadline", "Dependencies"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (Task t : displayed) {
                ResearchProject p = services.projects.findById(t.getProjectId());
                boolean blocked = services.tasks.isTaskBlocked(t);
                String depText = blocked
                        ? "[BLOCKED] " + String.join(", ", services.tasks.getIncompletePrerequisiteTitles(t))
                        : (t.getPrerequisiteTaskIds().isEmpty() ? "—" : "Ready (" + t.getPrerequisiteTaskIds().size() + ")");
                model.addRow(new Object[]{
                        p == null ? "" : p.getCode(),
                        t.getTitle(),
                        services.auth.getUserDisplayName(t.getAssigneeId()),
                        t.getPriority().getDisplayName(),
                        t.getEffectiveStatus().toString(),
                        UiUtil.fmtDate(t.getDeadline()),
                        depText
                });
            }
            table = new JTable(model);
            StyledControls.styleTable(table);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 8));
            actions.setOpaque(false);
            JButton btnDiscuss = StyledControls.createButton("Discussion", StyledControls.ButtonVariant.SECONDARY);
            JButton btnInProg = StyledControls.createButton("In Progress", StyledControls.ButtonVariant.SECONDARY);
            JButton btnDone = StyledControls.createButton("Complete", StyledControls.ButtonVariant.PRIMARY);
            JButton btnEdit = StyledControls.createButton("Edit", StyledControls.ButtonVariant.SECONDARY);
            JButton btnDel = StyledControls.createButton("Delete", StyledControls.ButtonVariant.DESTRUCTIVE);

            btnDiscuss.addActionListener(e -> withSelected(t -> {
                ResearchProject p = services.projects.findById(t.getProjectId());
                new CommentDialog(SwingUtilities.getWindowAncestor(this), services, currentUser,
                        t.getProjectId(), CommentTargetType.TASK, t.getId(), t.getTitle(),
                        p != null && p.isArchived(), onGlobalRefresh).setVisible(true);
            }));
            btnInProg.addActionListener(e -> withSelected(t -> changeStatus(t, TaskStatus.IN_PROGRESS)));
            btnDone.addActionListener(e -> withSelected(t -> changeStatus(t, TaskStatus.COMPLETED)));
            btnEdit.addActionListener(e -> withSelected(this::openTaskDialog));
            btnDel.addActionListener(e -> withSelected(this::deleteTask));

            actions.add(btnDiscuss);
            if (currentUser.getPermissions().canUpdateTaskProgress()) {
                actions.add(btnInProg);
                actions.add(btnDone);
            }
            if (currentUser.getPermissions().canAssignTasks()) {
                actions.add(btnEdit);
                actions.add(btnDel);
            }

            body.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
            body.add(actions, BorderLayout.SOUTH);
        }
        body.revalidate();
        body.repaint();
    }

    private void withSelected(java.util.function.Consumer<Task> fn) {
        if (table == null || table.getSelectedRow() < 0) {
            UiUtil.showError(this, "Please select a task row first.");
            return;
        }
        fn.accept(displayed.get(table.getSelectedRow()));
    }

    private void changeStatus(Task t, TaskStatus status) {
        try {
            services.tasks.updateTask(currentUser, t.getId(), null, null, null, null, null, status, null);
            onGlobalRefresh.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void deleteTask(Task t) {
        if (!UiUtil.confirm(this, "Delete Task?", "Permanently delete '" + t.getTitle() + "'?")) return;
        try {
            services.tasks.deleteTask(currentUser, t.getId());
            onGlobalRefresh.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void openTaskDialog(Task editing) {
        List<ResearchProject> writable = new ArrayList<>();
        for (ResearchProject p : services.projects.getAccessibleProjects(currentUser)) {
            if (!p.isArchived()) writable.add(p);
        }
        if (writable.isEmpty()) {
            UiUtil.showError(this, "Create an active (non-archived) project before adding tasks.");
            return;
        }

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                editing == null ? "Add Research Task" : "Edit Task",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(ThemeManager.bgSurface());
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        JComboBox<ResearchProject> cbProj = StyledControls.createComboBox(writable.toArray(new ResearchProject[0]));
        if (editing != null) {
            for (ResearchProject p : writable) if (p.getId().equals(editing.getProjectId())) cbProj.setSelectedItem(p);
            cbProj.setEnabled(false);
        }
        JTextField txtTitle = StyledControls.createTextField(22);
        if (editing != null) txtTitle.setText(editing.getTitle());
        JTextArea txtDesc = StyledControls.createTextArea(3, 22);
        if (editing != null) txtDesc.setText(editing.getDescription());

        List<User> allUsers = services.auth.listUsers();
        JComboBox<User> cbAssignee = StyledControls.createComboBox(allUsers.toArray(new User[0]));
        if (editing != null) {
            for (User u : allUsers) if (u.getId().equals(editing.getAssigneeId())) cbAssignee.setSelectedItem(u);
        }
        JTextField txtDue = StyledControls.createTextField(14);
        txtDue.setText(editing == null ? LocalDate.now().plusDays(14).toString() : editing.getDeadline().toString());
        JComboBox<TaskPriority> cbPrio = StyledControls.createComboBox(TaskPriority.values());
        cbPrio.setSelectedItem(editing == null ? TaskPriority.MEDIUM : editing.getPriority());

        DefaultListModel<Task> prereqModel = new DefaultListModel<>();
        JList<Task> prereqList = new JList<>(prereqModel);
        StyledControls.styleList(prereqList);
        prereqList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        prereqList.setVisibleRowCount(4);
        Runnable loadPrereqs = () -> {
            prereqModel.clear();
            ResearchProject sel = (ResearchProject) cbProj.getSelectedItem();
            if (sel == null) return;
            for (Task t : services.tasks.listAccessibleTasks(currentUser)) {
                if (t.getProjectId().equals(sel.getId()) && (editing == null || !t.getId().equals(editing.getId()))) {
                    prereqModel.addElement(t);
                }
            }
            if (editing != null) {
                List<Integer> idxs = new ArrayList<>();
                for (int i = 0; i < prereqModel.size(); i++) {
                    if (editing.getPrerequisiteTaskIds().contains(prereqModel.get(i).getId())) idxs.add(i);
                }
                prereqList.setSelectedIndices(idxs.stream().mapToInt(Integer::intValue).toArray());
            }
        };
        cbProj.addActionListener(e -> loadPrereqs.run());
        loadPrereqs.run();

        javax.swing.JScrollPane descScroll = StyledControls.wrapScroll(txtDesc);
        descScroll.setPreferredSize(new Dimension(260, 72));
        javax.swing.JScrollPane prereqScroll = StyledControls.wrapScroll(prereqList);
        prereqScroll.setPreferredSize(new Dimension(260, 92));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(form, g, r++, "Project *", cbProj);
        addRow(form, g, r++, "Task Title *", txtTitle);
        addRow(form, g, r++, "Description", descScroll);
        addRow(form, g, r++, "Assignee *", cbAssignee);
        addRow(form, g, r++, "Deadline (YYYY-MM-DD) *", txtDue);
        addRow(form, g, r++, "Priority *", cbPrio);
        addRow(form, g, r, "Prerequisites (Ctrl-click)", prereqScroll);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton cancel = StyledControls.createButton("Cancel", StyledControls.ButtonVariant.SECONDARY);
        JButton save = StyledControls.createButton(editing == null ? "Create Task" : "Save Task", StyledControls.ButtonVariant.PRIMARY);
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                ResearchProject p = (ResearchProject) cbProj.getSelectedItem();
                User u = (User) cbAssignee.getSelectedItem();
                LocalDate due = UiUtil.parseDateOrNull(txtDue.getText());
                List<String> prereqIds = new ArrayList<>();
                for (Task pt : prereqList.getSelectedValuesList()) prereqIds.add(pt.getId());
                if (editing == null) {
                    services.tasks.createTask(currentUser, p.getId(), txtTitle.getText(), txtDesc.getText(),
                            u == null ? null : u.getId(), due, (TaskPriority) cbPrio.getSelectedItem(), prereqIds);
                } else {
                    services.tasks.updateTask(currentUser, editing.getId(), txtTitle.getText(), txtDesc.getText(),
                            u == null ? null : u.getId(), due, (TaskPriority) cbPrio.getSelectedItem(), null, prereqIds);
                }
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
        dlg.setMinimumSize(new Dimension(540, 480));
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
