import service.ServiceRegistry;
import storage.DataStore;
import ui.LoginFrame;
import ui.theme.ThemeManager;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for Yengnacollab.
 * Loads workspace storage, applies theme defaults, and opens the authentication window.
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Uses native OS file choosers while custom theme defaults control widget contrast.
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Safe fallback to default cross-platform look-and-feel.
            }
            ThemeManager.applyUiDefaults();

            DataStore store = new DataStore();
            ServiceRegistry services = new ServiceRegistry(store);

            LoginFrame loginFrame = new LoginFrame(services);
            loginFrame.setVisible(true);
        });
    }
}
