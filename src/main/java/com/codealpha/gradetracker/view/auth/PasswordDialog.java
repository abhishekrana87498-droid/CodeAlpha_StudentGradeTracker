package com.codealpha.gradetracker.view.auth;

import java.awt.Component;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.Optional;
import javax.swing.*;

public final class PasswordDialog {
    private PasswordDialog() { }

    /** Returns {current, new} or empty when cancelled. Repeats until both new passwords match. */
    public static Optional<char[][]> ask(Component owner, String message) {
        JPasswordField current = new JPasswordField(), first = new JPasswordField(), second = new JPasswordField();
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel(message));
        form.add(new JLabel("Current password")); form.add(current);
        form.add(new JLabel("New password (8+ characters, a letter and a digit)")); form.add(first);
        form.add(new JLabel("Repeat new password")); form.add(second);
        while (true) {
            if (JOptionPane.showConfirmDialog(owner, form, "Change password", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return Optional.empty();
            if (Arrays.equals(first.getPassword(), second.getPassword()))
                return Optional.of(new char[][]{current.getPassword(), first.getPassword()});
            JOptionPane.showMessageDialog(owner, "The new passwords do not match");
        }
    }
}
