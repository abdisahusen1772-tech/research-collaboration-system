package ui;

import model.NotificationItem;
import model.User;
import service.ServiceRegistry;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

/**
 * Smart deduplicated notifications center.
 */
public class NotificationsPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Runnable onGlobalRefresh;
    private final JPanel body = new JPanel(new BorderLayout());

    public NotificationsPanel(ServiceRegistry services, User currentUser, Runnable onGlobalRefresh) {
        this.services = services;
        this.currentUser = currentUser;
        this.onGlobalRefresh = onGlobalRefresh;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(StyledControls.createPageTitle("Notifications & Smart Reminders"));
        titles.add(StyledControls.createSubtitle("Automatically deduplicated alerts for deadlines, budgets, verifications, and resources."));

        JButton btnAllRead = StyledControls.createButton("Mark All Read", StyledControls.ButtonVariant.SECONDARY);
        btnAllRead.addActionListener(e -> {
            services.notifications.markAllRead(currentUser);
            onGlobalRefresh.run();
        });
        top.add(titles, BorderLayout.WEST);
        top.add(btnAllRead, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        body.removeAll();
        body.setOpaque(false);
        List<NotificationItem> notes = services.notifications.syncAndListForUser(currentUser);
        if (notes.isEmpty()) {
            body.add(StyledControls.createEmptyState("All caught up",
                    "No active deadline, budget, verification, or inventory reminders right now."), BorderLayout.CENTER);
        } else {
            String[] cols = {"State", "Type", "Title", "Message", "Created"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (NotificationItem n : notes) {
                model.addRow(new Object[]{
                        n.isRead() ? "Read" : "[NEW] Unread",
                        n.getType().getDisplayName(), n.getTitle(), n.getMessage(),
                        UiUtil.fmtDateTime(n.getCreatedAt())
                });
            }
            JTable table = new JTable(model);
            StyledControls.styleTable(table);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            actions.setOpaque(false);
            JButton btnRead = StyledControls.createButton("Mark Read", StyledControls.ButtonVariant.PRIMARY);
            JButton btnDismiss = StyledControls.createButton("Dismiss", StyledControls.ButtonVariant.SECONDARY);
            btnRead.addActionListener(e -> {
                if (table.getSelectedRow() < 0) return;
                services.notifications.markRead(currentUser, notes.get(table.getSelectedRow()).getId());
                onGlobalRefresh.run();
            });
            btnDismiss.addActionListener(e -> {
                if (table.getSelectedRow() < 0) return;
                services.notifications.dismiss(currentUser, notes.get(table.getSelectedRow()).getId());
                onGlobalRefresh.run();
            });
            actions.add(btnRead);
            actions.add(btnDismiss);
            body.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
            body.add(actions, BorderLayout.SOUTH);
        }
        body.revalidate();
        body.repaint();
    }
}
