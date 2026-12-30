package com.codealpha.gradetracker.view.common;

import java.awt.*;
import javax.swing.JComponent;

/** A coloured circle with the person's initials. The colour is derived from the name. */
public final class Avatar extends JComponent {
    private static final Color[] PALETTE = {new Color(0x6366F1), new Color(0x0EA5E9), new Color(0x10B981), new Color(0xF59E0B),
            new Color(0xEF4444), new Color(0x8B5CF6), new Color(0xEC4899)};
    private final String name;
    private final int size;

    public Avatar(String name, int size) {
        this.name = name; this.size = size;
        Dimension d = new Dimension(size, size);
        setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
    }

    public static void paint(Graphics2D g, String name, int x, int y, int size) {
        g.setColor(PALETTE[Math.floorMod(name.hashCode(), PALETTE.length)]);
        g.fillOval(x, y, size, size);
        String initials = initials(name);
        g.setColor(Color.WHITE);
        g.setFont(Theme.font(Font.BOLD, size * 0.38f));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(initials, x + (size - fm.stringWidth(initials)) / 2, y + (size + fm.getAscent() - fm.getDescent()) / 2);
    }

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts[0].isEmpty()) return "?";
        return (parts[0].substring(0, 1) + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "")).toUpperCase();
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        paint(g2, name, 0, 0, size);
        g2.dispose();
    }
}
