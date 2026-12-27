package ui;

import model.NotificationItem;
import model.User;
import service.ServiceRegistry;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Main application shell featuring a fixed sidebar, contextual top bar with theme toggle,
 * role-aware CardLayout navigation across all 15 sections, and global refresh hooks.
 */
public class MainFrame extends JFrame {
    private final ServiceRegistry services;
    private final User currentUser;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, RefreshablePanel> sectionPanels = new LinkedHashMap<>();

    private final JLabel lblSectionTitle = new JLabel("Dashboard");
    private final JButton btnAlerts = StyledControls.createButton("Alerts (0)", StyledControls.ButtonVariant.GHOST);
    private String activeSection = "DASHBOARD";

    public interface RefreshablePanel {
        void refreshData();
    }

    public MainFrame(ServiceRegistry services, User currentUser) {
        super(AppAssets.WINDOW_TITLE);
        this.services = services;
        this.currentUser = currentUser;
        AppAssets.applyWindowIcon(this);
        UiUtil.setDefaultCurrency(services.store.getState().getDefaultCurrency());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 680));
        setSize(1280, 800);
        setLocationRelativeTo(null);

        buildShell();
        navigateTo("DASHBOARD");
    }

    private void buildShell() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemeManager.bgApp());

        // Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(246, 0));
        sidebar.setBackground(ThemeManager.bgSidebar());
        sidebar.setBorder(new MatteBorder(0, 0, 0, 1, ThemeManager.border()));

        JPanel brand = new JPanel(new BorderLayout(4, 6));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(14, 14, 12, 14));
        JPanel logoBadge = AppAssets.createLogoBadge(196, 62, 10, 6);
        JLabel tagline = new JLabel(AppAssets.APP_TAGLINE);
        tagline.setFont(ThemeManager.fontSmall());
        tagline.setForeground(ThemeManager.textMuted());
        brand.add(logoBadge, BorderLayout.NORTH);
        brand.add(tagline, BorderLayout.SOUTH);

        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setOpaque(false);
        navList.setBorder(new EmptyBorder(6, 10, 12, 10));

        addNavGroup(navList, "WORKSPACE");
        addNavItem(navList, "DASHBOARD", "Dashboard", new DashboardPanel(services, currentUser, this::navigateTo));
        addNavItem(navList, "MY_WORK", "My Work", new MyWorkPanel(services, currentUser, this::navigateTo, this::refreshAll));
        addNavItem(navList, "SEARCH", "Global Search", new GlobalSearchPanel(services, currentUser, this::navigateTo));

        addNavGroup(navList, "RESEARCH OPERATIONS");
        addNavItem(navList, "PROJECTS", "Projects", new ProjectsPanel(services, currentUser, this::refreshAll));
        addNavItem(navList, "TASKS", "Tasks", new TasksPanel(services, currentUser, this::refreshAll));
        addNavItem(navList, "RESEARCH", "Research & Templates", new ResearchPanel(services, currentUser, this::refreshAll));
        addNavItem(navList, "DOCUMENTS", "Documents", new DocumentsPanel(services, currentUser, this::refreshAll));
        addNavItem(navList, "CALENDAR", "Calendar", new CalendarPanel(services, currentUser, this::navigateTo));
        addNavItem(navList, "MILESTONES", "Milestones", new MilestonesPanel(services, currentUser, this::refreshAll));

        addNavGroup(navList, "ADMINISTRATION");
        addNavItem(navList, "BUDGET", "Budget & Expenses", new BudgetPanel(services, currentUser, this::refreshAll));
        addNavItem(navList, "RESOURCES", "Lab Resources", new ResourcesPanel(services, currentUser, this::refreshAll));
        addNavItem(navList, "TEAM", "Team Directory", new TeamPanel(services, currentUser, this::refreshAll));
        addNavItem(navList, "REPORTS", "Reports & History", new ReportsPanel(services, currentUser));
        addNavItem(navList, "NOTIFICATIONS", "Notifications", new NotificationsPanel(services, currentUser, this::refreshAll));
        addNavItem(navList, "SETTINGS", "Settings", new SettingsPanel(services, currentUser, this::rebuildTheme));

        JScrollPane navScroll = new JScrollPane(navList);
        navScroll.setBorder(null);
        navScroll.setOpaque(false);
        navScroll.getViewport().setOpaque(false);
        StyledControls.styleScrollBars(navScroll, ThemeManager.bgSidebar());

        JPanel userBox = new JPanel(new BorderLayout(4, 6));
        userBox.setOpaque(false);
        userBox.setBorder(new EmptyBorder(10, 14, 12, 14));
        JLabel uName = new JLabel(currentUser.getFullName());
        uName.setFont(ThemeManager.fontBodyBold());
        uName.setForeground(ThemeManager.textPrimary());
        JLabel uRole = new JLabel(currentUser.getRole().getDisplayName() + " · @" + currentUser.getUsername());
        uRole.setFont(ThemeManager.fontSmall());
        uRole.setForeground(ThemeManager.textSecondary());
        JPanel uInfo = new JPanel(new BorderLayout(2, 2));
        uInfo.setOpaque(false);
        uInfo.add(uName, BorderLayout.NORTH);
        uInfo.add(uRole, BorderLayout.SOUTH);

        JButton btnLogout = StyledControls.createButton("Sign Out", StyledControls.ButtonVariant.SECONDARY);
        btnLogout.addActionListener(e -> {
            AudioGuidePlayer.stopActiveIfOpen();
            services.auth.logout();
            new LoginFrame(services).setVisible(true);
            dispose();
        });

        JLabel footerMark = new JLabel(AppAssets.APP_NAME + " Workspace");
        footerMark.setFont(ThemeManager.fontSmall());
        footerMark.setForeground(ThemeManager.textMuted());
        footerMark.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        footerMark.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel bottomStack = new JPanel(new BorderLayout(0, 4));
        bottomStack.setOpaque(false);
        bottomStack.add(btnLogout, BorderLayout.CENTER);
        bottomStack.add(footerMark, BorderLayout.SOUTH);

        userBox.add(new JSeparator(), BorderLayout.NORTH);
        userBox.add(uInfo, BorderLayout.CENTER);
        userBox.add(bottomStack, BorderLayout.SOUTH);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(navScroll, BorderLayout.CENTER);
        sidebar.add(userBox, BorderLayout.SOUTH);

        // Top Bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setPreferredSize(new Dimension(0, 52));
        topBar.setBackground(ThemeManager.bgSurface());
        topBar.setBorder(new MatteBorder(0, 0, 1, 0, ThemeManager.border()));

        lblSectionTitle.setFont(ThemeManager.fontSectionTitle());
        lblSectionTitle.setForeground(ThemeManager.textPrimary());
        lblSectionTitle.setBorder(new EmptyBorder(0, 22, 0, 0));

        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 9));
        topActions.setOpaque(false);
        topActions.setBorder(new EmptyBorder(0, 0, 0, 14));

        JButton btnAudio = StyledControls.createButton("Audio Guide", StyledControls.ButtonVariant.SECONDARY);
        btnAudio.addActionListener(e -> AudioGuidePlayer.open(this));
        JButton btnSearch = StyledControls.createButton("Search", StyledControls.ButtonVariant.SECONDARY);
        btnSearch.addActionListener(e -> navigateTo("SEARCH"));
        JButton btnTheme = StyledControls.createButton(
                ThemeManager.isDarkMode() ? "Light Mode" : "Dark Mode",
                StyledControls.ButtonVariant.GHOST);
        btnTheme.addActionListener(e -> {
            ThemeManager.toggleDarkMode();
            rebuildTheme();
        });
        btnAlerts.addActionListener(e -> navigateTo("NOTIFICATIONS"));

        topActions.add(btnAudio);
        topActions.add(btnSearch);
        topActions.add(btnTheme);
        topActions.add(btnAlerts);

        topBar.add(lblSectionTitle, BorderLayout.WEST);
        topBar.add(topActions, BorderLayout.EAST);

        // Content Area
        contentArea.setBackground(ThemeManager.bgApp());
        contentArea.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel rightCol = new JPanel(new BorderLayout());
        rightCol.setBackground(ThemeManager.bgApp());
        rightCol.add(topBar, BorderLayout.NORTH);
        rightCol.add(contentArea, BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(rightCol, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void addNavGroup(JPanel container, String label) {
        container.add(Box.createVerticalStrut(10));
        JLabel lbl = new JLabel(label);
        lbl.setFont(ThemeManager.fontSmall());
        lbl.setForeground(ThemeManager.textMuted());
        lbl.setBorder(new EmptyBorder(2, 10, 4, 10));
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        container.add(lbl);
    }

    private void addNavItem(JPanel container, String id, String label, JPanel panel) {
        JButton btn = StyledControls.createButton(label, StyledControls.ButtonVariant.NAV);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btn.setAlignmentX(LEFT_ALIGNMENT);
        btn.addActionListener(e -> navigateTo(id));
        navButtons.put(id, btn);
        contentArea.add(panel, id);
        if (panel instanceof RefreshablePanel) {
            sectionPanels.put(id, (RefreshablePanel) panel);
        }
        container.add(btn);
        container.add(Box.createVerticalStrut(2));
    }

    public void navigateTo(String sectionId) {
        activeSection = sectionId;
        cardLayout.show(contentArea, sectionId);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(sectionId);
            entry.getValue().putClientProperty("navActive", active);
            if (active) {
                lblSectionTitle.setText(entry.getValue().getText());
            }
            entry.getValue().repaint();
        }
        RefreshablePanel activePanel = sectionPanels.get(sectionId);
        if (activePanel != null) {
            activePanel.refreshData();
        }
        updateAlertCount();
    }

    public void refreshAll() {
        RefreshablePanel activePanel = sectionPanels.get(activeSection);
        if (activePanel != null) activePanel.refreshData();
        updateAlertCount();
    }

    private void updateAlertCount() {
        List<NotificationItem> notes = services.notifications.syncAndListForUser(currentUser);
        long unread = notes.stream().filter(n -> !n.isRead()).count();
        btnAlerts.setText("Alerts (" + unread + ")");
    }

    /** Rebuilds shell components cleanly when switching Light/Dark mode or Font Scale. */
    private void rebuildTheme() {
        String restore = activeSection;
        navButtons.clear();
        sectionPanels.clear();
        contentArea.removeAll();
        buildShell();
        revalidate();
        repaint();
        navigateTo(restore);
    }
}
