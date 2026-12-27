package ui;

import model.ResearchProject;
import model.Task;
import model.User;
import service.ServiceRegistry;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

/**
 * Team directory allowing Project Leaders to add unlimited team members without signing out.
 */
public class TeamPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Runnable onGlobalRefresh;

    private final JTextField txtFilter = StyledControls.createTextField(16);
    private final JPanel body = new JPanel(new BorderLayout());

    public TeamPanel(ServiceRegistry services, User currentUser, Runnable onGlobalRefresh) {
        this.services = services;
        this.currentUser = currentUser;
        this.onGlobalRefresh = onGlobalRefresh;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel top = new JPanel(new BorderLayout(10, 8));
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(StyledControls.createPageTitle("Research Team Directory"));
        titles.add(StyledControls.createSubtitle("Add project leaders, researchers, and supervisors without signing out."));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        controls.add(txtFilter);
        JButton btnFilter = StyledControls.createButton("Filter", StyledControls.ButtonVariant.SECONDARY);
        btnFilter.addActionListener(e -> refreshData());
        controls.add(btnFilter);

        if (currentUser.getPermissions().canManageMembers()) {
            JButton btnAdd = StyledControls.createButton("+ Add Team Member", StyledControls.ButtonVariant.PRIMARY);
            btnAdd.addActionListener(e -> new MemberDialog(
                    SwingUtilities.getWindowAncestor(this), services, currentUser, "", onGlobalRefresh).setVisible(true));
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
        String q = txtFilter.getText().trim().toLowerCase();
        List<User> users = services.auth.listUsers();
        List<ResearchProject> projects = services.projects.getAccessibleProjects(currentUser);
        List<Task> tasks = services.tasks.listAccessibleTasks(currentUser);

        String[] cols = {"Full Name", "Username", "Role", "Department", "Email / Gmail", "Projects", "Assigned Tasks"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (User u : users) {
            String hay = (u.getFullName() + " " + u.getUsername() + " " + u.getDepartment() + " " + u.getEmail() + " " + u.getRole()).toLowerCase();
            if (!q.isEmpty() && !hay.contains(q)) continue;
            long projCount = projects.stream().filter(p -> p.getMemberIds().contains(u.getId())).count();
            long taskCount = tasks.stream().filter(t -> u.getId().equals(t.getAssigneeId())).count();
            model.addRow(new Object[]{
                    u.getFullName(), "@" + u.getUsername(), u.getRole().getDisplayName(),
                    u.getDepartment(), u.getEmail().isEmpty() ? "—" : u.getEmail(), projCount, taskCount
            });
        }
        JTable table = new JTable(model);
        StyledControls.styleTable(table);
        body.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
        body.revalidate();
        body.repaint();
    }
}
