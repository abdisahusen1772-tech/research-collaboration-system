package ui;

import model.ProjectHistoryEntry;
import model.ResearchProject;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.util.List;

/**
 * Exports pure-Java CSV task/budget reports and formatted HTML research dossiers,
 * displays the chronological audit history, and supports manual .ser backups.
 */
public class ReportsPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;

    private final JComboBox<ResearchProject> cbProject = new JComboBox<>();
    private final JPanel body = new JPanel(new BorderLayout(12, 12));

    public ReportsPanel(ServiceRegistry services, User currentUser) {
        this.services = services;
        this.currentUser = currentUser;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel head = new JPanel(new GridLayout(2, 1));
        head.setOpaque(false);
        head.add(StyledControls.createPageTitle("Reports, Exports & Audit History"));
        head.add(StyledControls.createSubtitle("Export CSV spreadsheets, formatted HTML research dossiers, and workspace backups."));
        add(head, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        body.removeAll();
        body.setOpaque(false);

        cbProject.removeAllItems();
        for (ResearchProject p : services.projects.getAccessibleProjects(currentUser)) {
            cbProject.addItem(p);
        }
        StyledControls.styleComboBox(cbProject);

        JPanel exportCard = StyledControls.createCard();
        exportCard.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        exportCard.add(StyledControls.createFieldLabel("Project for HTML Dossier:"));
        exportCard.add(cbProject);

        JButton btnDossier = StyledControls.createButton("Export HTML Dossier", StyledControls.ButtonVariant.PRIMARY);
        JButton btnTasksCsv = StyledControls.createButton("Export Tasks CSV", StyledControls.ButtonVariant.SECONDARY);
        JButton btnBudgetCsv = StyledControls.createButton("Export Budget CSV", StyledControls.ButtonVariant.SECONDARY);
        JButton btnBackup = StyledControls.createButton("Create Backup", StyledControls.ButtonVariant.SECONDARY);

        btnDossier.addActionListener(e -> {
            ResearchProject p = (ResearchProject) cbProject.getSelectedItem();
            if (p == null) { UiUtil.showError(this, "Create a project first."); return; }
            Path out = chooseSavePath(p.getCode() + "-dossier.html");
            if (out == null) return;
            try {
                services.reports.exportHtmlDossier(currentUser, p.getId(), out);
                UiUtil.showSuccess(this, "Exported HTML dossier to:\n" + out);
            } catch (AppException ex) { UiUtil.showError(this, ex.getMessage()); }
        });
        btnTasksCsv.addActionListener(e -> {
            Path out = chooseSavePath("research-tasks.csv");
            if (out == null) return;
            try {
                services.reports.exportTasksCsv(currentUser, null, out);
                UiUtil.showSuccess(this, "Exported tasks CSV to:\n" + out);
            } catch (AppException ex) { UiUtil.showError(this, ex.getMessage()); }
        });
        btnBudgetCsv.addActionListener(e -> {
            Path out = chooseSavePath("research-budget.csv");
            if (out == null) return;
            try {
                services.reports.exportBudgetCsv(currentUser, null, out);
                UiUtil.showSuccess(this, "Exported budget CSV to:\n" + out);
            } catch (AppException ex) { UiUtil.showError(this, ex.getMessage()); }
        });
        btnBackup.addActionListener(e -> {
            try {
                Path b = services.store.createBackup("manual");
                UiUtil.showSuccess(this, "Backup saved successfully:\n" + b);
            } catch (AppException ex) { UiUtil.showError(this, ex.getMessage()); }
        });

        exportCard.add(btnDossier);
        exportCard.add(btnTasksCsv);
        exportCard.add(btnBudgetCsv);
        if (currentUser.getPermissions().canManageProjects()) exportCard.add(btnBackup);

        List<ProjectHistoryEntry> hist = services.history.listForProjects(
                services.projects.getAccessibleProjectIds(currentUser), null);
        String[] cols = {"Timestamp", "Project", "Action", "Actor", "Details"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (ProjectHistoryEntry h : hist) {
            ResearchProject p = services.projects.findById(h.getProjectId());
            model.addRow(new Object[]{
                    UiUtil.fmtDateTime(h.getTimestamp()),
                    p == null ? "" : p.getCode(),
                    h.getTitle(),
                    services.auth.getUserDisplayName(h.getActorUserId()),
                    h.getDetails()
            });
        }
        JTable table = new JTable(model);
        StyledControls.styleTable(table);

        body.add(exportCard, BorderLayout.NORTH);
        body.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
        body.revalidate();
        body.repaint();
    }

    private Path chooseSavePath(String defaultFile) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File(defaultFile));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            return fc.getSelectedFile().toPath();
        }
        return null;
    }
}
