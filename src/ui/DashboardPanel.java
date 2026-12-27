package ui;

import model.ProjectHealth;
import model.ProjectHistoryEntry;
import model.ProjectMetrics;
import model.ProjectStatus;
import model.ResearchActivity;
import model.ResearchProject;
import model.Task;
import model.TaskStatus;
import model.User;
import model.VerificationStatus;
import service.ServiceRegistry;
import ui.charts.BarChartPanel;
import ui.charts.ProgressRingPanel;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Executive research overview with summary KPIs, Java2D progress ring & bar chart,
 * role-aware quick actions, upcoming deadlines, and recent activity feed.
 */
public class DashboardPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Consumer<String> navigator;

    public DashboardPanel(ServiceRegistry services, User currentUser, Consumer<String> navigator) {
        this.services = services;
        this.currentUser = currentUser;
        this.navigator = navigator;
        setLayout(new BorderLayout());
        setBackground(ThemeManager.bgApp());
    }

    @Override
    public void refreshData() {
        removeAll();
        List<ResearchProject> projects = services.projects.getAccessibleProjects(currentUser);
        List<Task> tasks = services.tasks.listAccessibleTasks(currentUser);
        List<ResearchActivity> activities = services.research.listAccessibleActivities(currentUser);

        long activeProj = projects.stream().filter(p -> p.getStatus() == ProjectStatus.ACTIVE).count();
        long completedProj = projects.stream().filter(p -> p.getStatus() == ProjectStatus.COMPLETED).count();
        long pending = tasks.stream().filter(t -> t.getEffectiveStatus() == TaskStatus.PENDING).count();
        long inProg = tasks.stream().filter(t -> t.getEffectiveStatus() == TaskStatus.IN_PROGRESS).count();
        long done = tasks.stream().filter(t -> t.getEffectiveStatus() == TaskStatus.COMPLETED).count();
        long overdue = tasks.stream().filter(t -> t.getEffectiveStatus() == TaskStatus.OVERDUE).count();
        long pendingVerify = activities.stream()
                .filter(a -> a.getResult() != null && a.getResult().getVerificationStatus() == VerificationStatus.PENDING_REVIEW)
                .count();

        double totalBudget = 0, totalApproved = 0;
        boolean hasUsd = false, hasEtb = false;
        for (ResearchProject p : projects) {
            if ("ETB".equalsIgnoreCase(p.getCurrency())) hasEtb = true;
            else hasUsd = true;
            totalBudget += p.getBudget();
            totalApproved += services.projects.computeMetrics(p.getId()).getTotalApprovedSpend();
        }
        String dashCurrency = (hasEtb && !hasUsd) ? "ETB" : (hasUsd && !hasEtb ? "USD" : UiUtil.getDefaultCurrency());
        boolean mixedCurrencies = hasUsd && hasEtb;
        int overallCompletion = tasks.isEmpty() ? 0 : (int) Math.round((done * 100.0) / tasks.size());
        int budgetPct = totalBudget <= 0 ? 0 : (int) Math.round((totalApproved * 100.0) / totalBudget);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(ThemeManager.bgApp());

        // Header + role-aware quick actions
        JPanel header = new JPanel(new BorderLayout(10, 8));
        header.setOpaque(false);
        JPanel titleBox = new JPanel(new GridLayout(2, 1));
        titleBox.setOpaque(false);
        titleBox.add(StyledControls.createPageTitle("Welcome, " + currentUser.getFullName()));
        titleBox.add(StyledControls.createSubtitle(currentUser.getRole().getDisplayName() + " · " + currentUser.getDepartment()));

        JPanel quickBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        quickBar.setOpaque(false);
        if (currentUser.getPermissions().canManageProjects()) {
            JButton b = StyledControls.createButton("+ Project", StyledControls.ButtonVariant.PRIMARY);
            b.addActionListener(e -> navigator.accept("PROJECTS"));
            quickBar.add(b);
        }
        if (currentUser.getPermissions().canAssignTasks()) {
            JButton b = StyledControls.createButton("+ Task", StyledControls.ButtonVariant.SECONDARY);
            b.addActionListener(e -> navigator.accept("TASKS"));
            quickBar.add(b);
        }
        if (currentUser.getPermissions().canSubmitResearch()) {
            JButton b = StyledControls.createButton("+ Activity", StyledControls.ButtonVariant.SECONDARY);
            b.addActionListener(e -> navigator.accept("RESEARCH"));
            quickBar.add(b);
        }
        JButton calBtn = StyledControls.createButton("Deadlines", StyledControls.ButtonVariant.SECONDARY);
        calBtn.addActionListener(e -> navigator.accept("CALENDAR"));
        quickBar.add(calBtn);

        header.add(titleBox, BorderLayout.WEST);
        header.add(quickBar, BorderLayout.EAST);
        body.add(header);
        body.add(Box.createVerticalStrut(14));

        // KPI grid
        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 12));
        kpis.setOpaque(false);
        kpis.add(StyledControls.createKpiCard("Active Projects", String.valueOf(activeProj),
                completedProj + " completed", ThemeManager.primary()));
        kpis.add(StyledControls.createKpiCard("Open Tasks", String.valueOf(pending + inProg),
                overdue + " overdue · " + done + " done", overdue > 0 ? ThemeManager.danger() : ThemeManager.textPrimary()));
        kpis.add(StyledControls.createKpiCard("Budget Utilized",
                mixedCurrencies ? "Multi" : budgetPct + "%",
                mixedCurrencies ? "Mixed USD & ETB projects"
                        : UiUtil.fmtCurrency(totalApproved, dashCurrency) + " / " + UiUtil.fmtCurrency(totalBudget, dashCurrency),
                budgetPct >= 90 ? ThemeManager.danger() : ThemeManager.success()));
        kpis.add(StyledControls.createKpiCard("Pending Verification", String.valueOf(pendingVerify),
                activities.size() + " total activities", pendingVerify > 0 ? ThemeManager.warning() : ThemeManager.textPrimary()));
        body.add(kpis);
        body.add(Box.createVerticalStrut(14));

        // Charts row
        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 12, 12));
        chartsRow.setOpaque(false);

        JPanel ringCard = StyledControls.createCard();
        ringCard.setLayout(new BorderLayout(10, 8));
        JLabel ringTitle = new JLabel("Portfolio Task Completion");
        ringTitle.setFont(ThemeManager.fontSectionTitle());
        ringTitle.setForeground(ThemeManager.textPrimary());
        ProgressRingPanel ring = new ProgressRingPanel(overallCompletion,
                done + " of " + tasks.size() + " tasks",
                overallCompletion >= 75 ? ThemeManager.success() : ThemeManager.primary());
        ringCard.add(ringTitle, BorderLayout.NORTH);
        ringCard.add(ring, BorderLayout.CENTER);

        JPanel barCard = StyledControls.createCard();
        barCard.setLayout(new BorderLayout(10, 8));
        JLabel barTitle = new JLabel("Task Status Breakdown");
        barTitle.setFont(ThemeManager.fontSectionTitle());
        barTitle.setForeground(ThemeManager.textPrimary());
        BarChartPanel barChart = new BarChartPanel(ThemeManager.primary(), false);
        Map<String, Double> statusMap = new LinkedHashMap<>();
        statusMap.put("Pending", (double) pending);
        statusMap.put("In Progress", (double) inProg);
        statusMap.put("Completed", (double) done);
        statusMap.put("Overdue", (double) overdue);
        barChart.setData(statusMap);
        barCard.add(barTitle, BorderLayout.NORTH);
        barCard.add(barChart, BorderLayout.CENTER);

        chartsRow.add(ringCard);
        chartsRow.add(barCard);
        body.add(chartsRow);
        body.add(Box.createVerticalStrut(14));

        // Bottom row: Upcoming Deadlines & Recent Activity Feed
        JPanel bottomRow = new JPanel(new GridLayout(1, 2, 12, 12));
        bottomRow.setOpaque(false);

        JPanel dueCard = StyledControls.createCard();
        dueCard.setLayout(new BorderLayout(8, 8));
        JLabel dueTitle = new JLabel("Upcoming & Overdue Deadlines");
        dueTitle.setFont(ThemeManager.fontSectionTitle());
        dueTitle.setForeground(ThemeManager.textPrimary());
        JPanel dueList = new JPanel();
        dueList.setLayout(new BoxLayout(dueList, BoxLayout.Y_AXIS));
        dueList.setOpaque(false);
        tasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDeadline() != null)
                .sorted(Comparator.comparing(Task::getDeadline))
                .limit(6)
                .forEach(t -> {
                    boolean late = t.getDeadline().isBefore(LocalDate.now());
                    JLabel row = new JLabel((late ? "[!] " : "• ") + t.getTitle() + "  (" + UiUtil.fmtDate(t.getDeadline()) + ")");
                    row.setFont(ThemeManager.fontBody());
                    row.setForeground(late ? ThemeManager.danger() : ThemeManager.textPrimary());
                    row.setBorder(new EmptyBorder(3, 0, 3, 0));
                    dueList.add(row);
                });
        if (dueList.getComponentCount() == 0) {
            dueList.add(StyledControls.createSubtitle("No open deadlines scheduled yet."));
        }
        dueCard.add(dueTitle, BorderLayout.NORTH);
        dueCard.add(dueList, BorderLayout.CENTER);

        JPanel feedCard = StyledControls.createCard();
        feedCard.setLayout(new BorderLayout(8, 8));
        JLabel feedTitle = new JLabel("Recent Activity Feed");
        feedTitle.setFont(ThemeManager.fontSectionTitle());
        feedTitle.setForeground(ThemeManager.textPrimary());
        JPanel feedList = new JPanel();
        feedList.setLayout(new BoxLayout(feedList, BoxLayout.Y_AXIS));
        feedList.setOpaque(false);
        List<ProjectHistoryEntry> recent = services.history.listForProjects(
                services.projects.getAccessibleProjectIds(currentUser), null);
        int limit = Math.min(6, recent.size());
        for (int i = 0; i < limit; i++) {
            ProjectHistoryEntry h = recent.get(i);
            JLabel row = new JLabel("• " + h.getTitle() + " — " + services.auth.getUserDisplayName(h.getActorUserId())
                    + " (" + UiUtil.fmtDateTime(h.getTimestamp()) + ")");
            row.setFont(ThemeManager.fontBody());
            row.setForeground(ThemeManager.textPrimary());
            row.setBorder(new EmptyBorder(3, 0, 3, 0));
            feedList.add(row);
        }
        if (feedList.getComponentCount() == 0) {
            feedList.add(StyledControls.createSubtitle("Actions taken across your projects will appear here."));
        }
        feedCard.add(feedTitle, BorderLayout.NORTH);
        feedCard.add(feedList, BorderLayout.CENTER);

        bottomRow.add(dueCard);
        bottomRow.add(feedCard);
        body.add(bottomRow);

        if (projects.isEmpty()) {
            body.add(Box.createVerticalStrut(14));
            body.add(StyledControls.createEmptyState("Clean Workspace Ready",
                    "No projects have been entered yet. Start by opening Projects to create your first research study, then add team members from the Team Directory."));
        }

        // Health summary strip
        if (!projects.isEmpty()) {
            long atRisk = projects.stream()
                    .filter(p -> services.projects.computeMetrics(p.getId()).getHealth() == ProjectHealth.AT_RISK)
                    .count();
            if (atRisk > 0) {
                JLabel warn = new JLabel("[X] " + atRisk + " project(s) are currently At Risk. Inspect Projects for transparent health reasons.");
                warn.setFont(ThemeManager.fontBodyBold());
                warn.setForeground(ThemeManager.danger());
                warn.setBorder(new EmptyBorder(12, 4, 0, 4));
                body.add(warn);
            }
        }

        JScrollPane sp = new JScrollPane(body);
        sp.setBorder(null);
        StyledControls.styleScrollBars(sp, ThemeManager.bgApp());
        add(sp, BorderLayout.CENTER);
        revalidate();
        repaint();
    }
}
