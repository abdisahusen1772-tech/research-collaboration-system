package ui;

import model.Document;
import model.DocumentCategory;
import model.DocumentVersion;
import model.ResearchProject;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Document management with genuine NIO physical file archiving (Files.copy),
 * multi-version history inspection, Desktop opening, and safe non-destructive restoration.
 */
public class DocumentsPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Runnable onGlobalRefresh;
    private final JPanel body = new JPanel(new BorderLayout());

    public DocumentsPanel(ServiceRegistry services, User currentUser, Runnable onGlobalRefresh) {
        this.services = services;
        this.currentUser = currentUser;
        this.onGlobalRefresh = onGlobalRefresh;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel top = new JPanel(new BorderLayout(10, 8));
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(StyledControls.createPageTitle("Documents & Version History"));
        titles.add(StyledControls.createSubtitle("Previous physical files are archived safely via java.nio.file.Files.copy on every update."));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        if (currentUser.getPermissions().canManageDocuments()) {
            JButton btnReg = StyledControls.createButton("+ Register Document", StyledControls.ButtonVariant.PRIMARY);
            btnReg.addActionListener(e -> openRegisterDialog());
            controls.add(btnReg);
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
        List<Document> docs = services.documents.listAccessibleDocuments(currentUser);
        if (docs.isEmpty()) {
            body.add(StyledControls.createEmptyState("No documents registered yet",
                    "Register protocols, datasets, reports, or papers to archive physical file snapshots."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Project", "Title", "Category", "Version", "Physical Backup", "Last Updated"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (Document d : docs) {
                ResearchProject p = services.projects.findById(d.getProjectId());
                DocumentVersion latest = d.getLatestVersion();
                model.addRow(new Object[]{
                        p == null ? "" : p.getCode(),
                        d.getTitle(),
                        d.getCategory().getDisplayName(),
                        "v" + d.getCurrentVersionNumber(),
                        latest != null && latest.isPhysicalBackupCreated() ? "[+] Archived" : "[!] Metadata only",
                        UiUtil.fmtDateTime(d.getUpdatedAt())
                });
            }
            JTable table = new JTable(model);
            StyledControls.styleTable(table);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 8));
            actions.setOpaque(false);
            JButton btnHist = StyledControls.createButton("Version History / Restore", StyledControls.ButtonVariant.PRIMARY);
            JButton btnUpd = StyledControls.createButton("Upload New Version", StyledControls.ButtonVariant.SECONDARY);

            btnHist.addActionListener(e -> {
                if (table.getSelectedRow() < 0) { UiUtil.showError(this, "Select a document first."); return; }
                openHistoryDialog(docs.get(table.getSelectedRow()));
            });
            btnUpd.addActionListener(e -> {
                if (table.getSelectedRow() < 0) { UiUtil.showError(this, "Select a document first."); return; }
                openNewVersionDialog(docs.get(table.getSelectedRow()));
            });

            actions.add(btnHist);
            if (currentUser.getPermissions().canManageDocuments()) actions.add(btnUpd);
            body.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
            body.add(actions, BorderLayout.SOUTH);
        }
        body.revalidate();
        body.repaint();
    }

    private void openRegisterDialog() {
        List<ResearchProject> writable = new ArrayList<>();
        for (ResearchProject p : services.projects.getAccessibleProjects(currentUser)) {
            if (!p.isArchived()) writable.add(p);
        }
        if (writable.isEmpty()) {
            UiUtil.showError(this, "Create an active project first.");
            return;
        }
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Register Research Document",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(ThemeManager.bgSurface());
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        JComboBox<ResearchProject> cbProj = StyledControls.createComboBox(writable.toArray(new ResearchProject[0]));
        JTextField txtTitle = StyledControls.createTextField(22);
        JTextField txtDesc = StyledControls.createTextField(22);
        JComboBox<DocumentCategory> cbCat = StyledControls.createComboBox(DocumentCategory.values());
        JTextField txtPath = StyledControls.createTextField(18);
        JButton btnBrowse = StyledControls.createButton("Browse...", StyledControls.ButtonVariant.SECONDARY);
        btnBrowse.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            if (fc.showOpenDialog(dlg) == JFileChooser.APPROVE_OPTION) {
                txtPath.setText(fc.getSelectedFile().getAbsolutePath());
            }
        });
        JPanel pathRow = new JPanel(new BorderLayout(6, 0));
        pathRow.setOpaque(false);
        pathRow.add(txtPath, BorderLayout.CENTER);
        pathRow.add(btnBrowse, BorderLayout.EAST);
        JTextField txtNotes = StyledControls.createTextField(22);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(form, g, r++, "Project *", cbProj);
        addRow(form, g, r++, "Document Title *", txtTitle);
        addRow(form, g, r++, "Description", txtDesc);
        addRow(form, g, r++, "Category *", cbCat);
        addRow(form, g, r++, "Local File Path", pathRow);
        addRow(form, g, r, "Initial Version Notes", txtNotes);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton cancel = StyledControls.createButton("Cancel", StyledControls.ButtonVariant.SECONDARY);
        JButton save = StyledControls.createButton("Register Document", StyledControls.ButtonVariant.PRIMARY);
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                ResearchProject p = (ResearchProject) cbProj.getSelectedItem();
                Document doc = services.documents.registerDocument(currentUser, p.getId(), txtTitle.getText(),
                        txtDesc.getText(), (DocumentCategory) cbCat.getSelectedItem(), txtPath.getText(), txtNotes.getText());
                DocumentVersion v1 = doc.getLatestVersion();
                UiUtil.showSuccess(dlg, "Registered '" + doc.getTitle() + "' (v1).\n" + v1.getBackupNote());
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
        dlg.setMinimumSize(new Dimension(560, 390));
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void openNewVersionDialog(Document doc) {
        JFileChooser fc = new JFileChooser();
        String path = "";
        int pick = fc.showOpenDialog(this);
        if (pick == JFileChooser.APPROVE_OPTION) {
            path = fc.getSelectedFile().getAbsolutePath();
        }
        String notes = JOptionPane.showInputDialog(this,
                "Describe changes in v" + (doc.getCurrentVersionNumber() + 1) + ":", "");
        if (notes == null) return;
        try {
            DocumentVersion v = services.documents.addNewVersion(currentUser, doc.getId(), path, notes);
            UiUtil.showSuccess(this, "Saved v" + v.getVersionNumber() + ".\n" + v.getBackupNote());
            onGlobalRefresh.run();
        } catch (AppException ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void openHistoryDialog(Document doc) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Version History — " + doc.getTitle(), java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(ThemeManager.bgApp());
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        String[] cols = {"Version", "File Name", "Physical Backup", "Size", "Updated By", "Timestamp", "Change Notes"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        List<DocumentVersion> versions = doc.getVersions();
        for (DocumentVersion v : versions) {
            model.addRow(new Object[]{
                    "v" + v.getVersionNumber(),
                    v.getOriginalFileName(),
                    v.isPhysicalBackupCreated() ? "[+] Backed up" : "[!] " + v.getBackupNote(),
                    v.getFileSizeBytes() + " B",
                    services.auth.getUserDisplayName(v.getUpdatedByUserId()),
                    UiUtil.fmtDateTime(v.getUpdatedAt()),
                    v.getChangeNotes()
            });
        }
        JTable table = new JTable(model);
        StyledControls.styleTable(table);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton btnOpen = StyledControls.createButton("Open File", StyledControls.ButtonVariant.SECONDARY);
        JButton btnRestore = StyledControls.createButton("Restore as New Version", StyledControls.ButtonVariant.PRIMARY);
        JButton btnClose = StyledControls.createButton("Close", StyledControls.ButtonVariant.GHOST);

        btnOpen.addActionListener(e -> {
            if (table.getSelectedRow() < 0) return;
            int vNum = versions.get(table.getSelectedRow()).getVersionNumber();
            try {
                services.documents.openVersionFile(currentUser, doc.getId(), vNum);
            } catch (AppException ex) {
                UiUtil.showError(dlg, ex.getMessage());
            }
        });
        btnRestore.addActionListener(e -> {
            if (table.getSelectedRow() < 0) return;
            int vNum = versions.get(table.getSelectedRow()).getVersionNumber();
            if (!UiUtil.confirm(dlg, "Restore Version?",
                    "Restore v" + vNum + " as a NEW version without overwriting history?")) return;
            try {
                DocumentVersion nv = services.documents.restoreVersion(currentUser, doc.getId(), vNum);
                UiUtil.showSuccess(dlg, nv.getBackupNote());
                dlg.dispose();
                onGlobalRefresh.run();
            } catch (AppException ex) {
                UiUtil.showError(dlg, ex.getMessage());
            }
        });
        btnClose.addActionListener(e -> dlg.dispose());

        btns.add(btnOpen);
        if (currentUser.getPermissions().canManageDocuments()) btns.add(btnRestore);
        btns.add(btnClose);

        root.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
        root.add(btns, BorderLayout.SOUTH);
        dlg.setContentPane(root);
        dlg.setSize(820, 420);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void addRow(JPanel panel, GridBagConstraints g, int row, String label, java.awt.Component comp) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.3;
        panel.add(StyledControls.createFieldLabel(label), g);
        g.gridx = 1; g.weightx = 0.7;
        panel.add(comp, g);
    }
}
