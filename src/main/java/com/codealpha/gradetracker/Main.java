package com.codealpha.gradetracker;

import com.codealpha.gradetracker.controller.AppController;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            e.printStackTrace();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "Something went wrong: " + e.getMessage(), "Unexpected error", JOptionPane.ERROR_MESSAGE));
        });
        new AppController().start();
    }
}
