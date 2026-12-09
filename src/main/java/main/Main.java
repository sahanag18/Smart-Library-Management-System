package main;

import database.DatabaseInitializer;
import ui.LoginFrame;
import ui.SplashScreen;
import ui.UITheme;

import javax.swing.*;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UITheme.configure();
            try {
                DatabaseInitializer.initialize();
            } catch (Exception ex) {
                UITheme.showError(null,
                        "Could not initialize the database: " + ex.getMessage());
                System.exit(1);
            }
            SplashScreen splash = new SplashScreen();
            splash.showAndExit(() -> new LoginFrame().setVisible(true));
        });
    }
}
