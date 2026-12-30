package com.codealpha.gradetracker.view.common;

import com.codealpha.gradetracker.model.KpiSnapshot;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;

/** Java2D charts that grow in whenever data is set. Colours are read at paint time. */
public final class Charts {
    private Charts() { }

    private static void tip(Graphics2D g, String text, int cx, int y, int w) {
        g.setFont(Theme.font(Font.BOLD, 12));
        int tw = g.getFontMetrics().stringWidth(text) + 20, x = Math.max(4, Math.min(w - tw - 4, cx - tw / 2));
        g.setColor(new Color(15, 20, 36, 235));
        g.fillRoundRect(x, y - 16, tw, 26, 10, 10);
        g.setColor(Color.WHITE);
        g.drawString(text, x + 10, y + 2);
    }

    private static void center(Graphics2D g, String s, int cx, int baseline) {
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, baseline);
    }

    public abstract static class Animated extends JPanel {
        protected double progress = 1;

        Animated() { setOpaque(false); }

        public void play() {
            progress = 0;
            Animator.run(300, p -> { progress = p; repaint(); }, null);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            draw(g2, getWidth(), getHeight());
            g2.dispose();
        }

        protected abstract void draw(Graphics2D g, int w, int h);
    }

    /** Grade distribution columns. */
    public static final class Bars extends Animated {
        private static final Color[] PALETTE = {Theme.GOOD, Theme.TEAL, Theme.INFO, Theme.WARN, Theme.ORANGE, Theme.BAD};
        private Map<String, Integer> data = Map.of();
        private boolean accent;

        private int hover = -1;

        public Bars() {
            MouseAdapter m = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    int n = data.size(), gap = 16, bw = Math.max(16, (getWidth() - gap * (n + 1)) / Math.max(1, n));
                    int i = (e.getX() - gap / 2) / (bw + gap);
                    int idx = n > 0 && e.getX() >= gap / 2 && i < n ? i : -1;
                    if (idx != hover) { hover = idx; repaint(); }
                }
                @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
            };
            addMouseMotionListener(m);
            addMouseListener(m);
        }

        public Bars accent() { accent = true; return this; }

        public void setData(Map<String, Integer> data) { this.data = data; play(); }

        @Override protected void draw(Graphics2D g, int w, int h) {
            if (data.isEmpty()) return;
            int max = Math.max(1, Collections.max(data.values())), n = data.size(), gap = 16;
            int bw = Math.max(16, (w - gap * (n + 1)) / n), base = h - 28, top = 24, i = 0;
            g.setFont(Theme.font(Font.PLAIN, 12));
            g.setColor(new Color(Theme.border().getRed(), Theme.border().getGreen(), Theme.border().getBlue(), 120));
            g.setStroke(new BasicStroke(1));
            for (int k = 0; k <= 3; k++) { int gy = base - (base - top) * k / 3; g.drawLine(0, gy, w, gy); }
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                int x = gap + i * (bw + gap), bh = (int) ((base - top) * e.getValue() / (double) max * progress);
                Color c1 = accent ? Theme.accent() : PALETTE[i % PALETTE.length];
                boolean hot = i == hover;
                g.setPaint(new GradientPaint(0, base - bh, hot ? c1.brighter() : c1, 0, base, Theme.blend(c1, Theme.surface(), 0.55)));
                g.fillRoundRect(x, base - bh - (hot ? 4 : 0), bw, bh + (hot ? 4 : 0), 10, 10);
                g.setColor(Theme.text());
                center(g, String.valueOf(e.getValue()), x + bw / 2, base - bh - 6);
                g.setColor(Theme.muted());
                center(g, e.getKey(), x + bw / 2, h - 8);
                if (hot) tip(g, e.getKey() + ": " + e.getValue(), x + bw / 2, Math.max(18, base - bh - 26), w);
                i++;
            }
        }
    }

    /** Ranked horizontal bars (top performers). */
    public static final class Rows extends Animated {
        private List<KpiSnapshot.Ranked> rows = List.of();

        public void setData(List<KpiSnapshot.Ranked> rows) { this.rows = rows; play(); }

        @Override protected void draw(Graphics2D g, int w, int h) {
            int rowH = 34, nameW = 140, valW = 52, bw = Math.max(10, w - nameW - valW);
            g.setFont(Theme.font(Font.PLAIN, 13));
            for (int i = 0; i < rows.size(); i++) {
                KpiSnapshot.Ranked r = rows.get(i);
                double avg = r.average().doubleValue();
                int y = i * rowH + 8;
                g.setColor(Theme.text());
                g.drawString(r.name(), 0, y + 16);
                g.setColor(Theme.border());
                g.fillRoundRect(nameW, y + 6, bw, 10, 10, 10);
                g.setColor(avg >= 85 ? Theme.GOOD : avg >= 60 ? Theme.INFO : Theme.WARN);
                g.fillRoundRect(nameW, y + 6, (int) (bw * avg / 100 * progress), 10, 10, 10);
                g.setColor(Theme.muted());
                g.drawString(r.average().setScale(1, RoundingMode.HALF_UP).toPlainString(), w - valW + 8, y + 16);
            }
        }
    }

    /** Pass-rate ring. */
    public static final class Ring extends Animated {
        private int percent;

        public void setPercent(int percent) { this.percent = percent; play(); }

        @Override protected void draw(Graphics2D g, int w, int h) {
            int d = Math.min(w, h) - 28, x = (w - d) / 2, y = (h - d) / 2;
            g.setStroke(new BasicStroke(14, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Theme.border());
            g.drawOval(x, y, d, d);
            g.setColor(percent >= 75 ? Theme.GOOD : percent >= 50 ? Theme.WARN : Theme.BAD);
            g.drawArc(x, y, d, d, 90, (int) (-360 * percent / 100.0 * progress));
            g.setColor(Theme.text());
            g.setFont(Theme.font(Font.BOLD, 30));
            center(g, Math.round(percent * progress) + "%", w / 2, h / 2 + 10);
        }
    }

    private static Color slice(int i) {
        Color[] c = {Theme.GOOD, Theme.TEAL, Theme.INFO, Theme.WARN, Theme.ORANGE, Theme.BAD, Theme.accent()};
        return c[i % c.length];
    }

    private static Path2D polygon(double cx, double cy, double[] radii) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < radii.length; i++) {
            double a = -Math.PI / 2 + 2 * Math.PI * i / radii.length;
            double x = cx + Math.cos(a) * radii[i], y = cy + Math.sin(a) * radii[i];
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.closePath();
        return p;
    }

    /** Share of each category as a donut or a filled pie, with hover highlight and a legend with percentages. */
    public static final class Donut extends Animated {
        private Map<String, Integer> data = Map.of();
        private boolean pie;
        private int hover = -1;

        public Donut() {
            MouseAdapter m = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    int s = sliceAt(e.getX(), e.getY());
                    if (s != hover) { hover = s; repaint(); }
                }
                @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
            };
            addMouseMotionListener(m);
            addMouseListener(m);
        }

        public void setData(Map<String, Integer> data) { this.data = data; play(); }

        public void setPie(boolean pie) { this.pie = pie; play(); }

        private int donutSize() { return Math.min(getHeight() - 28, getWidth() / 2); }

        private int sliceAt(int mx, int my) {
            int d = donutSize(), total = data.values().stream().mapToInt(Integer::intValue).sum();
            double dx = mx - (14 + d / 2.0), dy = my - getHeight() / 2.0, dist = Math.hypot(dx, dy);
            if (total == 0 || dist > d / 2.0 || dist < (pie ? 0 : d / 2.0 - 30)) return -1;
            double angle = ((90 - Math.toDegrees(Math.atan2(-dy, dx))) % 360 + 360) % 360, acc = 0;
            int i = 0;
            for (int v : data.values()) {
                acc += 360.0 * v / total;
                if (angle < acc) return i;
                i++;
            }
            return -1;
        }

        @Override protected void draw(Graphics2D g, int w, int h) {
            int total = data.values().stream().mapToInt(Integer::intValue).sum();
            int d =donutSize(), x = 14, y = (h - d) / 2, ly = Math.max(24, (h - data.size() * 24) / 2 + 12);
            float stroke = pie ? d / 2f : 26;
            double inset = stroke / 2, arc = d - stroke;
            if (!pie) {
                g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL));
                g.setColor(Theme.border());
                g.draw(new Arc2D.Double(x + inset, y + inset, arc, arc, 0, 360, Arc2D.OPEN));
            }
            double start = 90;
            int i = 0;
            String hoverText = null;
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                int pct = total == 0 ? 0 : Math.round(100f * e.getValue() / total);
                double sweep = total == 0 ? 0 : -360.0 * e.getValue() / total * progress;
                g.setColor(slice(i));
                g.setStroke(new BasicStroke(i == hover ? stroke + 8 : stroke, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL));
                if (sweep != 0) g.draw(new Arc2D.Double(x + inset, y + inset, arc, arc, start, sweep, Arc2D.OPEN));
                start += sweep;
                if (i == hover) hoverText = e.getKey() + ": " + e.getValue() + " (" + pct + "%)";
                g.fillRoundRect(d + 44, ly - 11, 12, 12, 4, 4);
                g.setFont(Theme.font(Font.PLAIN, 13));
                g.setColor(Theme.text());
                g.drawString(e.getKey() + "   " + e.getValue() + "  (" + pct + "%)", d + 64, ly);
                ly += 24;
                i++;
            }
            if (hoverText != null) {
                tip(g, hoverText, x + d / 2, y + d / 2 + 4, x + d + 30);
            } else if (!pie) {
                g.setColor(Theme.text());
                g.setFont(Theme.font(Font.BOLD, 28));
                center(g, String.valueOf(total), x + d / 2, y + d / 2 + 10);
            }
        }
    }

    /** Values 0-100 along a line that draws itself left to right. */
    public static final class Line extends Animated {
        private List<KpiSnapshot.Ranked> points = List.of();

        public void setData(List<KpiSnapshot.Ranked> points) { this.points = points; play(); }

        private double yOf(int i, int top, int bottom) { return bottom - (bottom - top) * points.get(i).average().doubleValue() / 100; }

        @Override protected void draw(Graphics2D g, int w, int h) {
            int left = 36, right = w - 14, top = 14, bottom = h - 34, n = points.size();
            g.setFont(Theme.font(Font.PLAIN, 11));
            g.setStroke(new BasicStroke(1));
            for (int v = 0; v <= 100; v += 25) {
                int y = bottom - (bottom - top) * v / 100;
                g.setColor(Theme.border());
                g.drawLine(left, y, right, y);
                g.setColor(Theme.muted());
                g.drawString(String.valueOf(v), 6, y + 4);
            }
            if (n < 2) return;
            double reach = progress * (n - 1);
            Path2D path = new Path2D.Double();
            for (int i = 0; i < n; i++) {
                double x = left + (double) (right - left) * i / (n - 1), y = yOf(i, top, bottom);
                if (i == 0) { path.moveTo(x, y); continue; }
                if (i <= reach) { path.lineTo(x, y); continue; }
                double px = left + (double) (right - left) * (i - 1) / (n - 1), py = yOf(i - 1, top, bottom), f = reach - (i - 1);
                path.lineTo(px + (x - px) * f, py + (y - py) * f);
                break;
            }
            g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Theme.accent());
            g.draw(path);
            for (int i = 0; i < n; i++) {
                int x = (int) (left + (double) (right - left) * i / (n - 1)), y = (int) yOf(i, top, bottom);
                if (i <= reach) {
                    g.setColor(Theme.surface());
                    g.fillOval(x - 5, y - 5, 10, 10);
                    g.setColor(Theme.accent());
                    g.setStroke(new BasicStroke(2));
                    g.drawOval(x - 5, y - 5, 10, 10);
                }
                g.setColor(Theme.muted());
                center(g, points.get(i).name().split(" ")[0], x, h - 12);
            }
        }
    }

    /** One axis per subject, values 0-100. */
    public static final class Radar extends Animated {
        private List<KpiSnapshot.Ranked> axes = List.of();

        public void setData(List<KpiSnapshot.Ranked> axes) { this.axes = axes; play(); }

        @Override protected void draw(Graphics2D g, int w, int h) {
            int n = axes.size();
            g.setFont(Theme.font(Font.PLAIN, 12));
            if (n < 3) {
                g.setColor(Theme.muted());
                center(g, "Needs at least 3 subjects with marks", w / 2, h / 2);
                return;
            }
            double cx = w / 2.0, cy = h / 2.0, r = Math.min(w, h) / 2.0 - 42;
            g.setStroke(new BasicStroke(1));
            for (int ring = 1; ring <= 4; ring++) {
                double[] rr = new double[n];
                Arrays.fill(rr, r * ring / 4);
                g.setColor(Theme.border());
                g.draw(polygon(cx, cy, rr));
            }
            double[] values = new double[n];
            for (int i = 0; i < n; i++) {
                double a = -Math.PI / 2 + 2 * Math.PI * i / n;
                g.setColor(Theme.border());
                g.drawLine((int) cx, (int) cy, (int) (cx + Math.cos(a) * r), (int) (cy + Math.sin(a) * r));
                g.setColor(Theme.muted());
                center(g, axes.get(i).name(), (int) (cx + Math.cos(a) * (r + 22)), (int) (cy + Math.sin(a) * (r + 22)) + 4);
                values[i] = r * Math.max(0, Math.min(100, axes.get(i).average().doubleValue())) / 100 * progress;
            }
            Path2D shape = polygon(cx, cy, values);
            g.setColor(new Color(99, 102, 241, 80));
            g.fill(shape);
            g.setColor(Theme.accent());
            g.setStroke(new BasicStroke(2.5f));
            g.draw(shape);
        }
    }
}
