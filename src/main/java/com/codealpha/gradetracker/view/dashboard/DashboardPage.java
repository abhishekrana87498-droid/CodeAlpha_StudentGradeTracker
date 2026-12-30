package com.codealpha.gradetracker.view.dashboard;

import com.codealpha.gradetracker.model.KpiSnapshot;
import com.codealpha.gradetracker.view.common.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.*;

/** Dashboard: KPI cards that count up, animated charts, insights. Data loads off the EDT. */
public final class DashboardPage extends JScrollPane {
    private static final class Kpi {
        final Card card = new Card(new GridLayout(3, 1, 0, 2));
        final JLabel value = Theme.label("0", Font.BOLD, 30, Theme::text);
        final JLabel sub = Theme.label(" ", Font.PLAIN, 12, Theme::muted);

        Kpi(String name, Color accent, String icon) {
            card.setAccent(accent);
            card.setBadge(icon, accent);
            card.add(Theme.label(name.toUpperCase(), Font.BOLD, 11, Theme::muted));
            card.add(value);
            card.add(sub);
        }
    }

    private static final class Page extends JPanel implements Scrollable {
        Page(LayoutManager layout) { super(layout); }
        @Override protected void paintComponent(Graphics g) { g.setColor(Theme.bg()); g.fillRect(0, 0, getWidth(), getHeight()); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 96; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport v && v.getHeight() > getPreferredSize().height;
        }
    }

    private final Supplier<KpiSnapshot> loader;
    private final Supplier<Boolean> seeder;
    private final JFrame frame;
    private final Kpi total = new Kpi("Total students", Theme.accent(), "students"), average = new Kpi("Class average", Theme.INFO, "analytics"),
            highest = new Kpi("Highest score", Theme.GOOD, "star"), lowest = new Kpi("Lowest score", Theme.ORANGE, "down"), passRate = new Kpi("Pass rate", new Color(0x9333EA), "check");
    private final Charts.Bars bars = new Charts.Bars();
    private final Charts.Rows rows = new Charts.Rows();
    private final Charts.Ring ring = new Charts.Ring();
    private final JTextArea insights = new JTextArea();
    private final JPanel kpiGrid = new JPanel(new GridLayout(1, 5, Theme.S3, Theme.S3));
    private final JPanel body = new JPanel(new GridLayout(1, 2, Theme.S3, Theme.S3));
    private int kpiCols = 5, bodyCols = 2;
    private final JLabel greetLabel = new JLabel();
    private String greeting = "";

    public void setUserName(String name) { greetLabel.setText(greeting + ", " + name + "."); }

