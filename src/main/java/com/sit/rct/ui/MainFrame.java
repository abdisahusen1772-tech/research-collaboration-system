package com.sit.rct.ui;

import com.sit.rct.model.ResearchProject;
import com.sit.rct.model.User;

import javax.swing.*;
import java.awt.*;

/**
 * Main desktop window with sidebar navigation, CardLayout panels, project selector, and user switcher.
 */
public class MainFrame extends JFrame {
    private final AppContext ctx;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(cardLayout);
    private final JComboBox<ResearchProject> projectCombo = new JComboBox<>();
    private final JLabel activeUserLabel = new JLabel();

    public MainFrame(AppContext ctx) {
        super("Research Collaboration & Project Management System — Group 04");
        this.ctx = ctx;
        setSize(1240, 780);
        setMinimumSize(new Dimension(1020, 640));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG_CANVAS);

        // Sidebar
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BorderLayout(0, 12));
        sidebar.setPreferredSize(new Dimension(245, 0));
        sidebar.setBackground(Theme.BG_SIDEBAR);
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER),
                BorderFactory.createEmptyBorder(18, 14, 18, 14)));

        JLabel brand = new JLabel("Research Tracker");
        brand.setFont(new Font("SansSerif", Font.BOLD, 17));
        brand.setForeground(Theme.TEXT_PRIMARY);
        JLabel subBrand = new JLabel("SIT Biotechnology · Group 04");
        subBrand.setFont(Theme.FONT_SMALL);
        subBrand.setForeground(Theme.TEXT_MUTED);

        JPanel brandBox = new JPanel(new GridLayout(2, 1, 2, 2));
        brandBox.setOpaque(false);
        brandBox.add(brand);
        brandBox.add(subBrand);

        JPanel navList = new JPanel(new GridLayout(6, 1, 6, 6));
        navList.setOpaque(false);
        navList.add(navButton("Dashboard & Radar", "DASHBOARD"));
        navList.add(navButton("Projects & Teams", "PROJECTS"));
        navList.add(navButton("Tasks & Deadlines", "TASKS"));
        navList.add(navButton("Research Log & Docs", "RESEARCH"));
        navList.add(navButton("Budget Tracking", "BUDGET"));
        navList.add(navButton("Timeline & Export", "TIMELINE"));

        JPanel topSidebar = new JPanel(new BorderLayout(0, 18));
        topSidebar.setOpaque(false);
        topSidebar.add(brandBox, BorderLayout.NORTH);
        topSidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(topSidebar, BorderLayout.NORTH);

        JPanel userBox = new JPanel(new GridLayout(2, 1, 4, 6));
        userBox.setOpaque(false);
        activeUserLabel.setFont(Theme.FONT_SMALL);
        activeUserLabel.setForeground(Theme.TEXT_PRIMARY);
        JButton switchUserBtn = Theme.secondaryButton("Switch User / Role");
        switchUserBtn.addActionListener(e -> {
            LoginDialog dlg = new LoginDialog(this, ctx);
            dlg.setVisible(true);
            if (dlg.isAuthenticated()) {
                ctx.saveAndRefresh();
            }
        });
        userBox.add(activeUserLabel);
        userBox.add(switchUserBtn);
        sidebar.add(userBox, BorderLayout.SOUTH);

        // Top Bar
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setBackground(Theme.BG_SURFACE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)));

        JLabel pLbl = new JLabel("Active Research Project:");
        pLbl.setFont(Theme.FONT_BOLD);
        projectCombo.addActionListener(e -> {
            ResearchProject sel = (ResearchProject) projectCombo.getSelectedItem();
            if (sel != null && ctx.getActiveProject() != null
                    && !sel.getId().equals(ctx.getActiveProject().getId())) {
                ctx.setActiveProjectId(sel.getId());
            }
        });
        JPanel leftBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftBar.setOpaque(false);
        leftBar.add(pLbl);
        leftBar.add(projectCombo);
        topBar.add(leftBar, BorderLayout.WEST);

        // CardLayout Content
        contentCards.add(new DashboardPanel(ctx), "DASHBOARD");
        contentCards.add(new ProjectsTeamPanel(ctx), "PROJECTS");
        contentCards.add(new TasksPanel(ctx), "TASKS");
        contentCards.add(new ResearchDocsPanel(ctx), "RESEARCH");
        contentCards.add(new BudgetPanel(ctx), "BUDGET");
        contentCards.add(new TimelineExportPanel(ctx), "TIMELINE");

        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.add(topBar, BorderLayout.NORTH);
        mainArea.add(contentCards, BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(mainArea, BorderLayout.CENTER);
        setContentPane(root);

        ctx.addRefreshListener(this::refreshHeader);
        refreshHeader();
    }

    private JButton navButton(String label, String cardKey) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(Theme.FONT_BOLD);
        btn.setBackground(new Color(248, 250, 252));
        btn.setForeground(Theme.TEXT_PRIMARY);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> cardLayout.show(contentCards, cardKey));
        return btn;
    }

    private void refreshHeader() {
        User u = ctx.getCurrentUser();
        if (u != null) {
            activeUserLabel.setText("<html><b>" + u.getName() + "</b><br>" + u.getRole().getDisplayName() + "</html>");
        }
        ResearchProject active = ctx.getActiveProject();
        DefaultComboBoxModel<ResearchProject> comboModel = new DefaultComboBoxModel<>();
        for (ResearchProject p : ctx.getProjectService().getAllProjects()) {
            comboModel.addElement(p);
        }
        projectCombo.setModel(comboModel);
        if (active != null) {
            projectCombo.setSelectedItem(active);
        }
    }
}
