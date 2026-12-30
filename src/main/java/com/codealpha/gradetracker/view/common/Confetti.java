package com.codealpha.gradetracker.view.common;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.Random;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLayeredPane;

/** A 2.4 second confetti shower over the whole window. Skipped when reduce-motion is on. */
public final class Confetti extends JComponent {
    private static final Color[] COLORS = {Theme.GOOD, Theme.INFO, Theme.WARN, Theme.ORANGE, Theme.BAD, new Color(0x9333EA)};
    private final double[][] bits = new double[110][6];
    private double time;

    private Confetti() {
        Random r = new Random();
        for (double[] b : bits) { b[0] = r.nextDouble(); b[1] = r.nextDouble(); b[2] = r.nextDouble() - 0.5; b[3] = 6 + r.nextDouble() * 8; b[4] = r.nextDouble() * 20; b[5] = r.nextInt(COLORS.length); }
    }

    public static void burst(JFrame frame) {
        if (Theme.reduceMotion()) return;
        JLayeredPane layer = frame.getLayeredPane();
        Confetti c = new Confetti();
        c.setBounds(0, 0, layer.getWidth(), layer.getHeight());
        layer.add(c, JLayeredPane.DRAG_LAYER);
        Animator.run(2400, p -> { c.time = 1 - Math.cbrt(1 - p); c.repaint(); }, () -> { layer.remove(c); layer.repaint(); });
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        float alpha = time > 0.75 ? (float) Math.max(0, 1 - (time - 0.75) / 0.25) : 1f;
        for (double[] b : bits) {
            double x = b[0] * getWidth() + Math.sin(time * 6 + b[4]) * 30 + b[2] * time * 120;
            double y = -20 + (getHeight() + 40) * Math.pow(time, 1.4) * (0.55 + b[1] * 0.45);
            AffineTransform at = g2.getTransform();
            g2.translate(x, y);
            g2.rotate(time * b[4]);
            g2.setColor(new Color(COLORS[(int) b[5]].getRed(), COLORS[(int) b[5]].getGreen(), COLORS[(int) b[5]].getBlue(), (int) (alpha * 255)));
            g2.fillRect(0, 0, (int) b[3], (int) (b[3] * 0.5));
            g2.setTransform(at);
        }
        g2.dispose();
    }
}
