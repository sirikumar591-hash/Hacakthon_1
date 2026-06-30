package com.electricity;

import com.electricity.database.DatabaseHelper;
import com.electricity.ui.LoginFrame;
import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        // Initialize modern Look and Feel (FlatLaf Dark Theme)
        try {
            FlatDarkLaf.setup();
            // Optional UI customization tweaks
            UIManager.put("Button.arc", 8);
            UIManager.put("Component.arc", 8);
            UIManager.put("TextComponent.arc", 8);
            UIManager.put("ScrollBar.showButtons", true);
            UIManager.put("TabbedPane.showTabSeparators", true);
        } catch (Exception e) {
            System.err.println("Failed to initialize FlatLaf theme. Falling back to system default Look & Feel.");
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }

        // Setup SQLite Database schema and defaults
        DatabaseHelper dbHelper = new DatabaseHelper();
        dbHelper.initializeDatabase();

        // Start background Web Server on port 8080 (handled asynchronously)
        new Thread(() -> {
            try {
                com.electricity.database.WebServer.start(dbHelper, 8080);
            } catch (Exception e) {
                System.err.println("Failed to start background web server: " + e.getMessage());
                e.printStackTrace();
            }
        }).start();

        // Boot Swing Application UI on the Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame(dbHelper);
            loginFrame.setVisible(true);
        });
    }
}