    public DashboardPage(Supplier<KpiSnapshot> loader, Supplier<Boolean> seeder, JFrame frame) {
        this.loader = loader; this.seeder = seeder; this.frame = frame;
        int hour = LocalTime.now().getHour();
        greeting = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        greetLabel.setText(greeting + ".");
        greetLabel.setFont(Theme.font(Font.BOLD, 28));
        greetLabel.setForeground(Color.WHITE);
        JLabel tagline = new JLabel("Manage grades, track class performance and export reports");
        tagline.setFont(Theme.font(Font.PLAIN, 13));
        tagline.setForeground(new Color(255, 255, 255, 215));
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(greetLabel);
        titles.add(tagline);
        JButton sample = new JButton("Load Sample Data");
        sample.putClientProperty("FlatLaf.style", "background: #FFFFFF; foreground: #4F46E5; borderWidth: 0; focusWidth: 0; arc: 12; margin: 6,16,6,16");
        sample.addActionListener(e -> loadSample());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(sample);
        JPanel header = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(0x4F46E5), getWidth(), getHeight(), new Color(0x9333EA)));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(Theme.S4, Theme.S4, Theme.S4, Theme.S4));
        header.add(titles);
        header.add(actions, BorderLayout.EAST);

        for (Kpi k : List.of(total, average, highest, lowest, passRate)) kpiGrid.add(k.card);
        kpiGrid.setOpaque(false);
        bars.setPreferredSize(new Dimension(400, 230));
        rows.setPreferredSize(new Dimension(400, 5 * 34 + 16));
        ring.setPreferredSize(new Dimension(220, 220));
        insights.setEditable(false);
        insights.setOpaque(false);
        insights.setLineWrap(true);
        insights.setWrapStyleWord(true);
        insights.setFont(Theme.font(Font.PLAIN, 14));
        // setText() would otherwise scroll the whole page down to the caret
        ((javax.swing.text.DefaultCaret) insights.getCaret()).setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);

        JPanel left = column(chart("Grade distribution", bars), chart("Top performers (average %)", rows));
        JPanel right = column(chart("Pass rate", ring), chart("Insights", insights));
        body.setOpaque(false);
        body.add(left);
        body.add(right);
        JPanel center = new JPanel(new BorderLayout(0, Theme.S3));
        center.setOpaque(false);
        center.add(kpiGrid, BorderLayout.NORTH);
        center.add(body);

        Page page = new Page(new BorderLayout(0, Theme.S3));
        page.setBorder(BorderFactory.createEmptyBorder(Theme.S4, Theme.S4, Theme.S4, Theme.S4));
        page.add(header, BorderLayout.NORTH);
        page.add(center);
        page.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { relayout(page.getWidth()); }
        });
        setBorder(null);
        setViewportView(page);
    }

    private static JPanel column(JComponent a, JComponent b) {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, Theme.S3));
        p.setOpaque(false);
        p.add(a);
        p.add(b);
        return p;
    }

    private static Card chart(String title, JComponent content) {
        Card c = new Card(new BorderLayout(0, Theme.S2));
        c.add(Theme.label(title, Font.BOLD, 15, Theme::text), BorderLayout.NORTH);
        c.add(content);
        return c;
    }

    /** Below 1150 px the KPIs wrap 3+2; below 900 px the two columns stack. */
    private void relayout(int width) {
        int k = width < 1150 ? 3 : 5, b = width < 900 ? 1 : 2;
        if (k != kpiCols) { kpiCols = k; kpiGrid.setLayout(new GridLayout(0, k, Theme.S3, Theme.S3)); kpiGrid.revalidate(); }
        if (b != bodyCols) { bodyCols = b; body.setLayout(new GridLayout(0, b, Theme.S3, Theme.S3)); body.revalidate(); }
    }

    public void refresh() {
        Async.run(loader, this::render, e -> Toast.show(frame, "Could not load data: " + e.getMessage()));
    }

    public void loadSample() {
        Async.run(seeder, loaded -> {
            Toast.show(frame, loaded ? "Sample data loaded" : "Data already exists, nothing changed");
            refresh();
        }, e -> Toast.show(frame, "Could not load sample data: " + e.getMessage()));
    }

    private void render(KpiSnapshot k) {
        total.sub.setText(k.gradedStudents() + " with grades");
        average.sub.setText("Mean of student averages");
        highest.sub.setText("Topper: " + k.topperName());
        lowest.sub.setText("Weakest single score");
        passRate.sub.setText(k.passed() + " of " + k.gradedStudents() + " passed");
        Animator.countUp(total.value, k.totalStudents(), 0, "", 0);
        Animator.countUp(average.value, k.classAverage().doubleValue(), 1, "", 60);
        Animator.countUp(highest.value, k.highest().doubleValue(), 1, "", 120);
        Animator.countUp(lowest.value, k.lowest().doubleValue(), 1, "", 180);
        Animator.countUp(passRate.value, k.passRatePercent(), 0, "%", 240);
        bars.setData(k.distribution());
        rows.setData(k.topPerformers());
        ring.setPercent(k.passRatePercent());
        insights.setText(String.join("\n\n", insightsFor(k)));
    }

    private static List<String> insightsFor(KpiSnapshot k) {
        if (k.gradedStudents() == 0) return List.of("No grades yet. Click Load Sample Data to explore the dashboard.");
        List<String> out = new ArrayList<>();
        KpiSnapshot.Ranked top = k.topPerformers().get(0);
        out.add("Top performer: " + top.name() + " with a " + top.average().setScale(1, RoundingMode.HALF_UP) + "% average.");
        int atRisk = k.gradedStudents() - k.passed();
        out.add(atRisk == 0 ? "Every graded student is above the pass mark."
                : atRisk + " student(s) are below the pass mark and need attention.");
        out.add("Class average is " + k.classAverage().setScale(1, RoundingMode.HALF_UP) + "% with a " + k.passRatePercent() + "% pass rate.");
        return out;
    }
}
