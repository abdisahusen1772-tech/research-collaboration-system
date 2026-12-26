package ui;

import model.CommentTargetType;
import model.QuantitativeMeasurement;
import model.ResearchActivity;
import model.ResearchProject;
import model.ResearchTemplate;
import model.User;
import model.VerificationStatus;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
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
import java.util.List;

/**
 * Research Activities, Results, Supervisor Verification, and Reusable Protocol Templates.
 */
public class ResearchPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Runnable onGlobalRefresh;

    private final JPanel activitiesTab = new JPanel(new BorderLayout(8, 8));
    private final JPanel templatesTab = new JPanel(new BorderLayout(8, 8));

    public ResearchPanel(ServiceRegistry services, User currentUser, Runnable onGlobalRefresh) {
        this.services = services;
        this.currentUser = currentUser;
        this.onGlobalRefresh = onGlobalRefresh;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel head = new JPanel(new GridLayout(2, 1));
        head.setOpaque(false);
        head.add(StyledControls.createPageTitle("Research Activities & Protocol Templates"));
        head.add(StyledControls.createSubtitle("Log experiments, build reusable templates, submit measurements, and verify results."));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeManager.fontBodyBold());
        tabs.addTab("Activities & Results", activitiesTab);
        tabs.addTab("Protocol Templates", templatesTab);

        add(head, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        buildActivitiesTab();
        buildTemplatesTab();
    }

    private void buildActivitiesTab() {
        activitiesTab.removeAll();
        activitiesTab.setBackground(ThemeManager.bgApp());
        List<ResearchActivity> list = services.research.listAccessibleActivities(currentUser);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        top.setOpaque(false);
        if (currentUser.getPermissions().canSubmitResearch()) {
            JButton btnLog = StyledControls.createButton("+ Log Research Activity", StyledControls.ButtonVariant.PRIMARY);
            btnLog.addActionListener(e -> openActivityDialog(null));
            top.add(btnLog);
        }
        activitiesTab.add(top, BorderLayout.NORTH);

        if (list.isEmpty()) {
            activitiesTab.add(StyledControls.createEmptyState("No research activities logged yet",
                    "Record an experiment or literature review, optionally pre-filled from a Protocol Template."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Project", "Date", "Title", "Methodology", "Researcher", "Result", "Verification"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (ResearchActivity a : list) {
                ResearchProject p = services.projects.findById(a.getProjectId());
                String res = a.getResult() == null ? "—" : a.getResult().getSummary();
                String ver = a.getResult() == null ? "No Result" : a.getResult().getVerificationStatus().toString();
                model.addRow(new Object[]{
                        p == null ? "" : p.getCode(),
                        UiUtil.fmtDate(a.getDate()),
                        a.getTitle(),
                        a.getMethodology(),
                        services.auth.getUserDisplayName(a.getResearcherId()),
                        res, ver
                });
            }
            JTable table = new JTable(model);
            StyledControls.styleTable(table);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 8));
            actions.setOpaque(false);
            JButton btnDiscuss = StyledControls.createButton("Discussion", StyledControls.ButtonVariant.SECONDARY);
            btnDiscuss.addActionListener(e -> {
                if (table.getSelectedRow() < 0) { UiUtil.showError(this, "Select an activity row first."); return; }
                ResearchActivity a = list.get(table.getSelectedRow());
                ResearchProject p = services.projects.findById(a.getProjectId());
                new CommentDialog(SwingUtilities.getWindowAncestor(this), services, currentUser,
                        a.getProjectId(), CommentTargetType.ACTIVITY, a.getId(), a.getTitle(),
                        p != null && p.isArchived(), onGlobalRefresh).setVisible(true);
            });
            actions.add(btnDiscuss);

            if (currentUser.getPermissions().canSubmitResearch()) {
                JButton btnRes = StyledControls.createButton("Submit / Update Result", StyledControls.ButtonVariant.SECONDARY);
                btnRes.addActionListener(e -> {
                    if (table.getSelectedRow() < 0) { UiUtil.showError(this, "Select an activity row first."); return; }
                    openResultDialog(list.get(table.getSelectedRow()));
                });
                actions.add(btnRes);
            }
            if (currentUser.getPermissions().canVerifyResearch()) {
                JButton btnVerify = StyledControls.createButton("Supervisor Verify", StyledControls.ButtonVariant.PRIMARY);
                btnVerify.addActionListener(e -> {
                    if (table.getSelectedRow() < 0) { UiUtil.showError(this, "Select an activity row first."); return; }
                    openVerifyDialog(list.get(table.getSelectedRow()));
                });
                actions.add(btnVerify);
            }

            activitiesTab.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
            activitiesTab.add(actions, BorderLayout.SOUTH);
        }
        activitiesTab.revalidate();
        activitiesTab.repaint();
    }

    private void buildTemplatesTab() {
        templatesTab.removeAll();
        templatesTab.setBackground(ThemeManager.bgApp());
        List<ResearchTemplate> list = services.research.listTemplates();

        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        top.setOpaque(false);
        if (currentUser.getPermissions().canSubmitResearch()) {
            JButton btnNew = StyledControls.createButton("+ Create Template", StyledControls.ButtonVariant.PRIMARY);
            btnNew.addActionListener(e -> openTemplateDialog());
            top.add(btnNew);
        }
        templatesTab.add(top, BorderLayout.NORTH);

        if (list.isEmpty()) {
            templatesTab.add(StyledControls.createEmptyState("No protocol templates yet",
                    "Create reusable templates (Lab Experiment, Literature Review, Data Collection, Proposal, Sample Analysis, or General) to standardize future activities."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Name", "Category", "Objective", "Methodology", "Created By"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (ResearchTemplate t : list) {
                model.addRow(new Object[]{
                        t.getName(), t.getCategory(), t.getObjective(), t.getMethodology(),
                        services.auth.getUserDisplayName(t.getCreatedByUserId())
                });
            }
            JTable table = new JTable(model);
            StyledControls.styleTable(table);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 8));
            actions.setOpaque(false);
            if (currentUser.getPermissions().canSubmitResearch()) {
                JButton btnUse = StyledControls.createButton("Use Template for Activity", StyledControls.ButtonVariant.PRIMARY);
                btnUse.addActionListener(e -> {
                    if (table.getSelectedRow() < 0) { UiUtil.showError(this, "Select a template row first."); return; }
                    openActivityDialog(list.get(table.getSelectedRow()));
                });
                actions.add(btnUse);
            }
            if (currentUser.getPermissions().canManageProjects()) {
                JButton btnDel = StyledControls.createButton("Delete Template", StyledControls.ButtonVariant.DESTRUCTIVE);
                btnDel.addActionListener(e -> {
                    if (table.getSelectedRow() < 0) return;
                    ResearchTemplate t = list.get(table.getSelectedRow());
                    if (!UiUtil.confirm(this, "Delete Template?", "Delete protocol template '" + t.getName() + "'?")) return;
                    try {
                        services.research.deleteTemplate(currentUser, t.getId());
                        onGlobalRefresh.run();
                    } catch (AppException ex) {
                        UiUtil.showError(this, ex.getMessage());
                    }
                });
                actions.add(btnDel);
            }
            templatesTab.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
            templatesTab.add(actions, BorderLayout.SOUTH);
        }
        templatesTab.revalidate();
        templatesTab.repaint();
    }

    private void openTemplateDialog() {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Create Protocol Template",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(ThemeManager.bgSurface());
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        JTextField txtName = StyledControls.createTextField(22);
        JComboBox<String> cbCat = StyledControls.createComboBox(new String[]{
                "Laboratory Experiment", "Literature Review", "Data Collection",
                "Research Proposal", "Sample Analysis", "General Research Activity"});
        JTextField txtDesc = StyledControls.createTextField(22);
        JTextField txtObj = StyledControls.createTextField(22);
        JTextField txtQ = StyledControls.createTextField(22);
        JTextField txtMeth = StyledControls.createTextField(22);
        JTextField txtMat = StyledControls.createTextField(22);
        JTextArea txtProc = StyledControls.createTextArea(3, 22);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(form, g, r++, "Template Name *", txtName);
        addRow(form, g, r++, "Category", cbCat);
        addRow(form, g, r++, "Description", txtDesc);
        addRow(form, g, r++, "Objective", txtObj);
        addRow(form, g, r++, "Research Question", txtQ);
        addRow(form, g, r++, "Methodology", txtMeth);
        addRow(form, g, r++, "Materials / Resources", txtMat);
        addRow(form, g, r, "Procedure Steps", StyledControls.wrapScroll(txtProc));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton cancel = StyledControls.createButton("Cancel", StyledControls.ButtonVariant.SECONDARY);
        JButton save = StyledControls.createButton("Save Template", StyledControls.ButtonVariant.PRIMARY);
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                services.research.createTemplate(currentUser, txtName.getText(), (String) cbCat.getSelectedItem(),
                        txtDesc.getText(), txtObj.getText(), txtQ.getText(), txtMeth.getText(), txtMat.getText(),
                        txtProc.getText(), "", "", "");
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

    private void openActivityDialog(ResearchTemplate template) {
        List<ResearchProject> writable = new ArrayList<>();
        for (ResearchProject p : services.projects.getAccessibleProjects(currentUser)) {
            if (!p.isArchived()) writable.add(p);
        }
        if (writable.isEmpty()) {
            UiUtil.showError(this, "Create an active project first.");
            return;
        }
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                template == null ? "Log Research Activity" : "New Activity from " + template.getName(),
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(ThemeManager.bgSurface());
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        JComboBox<ResearchProject> cbProj = StyledControls.createComboBox(writable.toArray(new ResearchProject[0]));
        JTextField txtTitle = StyledControls.createTextField(22);
        JTextField txtDate = StyledControls.createTextField(14);
        txtDate.setText(LocalDate.now().toString());
        JTextArea txtDesc = StyledControls.createTextArea(2, 22);
        JTextArea txtMeth = StyledControls.createTextArea(2, 22);
        JTextArea txtObs = StyledControls.createTextArea(2, 22);
        JTextField txtResult = StyledControls.createTextField(22);
        JTextField txtMetric = StyledControls.createTextField(22);

        if (template != null) {
            txtDesc.setText("Objective: " + template.getObjective() + "\n" + template.getProcedure());
            txtMeth.setText(template.getMethodology());
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(form, g, r++, "Project *", cbProj);
        addRow(form, g, r++, "Activity Title *", txtTitle);
        addRow(form, g, r++, "Date (YYYY-MM-DD) *", txtDate);
        addRow(form, g, r++, "Description", StyledControls.wrapScroll(txtDesc));
        addRow(form, g, r++, "Methodology", StyledControls.wrapScroll(txtMeth));
        addRow(form, g, r++, "Observations", StyledControls.wrapScroll(txtObs));
        addRow(form, g, r++, "Initial Result Summary", txtResult);
        addRow(form, g, r, "Metric (Label=Val Unit)", txtMetric);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton cancel = StyledControls.createButton("Cancel", StyledControls.ButtonVariant.SECONDARY);
        JButton save = StyledControls.createButton("Save Activity", StyledControls.ButtonVariant.PRIMARY);
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                ResearchProject p = (ResearchProject) cbProj.getSelectedItem();
                List<QuantitativeMeasurement> meas = parseMeasurement(txtMetric.getText());
                services.research.createActivity(currentUser, p.getId(), template == null ? null : template.getId(),
                        txtTitle.getText(), txtDesc.getText(), txtMeth.getText(), txtObs.getText(),
                        UiUtil.parseDateOrNull(txtDate.getText()), txtResult.getText(), meas);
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
        dlg.setMinimumSize(new Dimension(560, 500));
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void openResultDialog(ResearchActivity a) {
        String summary = JOptionPane.showInputDialog(this, "Enter result summary:",
                a.getResult() == null ? "" : a.getResult().getSummary());
        if (summary == null) return;
        String metric = JOptionPane.showInputDialog(this, "Optional quantitative reading (e.g. Yield=92.4 %):", "");
        try {
            services.research.submitOrUpdateResult(currentUser, a.getId(), summary, parseMeasurement(metric));
            onGlobalRefresh.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void openVerifyDialog(ResearchActivity a) {
        VerificationStatus chosen = (VerificationStatus) JOptionPane.showInputDialog(this,
                "Review decision for '" + a.getTitle() + "':", "Supervisor Verification",
                JOptionPane.PLAIN_MESSAGE, null,
                new VerificationStatus[]{VerificationStatus.VERIFIED, VerificationStatus.NEEDS_REVISION},
                VerificationStatus.VERIFIED);
        if (chosen == null) return;
        String feedback = JOptionPane.showInputDialog(this, "Supervisor feedback notes:", "");
        try {
            services.research.verifyResult(currentUser, a.getId(), chosen, feedback);
            onGlobalRefresh.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private List<QuantitativeMeasurement> parseMeasurement(String raw) {
        List<QuantitativeMeasurement> list = new ArrayList<>();
        if (raw == null || !raw.contains("=")) return list;
        String[] parts = raw.split("=", 2);
        String label = parts[0].trim();
        String[] valParts = parts[1].trim().split("\\s+", 2);
        list.add(new QuantitativeMeasurement(label, valParts[0], valParts.length > 1 ? valParts[1] : ""));
        return list;
    }

    private void addRow(JPanel panel, GridBagConstraints g, int row, String label, java.awt.Component comp) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.32;
        panel.add(StyledControls.createFieldLabel(label), g);
        g.gridx = 1; g.weightx = 0.68;
        panel.add(comp, g);
    }
}
