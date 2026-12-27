package ui;

import model.Expense;
import model.ExpenseCategory;
import model.ExpenseStatus;
import model.ResearchProject;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.charts.BarChartPanel;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Budget & Expense Management panel with Java2D category spending chart,
 * positive-value validation, approval workflow, and threshold warnings.
 */
public class BudgetPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Runnable onGlobalRefresh;
    private final JPanel body = new JPanel(new BorderLayout(12, 12));

    public BudgetPanel(ServiceRegistry services, User currentUser, Runnable onGlobalRefresh) {
        this.services = services;
        this.currentUser = currentUser;
        this.onGlobalRefresh = onGlobalRefresh;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(StyledControls.createPageTitle("Budget & Expenses"));
        titles.add(StyledControls.createSubtitle("Track allocations, approved vs. recorded expenditures, and threshold alerts."));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        if (currentUser.getPermissions().canRecordExpense()) {
            JButton btnRec = StyledControls.createButton("+ Record Expense", StyledControls.ButtonVariant.PRIMARY);
            btnRec.addActionListener(e -> openRecordDialog());
            controls.add(btnRec);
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

        List<ResearchProject> projects = services.projects.getAccessibleProjects(currentUser);
        List<Expense> expenses = services.budget.listAccessibleExpenses(currentUser);

        double allocated = 0, recorded = 0, approved = 0;
        boolean hasUsd = false, hasEtb = false;
        for (ResearchProject p : projects) {
            if ("ETB".equalsIgnoreCase(p.getCurrency())) hasEtb = true;
            else hasUsd = true;
            allocated += p.getBudget();
            recorded += services.projects.computeMetrics(p.getId()).getTotalRecordedSpend();
            approved += services.projects.computeMetrics(p.getId()).getTotalApprovedSpend();
        }
        String kpiCurrency = (hasEtb && !hasUsd) ? "ETB" : (hasUsd && !hasEtb ? "USD" : UiUtil.getDefaultCurrency());
        boolean mixedCurrencies = hasUsd && hasEtb;
        String mixedHint = mixedCurrencies ? " (mixed USD/ETB)" : "";
        double remaining = allocated - approved;
        int utilPct = allocated <= 0 ? 0 : (int) Math.round((approved * 100.0) / allocated);

        JPanel north = new JPanel(new BorderLayout(12, 12));
        north.setOpaque(false);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 12));
        kpis.setOpaque(false);
        kpis.add(StyledControls.createKpiCard("Allocated Budget",
                mixedCurrencies ? "Multi" : UiUtil.fmtCurrency(allocated, kpiCurrency),
                projects.size() + " project(s)" + mixedHint, ThemeManager.textPrimary()));
        kpis.add(StyledControls.createKpiCard("Recorded Spend",
                mixedCurrencies ? "See table" : UiUtil.fmtCurrency(recorded, kpiCurrency),
                expenses.size() + " expense(s)" + mixedHint, ThemeManager.textPrimary()));
        kpis.add(StyledControls.createKpiCard("Approved Spend",
                mixedCurrencies ? "See table" : UiUtil.fmtCurrency(approved, kpiCurrency),
                mixedCurrencies ? "View per project" : utilPct + "% utilized",
                utilPct > 100 ? ThemeManager.danger() : (utilPct >= 80 ? ThemeManager.warning() : ThemeManager.success())));
        kpis.add(StyledControls.createKpiCard("Remaining Budget",
                mixedCurrencies ? "Per project" : UiUtil.fmtCurrency(remaining, kpiCurrency),
                mixedCurrencies ? "USD & ETB tracked" : (remaining < 0 ? "[!] Over budget" : "Available balance"),
                remaining < 0 && !mixedCurrencies ? ThemeManager.danger() : ThemeManager.primary()));

        JPanel chartCard = StyledControls.createCard();
        chartCard.setLayout(new BorderLayout(6, 6));
        JLabel cTitle = new JLabel("Approved Spending by Category" + (mixedCurrencies ? " (" + kpiCurrency + " projects)" : ""));
        cTitle.setFont(ThemeManager.fontSectionTitle());
        cTitle.setForeground(ThemeManager.textPrimary());
        BarChartPanel bar = new BarChartPanel(ThemeManager.success(), true);
        bar.setCurrencyCode(kpiCurrency);
        Map<ExpenseCategory, Double> chartCatMap;
        if (mixedCurrencies) {
            chartCatMap = new java.util.EnumMap<>(ExpenseCategory.class);
            for (Expense e : expenses) {
                if (e.getStatus() != ExpenseStatus.APPROVED) continue;
                ResearchProject p = services.projects.findById(e.getProjectId());
                String cur = p == null ? "USD" : p.getCurrency();
                if (kpiCurrency.equalsIgnoreCase(cur)) {
                    chartCatMap.put(e.getCategory(), chartCatMap.getOrDefault(e.getCategory(), 0.0) + e.getAmount());
                }
            }
        } else {
            chartCatMap = services.budget.getApprovedSpendByCategory(currentUser, null);
        }
        Map<String, Double> chartData = new LinkedHashMap<>();
        for (Map.Entry<ExpenseCategory, Double> e : chartCatMap.entrySet()) {
            chartData.put(e.getKey().getDisplayName(), e.getValue());
        }
        bar.setData(chartData);
        chartCard.add(cTitle, BorderLayout.NORTH);
        chartCard.add(bar, BorderLayout.CENTER);
        chartCard.setPreferredSize(new Dimension(0, 175));

        north.add(kpis, BorderLayout.NORTH);
        north.add(chartCard, BorderLayout.CENTER);
        body.add(north, BorderLayout.NORTH);

        if (expenses.isEmpty()) {
            body.add(StyledControls.createEmptyState("No expenses recorded yet",
                    "Record equipment, reagent, travel, or software costs to track budget utilization."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Project", "Date", "Category", "Description", "Amount", "Status", "Recorded By"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (Expense e : expenses) {
                ResearchProject p = services.projects.findById(e.getProjectId());
                String cur = p == null ? UiUtil.getDefaultCurrency() : p.getCurrency();
                model.addRow(new Object[]{
                        p == null ? "" : p.getCode(), UiUtil.fmtDate(e.getDate()),
                        e.getCategory().getDisplayName(), e.getDescription(),
                        UiUtil.fmtCurrency(e.getAmount(), cur), e.getStatus().toString(),
                        services.auth.getUserDisplayName(e.getRecordedByUserId())
                });
            }
            JTable table = new JTable(model);
            StyledControls.styleTable(table);
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            actions.setOpaque(false);
            if (currentUser.getPermissions().canApproveExpenses()) {
                JButton btnApprove = StyledControls.createButton("Approve Selected", StyledControls.ButtonVariant.PRIMARY);
                JButton btnReject = StyledControls.createButton("Reject Selected", StyledControls.ButtonVariant.DESTRUCTIVE);
                btnApprove.addActionListener(e -> reviewSelected(table, expenses, ExpenseStatus.APPROVED));
                btnReject.addActionListener(e -> reviewSelected(table, expenses, ExpenseStatus.REJECTED));
                actions.add(btnApprove);
                actions.add(btnReject);
            }
            body.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
            body.add(actions, BorderLayout.SOUTH);
        }
        body.revalidate();
        body.repaint();
    }

    private void reviewSelected(JTable table, List<Expense> expenses, ExpenseStatus status) {
        if (table.getSelectedRow() < 0) { UiUtil.showError(this, "Select an expense row first."); return; }
        Expense ex = expenses.get(table.getSelectedRow());
        String notes = JOptionPane.showInputDialog(this, "Optional review notes:", "");
        try {
            services.budget.reviewExpense(currentUser, ex.getId(), status, notes);
            onGlobalRefresh.run();
        } catch (AppException err) {
            UiUtil.showError(this, err.getMessage());
        }
    }

    private void openRecordDialog() {
        List<ResearchProject> writable = new ArrayList<>();
        for (ResearchProject p : services.projects.getAccessibleProjects(currentUser)) {
            if (!p.isArchived()) writable.add(p);
        }
        if (writable.isEmpty()) {
            UiUtil.showError(this, "Create an active project first.");
            return;
        }
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Record Expense",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(ThemeManager.bgSurface());
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        JComboBox<ResearchProject> cbProj = StyledControls.createComboBox(writable.toArray(new ResearchProject[0]));
        JComboBox<ExpenseCategory> cbCat = StyledControls.createComboBox(ExpenseCategory.values());
        JTextField txtDesc = StyledControls.createTextField(20);
        JTextField txtDate = StyledControls.createTextField(14);
        txtDate.setText(LocalDate.now().toString());
        JTextField txtAmt = StyledControls.createTextField(14);

        ResearchProject initialProj = (ResearchProject) cbProj.getSelectedItem();
        JLabel lblAmt = StyledControls.createFieldLabel(
                "Amount (" + (initialProj == null ? UiUtil.getDefaultCurrency() : initialProj.getCurrency()) + ") *");
        cbProj.addActionListener(e -> {
            ResearchProject sel = (ResearchProject) cbProj.getSelectedItem();
            lblAmt.setText("Amount (" + (sel == null ? UiUtil.getDefaultCurrency() : sel.getCurrency()) + ") *");
        });

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(form, g, r++, "Project *", cbProj);
        addRow(form, g, r++, "Category *", cbCat);
        addRow(form, g, r++, "Description *", txtDesc);
        addRow(form, g, r++, "Date (YYYY-MM-DD) *", txtDate);
        g.gridx = 0; g.gridy = r; g.weightx = 0.34;
        form.add(lblAmt, g);
        g.gridx = 1; g.weightx = 0.66;
        form.add(txtAmt, g);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton cancel = StyledControls.createButton("Cancel", StyledControls.ButtonVariant.SECONDARY);
        JButton save = StyledControls.createButton("Save Expense", StyledControls.ButtonVariant.PRIMARY);
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                ResearchProject p = (ResearchProject) cbProj.getSelectedItem();
                double amt = Double.parseDouble(txtAmt.getText().trim());
                services.budget.recordExpense(currentUser, p.getId(), (ExpenseCategory) cbCat.getSelectedItem(),
                        txtDesc.getText(), UiUtil.parseDateOrNull(txtDate.getText()), amt);
                dlg.dispose();
                onGlobalRefresh.run();
            } catch (NumberFormatException nfe) {
                UiUtil.showError(dlg, "Please enter a valid positive numeric amount.");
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
        dlg.setMinimumSize(new Dimension(480, 340));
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
