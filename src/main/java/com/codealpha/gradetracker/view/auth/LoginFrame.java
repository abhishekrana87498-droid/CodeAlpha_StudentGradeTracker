package com.codealpha.gradetracker.view.auth;

import com.codealpha.gradetracker.model.User;
import com.codealpha.gradetracker.service.AuthService;
import com.codealpha.gradetracker.service.ValidationException;
import com.codealpha.gradetracker.view.common.*;
import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;

public final class LoginFrame extends JFrame {
    public LoginFrame(AuthService auth, Consumer<User> onSuccess) {
        super("CodeAlpha | Sign in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel brand = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, new Color(0x4F46E5), getWidth(), getHeight(), new Color(0x9333EA)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        JPanel words = new JPanel(new GridLayout(3, 1, 0, 6));
        words.setOpaque(false);
        for (String[] w : new String[][]{{"CodeAlpha", "36"}, {"Student Grade Tracker", "18"}, {"Records. Analysis. Insight.", "13"}}) {
            JLabel l = new JLabel(w[0]);
            l.setForeground(Color.WHITE);
            l.setFont(Theme.font(w[1].equals("36") ? Font.BOLD : Font.PLAIN, Float.parseFloat(w[1])));
            words.add(l);
        }
        brand.add(words);
        brand.setPreferredSize(new Dimension(380, 0));

        JTextField user = new JTextField();
        JPasswordField password = new JPasswordField();
        JLabel error = Theme.label(" ", Font.PLAIN, 13, () -> Theme.BAD);
        JButton signIn = new JButton("Sign in");
        Theme.primary(signIn);
        signIn.addActionListener(e -> {
            signIn.setEnabled(false);
            error.setText(" ");
            Async.run(() -> auth.login(user.getText(), password.getPassword()), u -> {
                onSuccess.accept(u);
                dispose();
            }, err -> {
                error.setText(err instanceof ValidationException ? err.getMessage() : "Could not sign in: " + err.getMessage());
                password.setText("");
                signIn.setEnabled(true);
            });
        });

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.add(Theme.label("Sign in", Font.BOLD, 26, Theme::text));
        form.add(new JLabel("Username"));
        form.add(user);
        form.add(new JLabel("Password"));
        form.add(password);
        form.add(error);
        form.add(signIn);
        JPanel right = new JPanel(new GridBagLayout());
        right.setBorder(BorderFactory.createEmptyBorder(Theme.S4, 48, Theme.S4, 48));
        right.add(form, new GridBagConstraints(0, 0, 1, 1, 1, 1, GridBagConstraints.CENTER, GridBagConstraints.HORIZONTAL, new Insets(0, 0, 0, 0), 0, 0));

        JPanel root = new JPanel(new BorderLayout());
        root.add(brand, BorderLayout.WEST);
        root.add(right);
        setContentPane(root);
        getRootPane().setDefaultButton(signIn);
        setSize(900, 520);
        setResizable(false);
        setLocationRelativeTo(null);
    }
}
