package com.sit.rct;

import com.sit.rct.storage.StorageManager;
import com.sit.rct.ui.AppContext;
import com.sit.rct.ui.LoginDialog;
import com.sit.rct.ui.MainFrame;

import javax.swing.*;

/**
 * Application entry point for the Research Collaboration & Project Management System.
 */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            StorageManager storage = new StorageManager("data/rct_store.ser");
            AppContext ctx = new AppContext(storage);

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    storage.save(ctx.getStore());
                } catch (Exception ignored) {
                }
            }));

            LoginDialog login = new LoginDialog(null, ctx);
            login.setVisible(true);
            if (!login.isAuthenticated()) {
                System.exit(0);
            }

            MainFrame frame = new MainFrame(ctx);
            frame.setVisible(true);
        });
    }
}
