package ui;

import model.LabResource;
import model.ResearchProject;
import model.ResourceCategory;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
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
import java.util.List;

/**
 * Simple Lab Resource & Inventory tracking panel with low-stock and expiration alerts.
 */
public class ResourcesPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Runnable onGlobalRefresh;
    private final JPanel body = new JPanel(new BorderLayout());

    public ResourcesPanel(ServiceRegistry services, User currentUser, Runnable onGlobalRefresh) {
        this.services = services;
        this.currentUser = currentUser;
        this.onGlobalRefresh = onGlobalRefresh;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(StyledControls.createPageTitle("Lab Resources & Inventory"));
        titles.add(StyledControls.createSubtitle("Track consumables, reagents, samples, and equipment with low-stock and expiration alerts."));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        if (currentUser.getPermissions().canManageResources()) {
            JButton btnAdd = StyledControls.createButton("+ Add Resource", StyledControls.ButtonVariant.PRIMARY);
            btnAdd.addActionListener(e -> openAddDialog());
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
        List<LabResource> list = services.resources.listAccessibleResources(currentUser);
        if (list.isEmpty()) {
            body.add(StyledControls.createEmptyState("No lab resources tracked yet",
                    "Add reagents, consumables, equipment, or samples to monitor stock thresholds and expiration dates."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Name", "Category", "Quantity", "Min Threshold", "Expiration", "Alerts", "Project"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (LabResource r : list) {
                ResearchProject p = r.getProjectId() == null ? null : services.projects.findById(r.getProjectId());
                String alert = (r.isLowStock() ? "[!] Low Stock " : "")
                        + (r.isExpired() ? "[X] Expired" : (r.isExpiringSoon() ? "[!] Expiring Soon" : ""));
                if (alert.trim().isEmpty()) alert = "[OK] Normal";
                model.addRow(new Object[]{
                        r.getName(), r.getCategory().getDisplayName(),
                        r.getAvailableQuantity() + " " + r.getUnit(),
                        r.getMinimumQuantity() + " " + r.getUnit(),
                        UiUtil.fmtDate(r.getExpirationDate()), alert.trim(),
                        p == null ? "Shared" : p.getCode()
                });
            }
            JTable table = new JTable(model);
            StyledControls.styleTable(table);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            actions.setOpaque(false);
            if (currentUser.getPermissions().canManageResources()) {
                JButton btnQty = StyledControls.createButton("Update Quantity", StyledControls.ButtonVariant.SECONDARY);
                JButton btnDel = StyledControls.createButton("Delete", StyledControls.ButtonVariant.DESTRUCTIVE);
                btnQty.addActionListener(e -> {
                    if (table.getSelectedRow() < 0) return;
                    LabResource r = list.get(table.getSelectedRow());
                    String raw = JOptionPane.showInputDialog(this, "New available quantity for " + r.getName() + ":", r.getAvailableQuantity());
                    if (raw == null) return;
                    try {
                        services.resources.adjustQuantity(currentUser, r.getId(), Double.parseDouble(raw.trim()));
                        onGlobalRefresh.run();
                    } catch (Exception ex) {
                        UiUtil.showError(this, ex instanceof AppException ? ex.getMessage() : "Enter a valid non-negative number.");
                    }
                });
                btnDel.addActionListener(e -> {
                    if (table.getSelectedRow() < 0) return;
                    LabResource r = list.get(table.getSelectedRow());
                    if (!UiUtil.confirm(this, "Delete Resource?", "Remove '" + r.getName() + "'?")) return;
                    services.resources.deleteResource(currentUser, r.getId());
                    onGlobalRefresh.run();
                });
                actions.add(btnQty);
                actions.add(btnDel);
            }
            body.add(StyledControls.wrapScroll(table), BorderLayout.CENTER);
            body.add(actions, BorderLayout.SOUTH);
        }
        body.revalidate();
        body.repaint();
    }

    private void openAddDialog() {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Add Lab Resource",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(ThemeManager.bgSurface());
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        JTextField txtName = StyledControls.createTextField(20);
        JTextField txtDesc = StyledControls.createTextField(20);
        JComboBox<ResourceCategory> cbCat = StyledControls.createComboBox(ResourceCategory.values());
        JTextField txtQty = StyledControls.createTextField(10);
        JTextField txtUnit = StyledControls.createTextField(10);
        txtUnit.setText("units");
        JTextField txtMin = StyledControls.createTextField(10);
        txtMin.setText("2");
        JTextField txtExp = StyledControls.createTextField(12);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(form, g, r++, "Resource Name *", txtName);
        addRow(form, g, r++, "Description", txtDesc);
        addRow(form, g, r++, "Category *", cbCat);
        addRow(form, g, r++, "Available Quantity *", txtQty);
        addRow(form, g, r++, "Unit *", txtUnit);
        addRow(form, g, r++, "Minimum Alert Threshold *", txtMin);
        addRow(form, g, r, "Expiration (YYYY-MM-DD, optional)", txtExp);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton cancel = StyledControls.createButton("Cancel", StyledControls.ButtonVariant.SECONDARY);
        JButton save = StyledControls.createButton("Add Resource", StyledControls.ButtonVariant.PRIMARY);
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                LocalDate exp = txtExp.getText().trim().isEmpty() ? null : UiUtil.parseDateOrNull(txtExp.getText());
                if (!txtExp.getText().trim().isEmpty() && exp == null) {
                    throw new AppException("Expiration date must use YYYY-MM-DD format.");
                }
                services.resources.addResource(currentUser, "", txtName.getText(), txtDesc.getText(),
                        (ResourceCategory) cbCat.getSelectedItem(),
                        Double.parseDouble(txtQty.getText().trim()), txtUnit.getText(),
                        Double.parseDouble(txtMin.getText().trim()), exp);
                dlg.dispose();
                onGlobalRefresh.run();
            } catch (NumberFormatException nfe) {
                UiUtil.showError(dlg, "Quantities must be valid numbers.");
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
        dlg.setMinimumSize(new Dimension(500, 380));
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void addRow(JPanel panel, GridBagConstraints g, int row, String label, java.awt.Component comp) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.38;
        panel.add(StyledControls.createFieldLabel(label), g);
        g.gridx = 1; g.weightx = 0.62;
        panel.add(comp, g);
    }
}
