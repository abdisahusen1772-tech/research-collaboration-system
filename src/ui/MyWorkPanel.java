package ui;

import model.NotificationItem;
import model.ResearchActivity;
import model.Task;
import model.TaskStatus;
import model.TeamWorkloadRow;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Personal workspace ("My Work") showing assigned tasks, quick status updates,
 * recent research activities, alerts, and Team Workload overview for Leaders/Supervisors.
 */
public class MyWorkPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Consumer<String> navigator;
    private final Runnable onGlobalRefresh;

    public MyWorkPanel(ServiceRegistry services, User currentUser, Consumer<String> navigator, Runnable onGlobalRefresh) {
        this.services = services;
        this.currentUser = currentUser;
        this.navigator = navigator;
        this.onGlobalRefresh = onGlobalRefresh;
        setLayout(new BorderLayout());
        setBackground(ThemeManager.bgApp());
    }

    @Override
    public void refreshData() {
        removeAll();
        List<Task> myTasks = services.tasks.listAccessibleTasks(currentUser).stream()
                .filter(t -> currentUser.getId().equals(t.getAssigneeId()))
                .collect(Collectors.toList());

        long pending = myTasks.stream().filter(t -> t.getEffectiveStatus() == TaskStatus.PENDING).count();
        long inProg = myTasks.stream().filter(t -> t.getEffectiveStatus() == TaskStatus.IN_PROGRESS).count();
        long done = myTasks.stream().filter(t -> t.getEffectiveStatus() == TaskStatus.COMPLETED).count();
        long overdue = myTasks.stream().filter(t -> t.getEffectiveStatus() == TaskStatus.OVERDUE).count();

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(ThemeManager.bgApp());

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(StyledControls.createPageTitle("My Work"), BorderLayout.NORTH);
        head.add(StyledControls.createSubtitle("Your assigned tasks, upcoming deadlines, recent activities, and alerts."), BorderLayout.SOUTH);
        body.add(head);
        body.add(Box.createVerticalStrut(12));

        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 12));
        kpis.setOpaque(false);
        kpis.add(StyledControls.createKpiCard("Pending", String.valueOf(pending), "Assigned to you", ThemeManager.textPrimary()));
        kpis.add(StyledControls.createKpiCard("In Progress", String.valueOf(inProg), "Active work", ThemeManager.primary()));
        kpis.add(StyledControls.createKpiCard("Completed", String.valueOf(done), "Finished tasks", ThemeManager.success()));
        kpis.add(StyledControls.createKpiCard("Overdue", String.valueOf(overdue), "Needs immediate attention", ThemeManager.danger()));
        body.add(kpis);
        body.add(Box.createVerticalStrut(14));

        // My Tasks Table
        JPanel taskCard = StyledControls.createCard();
        taskCard.setLayout(new BorderLayout(8, 8));
        JLabel tTitle = new JLabel("My Assigned Tasks (" + myTasks.size() + ")");
        tTitle.setFont(ThemeManager.fontSectionTitle());
        tTitle.setForeground(ThemeManager.textPrimary());

        String[] cols = {"Task", "Priority", "Status", "Deadline", "Blocked?"};
        DefaultTableModel tm = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Task t : myTasks) {
            tm.addRow(new Object[]{
                    t.getTitle(),
                    t.getPriority().getDisplayName(),
                    t.getEffectiveStatus().toString(),
                    UiUtil.fmtDate(t.getDeadline()),
                    services.tasks.isTaskBlocked(t) ? "Blocked" : "Ready"
            });
        }
        JTable taskTable = new JTable(tm);
        StyledControls.styleTable(taskTable);

        JPanel taskBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        taskBtns.setOpaque(false);
        JButton btnStart = StyledControls.createButton("Mark In Progress", StyledControls.ButtonVariant.SECONDARY);
        JButton btnComplete = StyledControls.createButton("Mark Completed", StyledControls.ButtonVariant.PRIMARY);
        btnStart.addActionListener(e -> updateSelectedTask(taskTable, myTasks, TaskStatus.IN_PROGRESS));
        btnComplete.addActionListener(e -> updateSelectedTask(taskTable, myTasks, TaskStatus.COMPLETED));
        taskBtns.add(btnStart);
        taskBtns.add(btnComplete);

        taskCard.add(tTitle, BorderLayout.NORTH);
        JScrollPane taskScroll = StyledControls.wrapScroll(taskTable);
        taskScroll.setPreferredSize(new java.awt.Dimension(0, 170));
        taskCard.add(taskScroll, BorderLayout.CENTER);
        taskCard.add(taskBtns, BorderLayout.SOUTH);
        body.add(taskCard);
        body.add(Box.createVerticalStrut(14));

        // Team Workload for Leaders / Supervisors
        if (currentUser.getPermissions().canViewTeamWorkload()) {
            JPanel wlCard = StyledControls.createCard();
            wlCard.setLayout(new BorderLayout(8, 8));
            JLabel wlTitle = new JLabel("Team Workload Overview");
            wlTitle.setFont(ThemeManager.fontSectionTitle());
            wlTitle.setForeground(ThemeManager.textPrimary());

            List<TeamWorkloadRow> wlRows = services.tasks.getTeamWorkload(currentUser);
            String[] wCols = {"Member", "Role", "Department", "Assigned", "In Progress", "Pending", "Completed", "Overdue"};
            DefaultTableModel wm = new DefaultTableModel(wCols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (TeamWorkloadRow w : wlRows) {
                wm.addRow(new Object[]{
                        w.getFullName(), w.getRole().getDisplayName(), w.getDepartment(),
                        w.getAssignedCount(), w.getInProgressCount(), w.getPendingCount(),
                        w.getCompletedCount(), w.getOverdueCount()
                });
            }
            JTable wlTable = new JTable(wm);
            StyledControls.styleTable(wlTable);
            JScrollPane wlScroll = StyledControls.wrapScroll(wlTable);
            wlScroll.setPreferredSize(new java.awt.Dimension(0, 160));
            wlCard.add(wlTitle, BorderLayout.NORTH);
            wlCard.add(wlScroll, BorderLayout.CENTER);
            body.add(wlCard);
            body.add(Box.createVerticalStrut(14));
        }

        // Bottom strip: My recent activities + unread alerts
        JPanel bottom = new JPanel(new GridLayout(1, 2, 12, 12));
        bottom.setOpaque(false);

        JPanel actCard = StyledControls.createCard();
        actCard.setLayout(new BorderLayout(6, 6));
        actCard.add(StyledControls.createFieldLabel("Recent Research Activities"), BorderLayout.NORTH);
        JPanel actList = new JPanel();
        actList.setLayout(new BoxLayout(actList, BoxLayout.Y_AXIS));
        actList.setOpaque(false);
        List<ResearchActivity> acts = services.research.listAccessibleActivities(currentUser);
        int lim = Math.min(5, acts.size());
        for (int i = 0; i < lim; i++) {
            ResearchActivity a = acts.get(i);
            JLabel l = new JLabel("• " + a.getTitle() + " (" + UiUtil.fmtDate(a.getDate()) + ")");
            l.setFont(ThemeManager.fontBody());
            l.setForeground(ThemeManager.textPrimary());
            l.setBorder(new EmptyBorder(2, 0, 2, 0));
            actList.add(l);
        }
        if (lim == 0) actList.add(StyledControls.createSubtitle("No research activities recorded yet."));
        actCard.add(actList, BorderLayout.CENTER);

        JPanel ntfCard = StyledControls.createCard();
        ntfCard.setLayout(new BorderLayout(6, 6));
        ntfCard.add(StyledControls.createFieldLabel("Important Alerts"), BorderLayout.NORTH);
        JPanel ntfList = new JPanel();
        ntfList.setLayout(new BoxLayout(ntfList, BoxLayout.Y_AXIS));
        ntfList.setOpaque(false);
        List<NotificationItem> notes = services.notifications.syncAndListForUser(currentUser);
        int nLim = Math.min(5, notes.size());
        for (int i = 0; i < nLim; i++) {
            NotificationItem n = notes.get(i);
            JLabel l = new JLabel((n.isRead() ? "• " : "[!] ") + n.getTitle() + ": " + n.getMessage());
            l.setFont(ThemeManager.fontSmall());
            l.setForeground(n.isRead() ? ThemeManager.textSecondary() : ThemeManager.textPrimary());
            l.setBorder(new EmptyBorder(2, 0, 2, 0));
            ntfList.add(l);
        }
        if (nLim == 0) ntfList.add(StyledControls.createSubtitle("No active reminders."));
        JButton openNotes = StyledControls.createButton("Open Notifications", StyledControls.ButtonVariant.GHOST);
        openNotes.addActionListener(e -> navigator.accept("NOTIFICATIONS"));
        ntfCard.add(ntfList, BorderLayout.CENTER);
        ntfCard.add(openNotes, BorderLayout.SOUTH);

        bottom.add(actCard);
        bottom.add(ntfCard);
        body.add(bottom);

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        StyledControls.styleScrollBars(scroll, ThemeManager.bgApp());
        add(scroll, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private void updateSelectedTask(JTable table, List<Task> myTasks, TaskStatus status) {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtil.showError(this, "Please select a task row first.");
            return;
        }
        try {
            services.tasks.updateTask(currentUser, myTasks.get(row).getId(),
                    null, null, null, null, null, status, null);
            onGlobalRefresh.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }
}
