package com.orderking.desktop;

import com.orderking.desktop.ui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // use default L&F
            }

            MainFrame frame = new MainFrame();
            frame.setVisible(true);
            frame.loadCustomers();
        });
    }
}
