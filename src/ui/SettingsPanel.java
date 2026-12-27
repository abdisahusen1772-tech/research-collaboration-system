package ui;

import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * Profile management, password updates, Light/Dark theme, font scaling accessibility,
 * and local serialization storage information.
 */
public class SettingsPanel extends JPanel implements MainFrame.RefreshablePanel {
    private final ServiceRegistry services;
    private final User currentUser;
    private final Runnable onThemeChanged;

    public SettingsPanel(ServiceRegistry services, User currentUser, Runnable onThemeChanged) {
        this.services = services;
        this.currentUser = currentUser;
        this.onThemeChanged = onThemeChanged;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeManager.bgApp());
    }

    @Override
    public void refreshData() {
        removeAll();
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(ThemeManager.bgApp());

        JPanel head = new JPanel(new GridLayout(2, 1));
        head.setOpaque(false);
        head.add(StyledControls.createPageTitle("Settings & Accessibility"));
        head.add(StyledControls.createSubtitle("Manage your profile, password, theme, font size, and local backup file location."));
        body.add(head);
        body.add(Box.createVerticalStrut(12));

        // Profile Card
        JPanel profCard = StyledControls.createCard();
        profCard.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 4, 5, 10);
        g.fill = GridBagConstraints.HORIZONTAL;
        JTextField txtName = StyledControls.createTextField(20);
        txtName.setText(currentUser.getFullName());
        JTextField txtDept = StyledControls.createTextField(20);
        txtDept.setText(currentUser.getDepartment());
        JTextField txtEmail = StyledControls.createTextField(20);
        txtEmail.setText(currentUser.getEmail());
        JButton btnSaveProf = StyledControls.createButton("Save Profile", StyledControls.ButtonVariant.PRIMARY);
        btnSaveProf.addActionListener(e -> {
            try {
                services.auth.updateProfile(currentUser, txtName.getText(), txtDept.getText(), txtEmail.getText());
                UiUtil.showSuccess(this, "Profile saved.");
                onThemeChanged.run();
            } catch (AppException ex) { UiUtil.showError(this, ex.getMessage()); }
        });
        addRow(profCard, g, 0, "Full Name", txtName);
        addRow(profCard, g, 1, "Department", txtDept);
        addRow(profCard, g, 2, "Email / Gmail", txtEmail);
        g.gridx = 1; g.gridy = 3; profCard.add(btnSaveProf, g);
        body.add(profCard);
        body.add(Box.createVerticalStrut(12));

        // Password Card
        JPanel passCard = StyledControls.createCard();
        passCard.setLayout(new GridBagLayout());
        GridBagConstraints pg = new GridBagConstraints();
        pg.insets = new Insets(5, 4, 5, 10);
        pg.fill = GridBagConstraints.HORIZONTAL;
        JPasswordField txtCur = StyledControls.createPasswordField(20);
        JPasswordField txtNew = StyledControls.createPasswordField(20);
        JButton btnChangePass = StyledControls.createButton("Update Password", StyledControls.ButtonVariant.SECONDARY);
        btnChangePass.addActionListener(e -> {
            try {
                services.auth.changePassword(currentUser, new String(txtCur.getPassword()), new String(txtNew.getPassword()));
                txtCur.setText("");
                txtNew.setText("");
                UiUtil.showSuccess(this, "Password updated securely.");
            } catch (AppException ex) { UiUtil.showError(this, ex.getMessage()); }
        });
        addRow(passCard, pg, 0, "Current Password", txtCur);
        addRow(passCard, pg, 1, "New Password (min 6 chars)", txtNew);
        pg.gridx = 1; pg.gridy = 2; passCard.add(btnChangePass, pg);
        body.add(passCard);
        body.add(Box.createVerticalStrut(12));

        // Accessibility & Currency Card
        JPanel accCard = StyledControls.createCard();
        accCard.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 6));
        JButton btnTheme = StyledControls.createButton(
                ThemeManager.isDarkMode() ? "Switch to Light Mode" : "Switch to Dark Mode",
                StyledControls.ButtonVariant.SECONDARY);
        btnTheme.addActionListener(e -> {
            ThemeManager.toggleDarkMode();
            onThemeChanged.run();
        });
        JComboBox<String> cbScale = StyledControls.createComboBox(new String[]{"Small (90%)", "Default (100%)", "Large (115%)"});
        cbScale.setSelectedIndex(ThemeManager.getFontScale() < 0.96f ? 0 : (ThemeManager.getFontScale() > 1.05f ? 2 : 1));
        cbScale.addActionListener(e -> {
            int i = cbScale.getSelectedIndex();
            ThemeManager.setFontScale(i == 0 ? 0.9f : (i == 2 ? 1.15f : 1.0f));
            onThemeChanged.run();
        });
        JComboBox<String> cbDefaultCur = StyledControls.createComboBox(new String[]{
                "USD — US Dollar",
                "ETB — Ethiopian Birr"
        });
        cbDefaultCur.setSelectedIndex("ETB".equalsIgnoreCase(services.store.getState().getDefaultCurrency()) ? 1 : 0);
        cbDefaultCur.addActionListener(e -> {
            String cur = cbDefaultCur.getSelectedIndex() == 1 ? "ETB" : "USD";
            services.store.getState().setDefaultCurrency(cur);
            services.store.save();
            UiUtil.setDefaultCurrency(cur);
            UiUtil.showSuccess(this, "Default currency updated to " + UiUtil.currencyDisplayName(cur) + ".");
        });

        accCard.add(btnTheme);
        accCard.add(StyledControls.createFieldLabel("Font Size:"));
        accCard.add(cbScale);
        accCard.add(StyledControls.createFieldLabel("Default Currency:"));
        accCard.add(cbDefaultCur);
        body.add(accCard);
        body.add(Box.createVerticalStrut(12));

        // Audio Guide & Storage Card
        JPanel helpCard = StyledControls.createCard();
        helpCard.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 6));
        JButton btnAudio = StyledControls.createButton("Play Audio Navigation Guide", StyledControls.ButtonVariant.PRIMARY);
        btnAudio.addActionListener(e -> AudioGuidePlayer.open(javax.swing.SwingUtilities.getWindowAncestor(this)));
        JLabel storageInfo = StyledControls.createSubtitle("Workspace storage folder: " + services.store.getDataDir());
        helpCard.add(btnAudio);
        helpCard.add(storageInfo);
        body.add(helpCard);
        body.add(Box.createVerticalStrut(12));

        // About Yengnacollab Footer Card (closing brand logo)
        JPanel aboutCard = StyledControls.createCard();
        aboutCard.setLayout(new BorderLayout(16, 6));
        aboutCard.add(AppAssets.createLogoBadge(170, 62, 12, 8), BorderLayout.WEST);
        JPanel aboutText = new JPanel(new GridLayout(2, 1, 2, 2));
        aboutText.setOpaque(false);
        JLabel aboutTitle = new JLabel(AppAssets.APP_NAME + " — " + AppAssets.APP_TAGLINE);
        aboutTitle.setFont(ThemeManager.fontSectionTitle());
        aboutTitle.setForeground(ThemeManager.textPrimary());
        JLabel aboutSub = StyledControls.createSubtitle(
                "Organize projects, tasks, research activities, documents, budgets (USD & Ethiopian Birr), and team collaboration in one place.");
        aboutText.add(aboutTitle);
        aboutText.add(aboutSub);
        aboutCard.add(aboutText, BorderLayout.CENTER);
        body.add(aboutCard);

        JScrollPane sp = new JScrollPane(body);
        sp.setBorder(null);
        StyledControls.styleScrollBars(sp, ThemeManager.bgApp());
        add(sp, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private void addRow(JPanel panel, GridBagConstraints g, int row, String label, java.awt.Component comp) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.3;
        panel.add(StyledControls.createFieldLabel(label), g);
        g.gridx = 1; g.weightx = 0.7;
        panel.add(comp, g);
    }
}
