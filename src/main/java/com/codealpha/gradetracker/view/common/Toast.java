package com.codealpha.gradetracker.view.common;

import java.awt.*;
import javax.swing.*;

/** Slides in at the bottom right and dismisses itself after 2.5 s. */
public final class Toast {
    private Toast() { }

    public static void show(JFrame frame, String message) {
        JLayeredPane layer = frame.getLayeredPane();
        JLabel l = new JLabel(message);
        l.setOpaque(true);
        l.setBackground(Theme.accent());
        l.setForeground(Color.WHITE);
        l.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        Dimension d = l.getPreferredSize();
        int x = layer.getWidth() - d.width - 32, rest = layer.getHeight() - d.height - 48, off = layer.getHeight();
        l.setBounds(x, off, d.width, d.height);
        layer.add(l, JLayeredPane.POPUP_LAYER);
        Animator.run(250, p -> l.setLocation(x, (int) (off - p * (off - rest))), () -> {
            Timer wait = new Timer(2500, e -> Animator.run(200, p -> l.setLocation(x, (int) (rest + p * 90)), () -> {
                layer.remove(l);
                layer.repaint();
            }));
            wait.setRepeats(false);
            wait.start();
        });
    }
}
