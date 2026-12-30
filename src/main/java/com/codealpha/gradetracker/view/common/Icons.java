package com.codealpha.gradetracker.view.common;

import java.awt.*;
import java.awt.geom.*;
import javax.swing.Icon;

/** Small vector icons drawn with Java2D, so they follow the theme colour and stay sharp at any DPI. */
public final class Icons {
    private Icons() { }

    /** An icon that takes the foreground colour of the component it is painted on. */
    public static Icon of(String name, int size) {
        return new Icon() {
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                draw((Graphics2D) g, name, size, c == null ? Theme.text() : c.getForeground(), x, y);
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    public static void draw(Graphics2D g0, String name, int size, Color color, int x, int y) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(x, y);
        g.setColor(color);
        g.setStroke(new BasicStroke(size / 11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double s = size;
        switch (name) {
            case "dashboard" -> {
                for (int i = 0; i < 4; i++)
                    g.draw(new RoundRectangle2D.Double(s * (i % 2 == 0 ? 0.1 : 0.56), s * (i < 2 ? 0.1 : 0.56), s * 0.34, s * 0.34, 3, 3));
            }
            case "students" -> {
                g.draw(new Ellipse2D.Double(s * 0.3, s * 0.08, s * 0.4, s * 0.4));
                g.draw(new Arc2D.Double(s * 0.12, s * 0.55, s * 0.76, s * 0.7, 0, 180, Arc2D.OPEN));
            }
            case "grades" -> {
                g.draw(new RoundRectangle2D.Double(s * 0.1, s * 0.1, s * 0.8, s * 0.8, 4, 4));
                g.draw(new Line2D.Double(s * 0.1, s * 0.4, s * 0.9, s * 0.4));
                g.draw(new Line2D.Double(s * 0.1, s * 0.65, s * 0.9, s * 0.65));
                g.draw(new Line2D.Double(s * 0.4, s * 0.1, s * 0.4, s * 0.9));
            }
            case "analytics" -> {
                double[] heights = {0.4, 0.7, 0.55};
                for (int i = 0; i < 3; i++) {
                    double bx = s * (0.2 + i * 0.3);
                    g.draw(new Line2D.Double(bx, s * 0.9, bx, s * (0.9 - heights[i])));
                }
            }
            case "admin" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(s * .5, s * .08); p.lineTo(s * .85, s * .22); p.lineTo(s * .85, s * .5);
                p.quadTo(s * .85, s * .8, s * .5, s * .93); p.quadTo(s * .15, s * .8, s * .15, s * .5);
                p.lineTo(s * .15, s * .22); p.closePath();
                g.draw(p);
            }
            case "star" -> {
                Path2D p = new Path2D.Double();
                for (int i = 0; i < 10; i++) {
                    double r = (i % 2 == 0 ? 0.42 : 0.18) * s, a = -Math.PI / 2 + i * Math.PI / 5;
                    double px = s / 2 + Math.cos(a) * r, py = s / 2 + Math.sin(a) * r;
                    if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
                }
                p.closePath();
                g.draw(p);
            }
            case "down" -> {
                g.draw(new Line2D.Double(s * .5, s * .15, s * .5, s * .8));
                g.draw(new Line2D.Double(s * .25, s * .55, s * .5, s * .82));
                g.draw(new Line2D.Double(s * .75, s * .55, s * .5, s * .82));
            }
            case "check" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(s * .2, s * .55); p.lineTo(s * .42, s * .76); p.lineTo(s * .82, s * .28);
                g.draw(p);
            }
            default -> g.draw(new Ellipse2D.Double(s * .2, s * .2, s * .6, s * .6));
        }
        g.dispose();
    }
}
