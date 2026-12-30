package com.codealpha.gradetracker.view.common;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JPanel;
import javax.swing.Timer;

/** Rounded surface with a soft shadow, an optional accent bar, a hover glow and a fade/slide-in (reveal). */
public class Card extends JPanel {
    private double hover;
    private double appear = 1;
    private Color accent;

    public Card(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(Theme.S3, Theme.S3, Theme.S3, Theme.S3));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { glow(1); }
            @Override public void mouseExited(MouseEvent e) { glow(0); }
        });
    }

    private String badgeIcon;
    private Color badgeColor;

    public void setAccent(Color accent) { this.accent = accent; }

    public void setBadge(String icon, Color color) { badgeIcon = icon; badgeColor = color; }

    /** Hides the card, then fades and slides it in after delayMs. */
    public void reveal(int delayMs) {
        appear = 0;
        repaint();
        Timer t = new Timer(delayMs, e -> Animator.run(380, p -> { appear = p; repaint(); }, null));
        t.setRepeats(false);
        t.start();
    }

    private void glow(double to) {
        double from = hover;
        Animator.run(150, p -> { hover = from + (to - from) * p; repaint(); }, null);
    }

    @Override public void paint(Graphics g) {
        if (appear >= 1) { super.paint(g); return; }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(0, (1 - appear) * 18);
        g2.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, appear)));
        super.paint(g2);
        g2.dispose();
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 4, h = getHeight() - 4;
        for (int i = 3; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, Theme.isDark() ? 26 : 9));
            g2.fillRoundRect(i, i + 1, w, h, Theme.RADIUS, Theme.RADIUS);
        }
        g2.setColor(Theme.surface());
        g2.fillRoundRect(0, 0, w, h, Theme.RADIUS, Theme.RADIUS);
        g2.setColor(Theme.blend(Theme.border(), Theme.accent(), hover));
        g2.drawRoundRect(0, 0, w, h, Theme.RADIUS, Theme.RADIUS);
        if (accent != null) {
            g2.setColor(accent);
            g2.fillRoundRect(Theme.S3, 0, 36, 4, 4, 4);
        }
        if (badgeIcon != null) {
            int bx = w - 52, by = 16;
            g2.setColor(new Color(badgeColor.getRed(), badgeColor.getGreen(), badgeColor.getBlue(), 40));
            g2.fillRoundRect(bx, by, 44, 44, 14, 14);
            Icons.draw(g2, badgeIcon, 22, badgeColor, bx + 11, by + 11);
        }
        g2.dispose();
    }
}
