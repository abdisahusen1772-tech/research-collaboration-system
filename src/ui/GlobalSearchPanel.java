package ui;

import model.SearchResultItem;
import model.User;
import service.ServiceRegistry;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Centralized Global Search across projects, members, tasks, activities, documents,
 * milestones, and comments with permission filtering and double-click navigation.
 */
public class GlobalSearchPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Consumer<String> navigator;

    private final JTextField txtQuery = StyledControls.createTextField(24);
    private final JComboBox<String> cbType = StyledControls.createComboBox(
            new String[]{"ALL", "Project", "Member", "Task", "Activity", "Document", "Milestone", "Comment"});
    private final JPanel body = new JPanel(new BorderLayout());
    private List<SearchResultItem> lastResults = new ArrayList<>();

    public GlobalSearchPanel(ServiceRegistry services, User currentUser, Consumer<String> navigator) {
        this.services = services;
        this.currentUser = currentUser;
        this.navigator = navigator;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel top = new JPanel(new BorderLayout(10, 8));
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(StyledControls.createPageTitle("Global Search"));
        titles.add(StyledControls.createSubtitle("Search across projects, members, tasks, activities, documents, milestones, and comments."));

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setOpaque(false);
        bar.add(txtQuery);
        bar.add(cbType);
        JButton btnSearch = StyledControls.createButton("Search", StyledControls.ButtonVariant.PRIMARY);
        btnSearch.addActionListener(e -> runSearch());
        txtQuery.addActionListener(e -> runSearch());
        cbType.addActionListener(e -> runSearch());
        bar.add(btnSearch);

        top.add(titles, BorderLayout.NORTH);
        top.add(bar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        runSearch();
    }

    private void runSearch() {
        body.removeAll();
        body.setOpaque(false);
        lastResults = services.search.search(currentUser, txtQuery.getText(), (String) cbType.getSelectedItem(), null);

        if (lastResults.isEmpty()) {
            body.add(StyledControls.createEmptyState("No matching results",
                    "Try a broader keyword or switch the entity filter to ALL."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Type", "Project", "Title", "Status", "Category", "Date", "Details"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (SearchResultItem r : lastResults) {
                model.addRow(new Object[]{
                        r.getEntityType(), r.getProjectCode(), r.getTitle(),
                        r.getStatus(), r.getCategory(), UiUtil.fmtDate(r.getDate()), r.getSnippet()
                });
            }
            JTable table = new JTable(model);
            StyledControls.styleTable(table);
            table.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                        navigator.accept(lastResults.get(table.getSelectedRow()).getTargetSection());
                    }
                }
            });
            JButton btnOpen = StyledControls.createButton("Open Selected Section", StyledControls.ButtonVariant.SECONDARY);
            btnOpen.addActionListener(e -> {
                if (table.getSelectedRow() >= 0) {
                    navigator.accept(lastResults.get(table.getSelectedRow()).getTargetSection());
                }
            });
            JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 8));
            foot.setOpaque(false);
            foot.add(btnOpen);

            body.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
            body.add(foot, BorderLayout.SOUTH);
        }
        body.revalidate();
        body.repaint();
    }
}
