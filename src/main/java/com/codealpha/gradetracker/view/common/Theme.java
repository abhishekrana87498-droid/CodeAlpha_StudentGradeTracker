package com.codealpha.gradetracker.view.common;

import com.formdev.flatlaf.*;
import java.awt.*;
import java.util.Map;
import java.util.function.Supplier;
import java.util.prefs.Preferences;
import javax.swing.*;

/** Design tokens for both themes. Painted components read these at paint time, so a theme switch only repaints. */
public final class Theme {
    public static final int S1 = 4, S2 = 8, S3 = 16, S4 = 24, RADIUS = 16;
    public static final Color GOOD = new Color(0x10B981), TEAL = new Color(0x14B8A6), INFO = new Color(0x3B82F6),
            WARN = new Color(0xF59E0B), ORANGE = new Color(0xF97316), BAD = new Color(0xEF4444);
    private static final Preferences PREFS = Preferences.userNodeForPackage(Theme.class);
    private static boolean dark = PREFS.getBoolean("dark", true);
    private static boolean reduceMotion = PREFS.getBoolean("reduceMotion", false);

    private Theme() { }

    public static boolean isDark() { return dark; }
    public static boolean reduceMotion() { return reduceMotion; }
    public static void setReduceMotion(boolean value) { reduceMotion = value; PREFS.putBoolean("reduceMotion", value); }

    public static Color bg() { return dark ? new Color(0x0F1424) : new Color(0xF4F6FB); }
    public static Color surface() { return dark ? new Color(0x1A2236) : Color.WHITE; }
    public static Color border() { return dark ? new Color(0x2A3450) : new Color(0xE1E6F0); }
    public static Color text() { return dark ? new Color(0xE8ECF8) : new Color(0x1B2233); }
    public static Color muted() { return dark ? new Color(0x93A0BD) : new Color(0x6B7690); }
    public static Color accent() { return new Color(0x6366F1); }
    public static Color accentSoft() { return new Color(99, 102, 241, dark ? 60 : 35); }

    public static Color blend(Color a, Color b, double t) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static Font font(int style, float size) { return new Font("Segoe UI", style, 12).deriveFont(size); }

    /** Call before creating any window. */
    public static void install() {
        UIManager.put("defaultFont", font(Font.PLAIN, 13));
        FlatLaf.setGlobalExtraDefaults(Map.ofEntries(Map.entry("@accentColor", "#6366F1"), Map.entry("Button.arc", "12"),
                Map.entry("Component.arc", "12"), Map.entry("TextComponent.arc", "12"), Map.entry("ScrollBar.thumbArc", "999"),
                Map.entry("ScrollBar.width", "10"), Map.entry("TableHeader.background", dark ? "#131A2E" : "#F8FAFD"),
                Map.entry("TableHeader.foreground", dark ? "#93A0BD" : "#6B7690"),
                Map.entry("TableHeader.bottomSeparatorColor", dark ? "#222B45" : "#E1E6F0"), Map.entry("TableHeader.height", "42")));
        if (dark) FlatDarkLaf.setup(); else FlatLightLaf.setup();
    }

    public static void toggle() {
        dark = !dark;
        PREFS.putBoolean("dark", dark);
        install();
        FlatLaf.updateUI();
    }

    /** A label whose colour is re-read from the theme whenever the look and feel changes. */
    public static JLabel label(String text, int style, float size, Supplier<Color> color) {
        JLabel l = new JLabel(text) {
            @Override public void updateUI() {
                super.updateUI();
                if (color != null) setForeground(color.get());
            }
        };
        l.setFont(font(style, size));
        l.setForeground(color.get());
        return l;
    }

    public static JPanel backdrop(LayoutManager layout) {
        return new JPanel(layout) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(bg());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
    }

    public static JScrollPane scroll(JComponent view) {
        JScrollPane s = new JScrollPane(view);
        s.setBorder(null);
        s.getVerticalScrollBar().setUnitIncrement(16);
        return s;
    }

    public static void styleTable(JTable t) {
        t.setRowHeight(40);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);
    }

    /** Filled accent button for the main action on a page. */
    public static JButton primary(JButton b) {
        b.putClientProperty("FlatLaf.style", "background: #6366F1; foreground: #FFFFFF; hoverBackground: #7C7FF5; "
                + "pressedBackground: #4F46E5; borderWidth: 0; focusWidth: 0; arc: 12; margin: 6,16,6,16");
        return b;
    }
}
