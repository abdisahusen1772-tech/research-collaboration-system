import service.ServiceRegistry;
import storage.DataStore;
import ui.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for the Research Collaboration & Project Management System — Group 04.
 * Loads serialized local persistence, applies clean UI defaults, and opens the Login / Setup frame.
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Uses native OS file choosers / scrollbars as baseline; custom theme styles cards & buttons.
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Safe fallback to default cross-platform Swing look-and-feel.
            }

            DataStore store = new DataStore();
            ServiceRegistry services = new ServiceRegistry(store);

            LoginFrame loginFrame = new LoginFrame(services);
            loginFrame.setVisible(true);
        });
    }
}
