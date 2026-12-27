package ui;

import model.Role;
import model.User;
import service.ServiceRegistry;
import storage.AppException;
import ui.theme.StyledControls;
import ui.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * Clean academic authentication window.
 * Opens directly in First-Run Setup mode when no accounts exist yet (zero default passwords).
 */
public class LoginFrame extends JFrame {
    private final ServiceRegistry services;

    public LoginFrame(ServiceRegistry services) {
        super(AppAssets.WINDOW_TITLE);
        this.services = services;
        AppAssets.applyWindowIcon(this);
        UiUtil.setDefaultCurrency(services.store.getState().getDefaultCurrency());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 580));
        setSize(980, 640);
        setLocationRelativeTo(null);

        buildUi();
    }

    private void buildUi() {
        boolean firstRun = !services.auth.hasUsers();

        JPanel root = new JPanel(new GridLayout(1, 2, 0, 0));
        root.setBackground(ThemeManager.bgApp());

        // Left branding panel
        JPanel hero = new JPanel(new BorderLayout(16, 16));
        hero.setBackground(new Color(15, 23, 42));
        hero.setBorder(new EmptyBorder(38, 38, 36, 38));

        JPanel logoWrap = new JPanel(new BorderLayout());
        logoWrap.setOpaque(false);
        logoWrap.add(AppAssets.createLogoBadge(270, 118, 16, 12), BorderLayout.WEST);

        JPanel centerCopy = new JPanel(new GridBagLayout());
        centerCopy.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(6, 0, 6, 0);

        JLabel heading = new JLabel("<html>" + AppAssets.APP_NAME + "<br><span style='font-size:15px;color:#fb923c;'>"
                + AppAssets.APP_TAGLINE + "</span></html>");
        heading.setFont(ThemeManager.fontPageTitle().deriveFont(28f));
        heading.setForeground(Color.WHITE);
        g.gridy = 0;
        centerCopy.add(heading, g);

        JLabel desc = new JLabel("<html><p style='color:#cbd5e1;line-height:1.48;'>Unified desktop workspace for research projects, task dependencies, experimental protocols, document version backups, budgets in USD or Ethiopian Birr (ETB), milestones, and supervisor result verification.</p></html>");
        desc.setFont(ThemeManager.fontBody());
        g.gridy = 1;
        centerCopy.add(desc, g);

        JButton btnAudioGuide = StyledControls.createButton("Play Audio Navigation Guide", StyledControls.ButtonVariant.SECONDARY);
        btnAudioGuide.addActionListener(e -> AudioGuidePlayer.open(this));
        JPanel audioRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 6));
        audioRow.setOpaque(false);
        audioRow.add(btnAudioGuide);
        g.gridy = 2;
        centerCopy.add(audioRow, g);

        JLabel roles = new JLabel("<html><p style='color:#94a3b8;font-size:11px;'><b>Project Leader</b> · Projects, teams, tasks, budgets &amp; archives<br><b>Researcher</b> · Activities, results, documents &amp; discussions<br><b>Supervisor</b> · Progress oversight &amp; result verification</p></html>");
        roles.setFont(ThemeManager.fontSmall());

        hero.add(logoWrap, BorderLayout.NORTH);
        hero.add(centerCopy, BorderLayout.CENTER);
        hero.add(roles, BorderLayout.SOUTH);

        // Right authentication panel
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(ThemeManager.bgSurface());
        right.setBorder(new EmptyBorder(30, 38, 30, 38));

        if (firstRun) {
            right.add(buildRegisterPanel(true), BorderLayout.CENTER);
        } else {
            JTabbedPane tabs = new JTabbedPane();
            tabs.setFont(ThemeManager.fontBodyBold());
            tabs.setBackground(ThemeManager.bgSurface());
            tabs.setForeground(ThemeManager.textPrimary());
            tabs.addTab("Sign In", buildLoginPanel());
            tabs.addTab("Create Account", buildRegisterPanel(false));
            right.add(tabs, BorderLayout.CENTER);
        }

        String warning = services.store.getLastLoadWarning();
        if (warning != null) {
            JLabel warnLbl = new JLabel("<html>" + warning + "</html>");
            warnLbl.setFont(ThemeManager.fontSmall());
            warnLbl.setForeground(ThemeManager.warning());
            warnLbl.setBorder(new EmptyBorder(8, 0, 0, 0));
            right.add(warnLbl, BorderLayout.SOUTH);
        }

        root.add(hero);
        root.add(right);
        setContentPane(root);
    }

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(ThemeManager.bgSurface());
        panel.setBorder(new EmptyBorder(24, 8, 24, 8));

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1.0; g.insets = new Insets(6, 0, 6, 0);

        JLabel title = StyledControls.createPageTitle("Welcome back");
        JLabel sub = StyledControls.createSubtitle("Enter your username (or email) and password to open the workspace.");
        JTextField txtId = StyledControls.createTextField(22);
        JPasswordField txtPass = StyledControls.createPasswordField(22);
        JLabel lblErr = new JLabel(" ");
        lblErr.setFont(ThemeManager.fontSmall());
        lblErr.setForeground(ThemeManager.danger());
        JButton btnLogin = StyledControls.createButton("Sign In to Workspace", StyledControls.ButtonVariant.PRIMARY);

        g.gridy = 0; panel.add(title, g);
        g.gridy = 1; panel.add(sub, g);
        g.gridy = 2; g.insets = new Insets(16, 0, 2, 0); panel.add(StyledControls.createFieldLabel("Username or Email *"), g);
        g.gridy = 3; g.insets = new Insets(0, 0, 8, 0); panel.add(txtId, g);
        g.gridy = 4; g.insets = new Insets(4, 0, 2, 0); panel.add(StyledControls.createFieldLabel("Password *"), g);
        g.gridy = 5; g.insets = new Insets(0, 0, 6, 0); panel.add(txtPass, g);
        g.gridy = 6; panel.add(lblErr, g);
        g.gridy = 7; g.insets = new Insets(10, 0, 0, 0); panel.add(btnLogin, g);

        Runnable doLogin = () -> {
            try {
                User user = services.auth.login(txtId.getText(), new String(txtPass.getPassword()));
                openWorkspace(user);
            } catch (AppException ex) {
                lblErr.setText(ex.getMessage());
            }
        };
        btnLogin.addActionListener(e -> doLogin.run());
        txtPass.addActionListener(e -> doLogin.run());
        getRootPane().setDefaultButton(btnLogin);

        return panel;
    }

    private JPanel buildRegisterPanel(boolean firstRun) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(ThemeManager.bgSurface());
        panel.setBorder(new EmptyBorder(12, 8, 12, 8));

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1.0; g.insets = new Insets(4, 0, 3, 0);

        JLabel title = StyledControls.createPageTitle(firstRun ? "First-Run Setup" : "Create Account");
        JLabel sub = StyledControls.createSubtitle(firstRun
                ? "No default accounts exist. Create your Project Leader account and password."
                : "Unique username required. Email is optional and can be shared.");

        JTextField txtName = StyledControls.createTextField(22);
        JTextField txtUser = StyledControls.createTextField(22);
        JTextField txtEmail = StyledControls.createTextField(22);
        JTextField txtDept = StyledControls.createTextField(22);
        JComboBox<Role> cbRole = StyledControls.createComboBox(Role.values());
        cbRole.setSelectedItem(firstRun ? Role.PROJECT_LEADER : Role.RESEARCHER);
        JPasswordField txtPass = StyledControls.createPasswordField(22);
        JPasswordField txtConfirm = StyledControls.createPasswordField(22);
        JLabel lblErr = new JLabel(" ");
        lblErr.setFont(ThemeManager.fontSmall());
        lblErr.setForeground(ThemeManager.danger());
        JButton btnCreate = StyledControls.createButton(
                firstRun ? "Create Account & Enter Workspace" : "Create Account & Sign In",
                StyledControls.ButtonVariant.PRIMARY);

        int r = 0;
        g.gridy = r++; panel.add(title, g);
        g.gridy = r++; g.insets = new Insets(0, 0, 8, 0); panel.add(sub, g);
        g.insets = new Insets(2, 0, 2, 0);
        g.gridy = r++; panel.add(StyledControls.createFieldLabel("Full Name *"), g);
        g.gridy = r++; panel.add(txtName, g);
        g.gridy = r++; panel.add(StyledControls.createFieldLabel("Unique Username *"), g);
        g.gridy = r++; panel.add(txtUser, g);
        g.gridy = r++; panel.add(StyledControls.createFieldLabel("Email / Gmail (Optional)"), g);
        g.gridy = r++; panel.add(txtEmail, g);
        g.gridy = r++; panel.add(StyledControls.createFieldLabel("Department"), g);
        g.gridy = r++; panel.add(txtDept, g);
        g.gridy = r++; panel.add(StyledControls.createFieldLabel("Role *"), g);
        g.gridy = r++; panel.add(cbRole, g);
        g.gridy = r++; panel.add(StyledControls.createFieldLabel("Password (min 6 chars) *"), g);
        g.gridy = r++; panel.add(txtPass, g);
        g.gridy = r++; panel.add(StyledControls.createFieldLabel("Confirm Password *"), g);
        g.gridy = r++; panel.add(txtConfirm, g);
        g.gridy = r++; panel.add(lblErr, g);
        g.gridy = r; g.insets = new Insets(8, 0, 0, 0); panel.add(btnCreate, g);

        btnCreate.addActionListener(e -> {
            String p1 = new String(txtPass.getPassword());
            String p2 = new String(txtConfirm.getPassword());
            if (!p1.equals(p2)) {
                lblErr.setText("Passwords do not match.");
                return;
            }
            try {
                User created = services.auth.registerAndSignIn(
                        txtName.getText(),
                        txtUser.getText(),
                        txtEmail.getText(),
                        txtDept.getText(),
                        (Role) cbRole.getSelectedItem(),
                        p1);
                openWorkspace(created);
            } catch (AppException ex) {
                lblErr.setText(ex.getMessage());
            }
        });
        return panel;
    }

    private void openWorkspace(User user) {
        MainFrame main = new MainFrame(services, user);
        main.setVisible(true);
        dispose();
    }
}
