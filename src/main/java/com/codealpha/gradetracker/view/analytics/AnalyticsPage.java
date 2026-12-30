package com.codealpha.gradetracker.view.analytics;

import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.service.AnalyticsService;
import com.codealpha.gradetracker.view.common.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Charts and statistics: grade share, score histogram, class curve, subject radar, ranking and a statistics table. */
public final class AnalyticsPage extends JScrollPane {
    private record Data(List<SubjectStat> subjects, List<StudentSummary> students, Map<String, Integer> grades, Map<String, Integer> histogram) { }

    private final AnalyticsService analytics;
    private final JFrame frame;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Subject", "Graded", "Mean", "Highest", "Lowest", "Median", "Std dev", "Pass %"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Class<?> getColumnClass(int c) { return c == 0 ? String.class : c == 1 || c == 7 ? Integer.class : BigDecimal.class; }
    };
    private final JTable table = new HoverTable(model);
    private final JScrollPane tableScroll = Theme.scroll(table);
    private final Charts.Donut donut = new Charts.Donut();
    private final Charts.Bars histogram = new Charts.Bars().accent();
    private final Charts.Line curve = new Charts.Line();
    private final Charts.Radar radar = new Charts.Radar();
    private final Charts.Rows ranking = new Charts.Rows();

    public AnalyticsPage(AnalyticsService analytics, JFrame frame) {
        this.analytics = analytics; this.frame = frame;
        Theme.styleTable(table);
        table.setAutoCreateRowSorter(true);
        for (JComponent c : new JComponent[]{donut, histogram, curve, radar}) c.setPreferredSize(new Dimension(300, 260));
        ranking.setPreferredSize(new Dimension(300, 8 * 34 + 16));

        JPanel grid = new JPanel(new GridLayout(0, 2, Theme.S3, Theme.S3));
        grid.setOpaque(false);
        grid.add(shareCard());
        grid.add(chart("Score distribution (all marks)", histogram));
        grid.add(chart("Class performance curve (student averages by roll number)", curve));
        grid.add(chart("Subject strengths (class mean %)", radar));
        grid.add(chart("Class ranking (average %)", ranking));
        Card tableCard = chart("Subject statistics (percent)", tableScroll);
        grid.add(tableCard);

        JPanel page = Theme.backdrop(new BorderLayout(0, Theme.S3));
        page.setBorder(BorderFactory.createEmptyBorder(Theme.S4, Theme.S4, Theme.S4, Theme.S4));
        page.add(Theme.label("Analytics", Font.BOLD, 24, Theme::text), BorderLayout.NORTH);
        page.add(grid);
        setBorder(null);
        getVerticalScrollBar().setUnitIncrement(16);
        setViewportView(page);
    }

    private Card shareCard() {
        JToggleButton donutButton = new JToggleButton("Donut", true), pieButton = new JToggleButton("Pie");
        ButtonGroup group = new ButtonGroup();
        group.add(donutButton);
        group.add(pieButton);
        donutButton.addActionListener(e -> donut.setPie(false));
        pieButton.addActionListener(e -> donut.setPie(true));
        JPanel toggles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        toggles.setOpaque(false);
        toggles.add(donutButton);
        toggles.add(pieButton);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Theme.label("Grade share  (hover a slice)", Font.BOLD, 15, Theme::text));
        head.add(toggles, BorderLayout.EAST);
        Card c = new Card(new BorderLayout(0, Theme.S2));
        c.add(head, BorderLayout.NORTH);
        c.add(donut);
        return c;
    }

    private static Card chart(String title, JComponent content) {
        Card c = new Card(new BorderLayout(0, Theme.S2));
        c.add(Theme.label(title, Font.BOLD, 15, Theme::text), BorderLayout.NORTH);
        c.add(content);
        return c;
    }

    public void refresh() {
        Async.run(() -> new Data(analytics.subjectStats(), analytics.studentSummaries(),
                        analytics.dashboard().distribution(), analytics.scoreHistogram()), this::show,
                e -> Toast.show(frame, "Could not load analytics: " + e.getMessage()));
    }

    private void show(Data d) {
        model.setRowCount(0);
        for (SubjectStat s : d.subjects())
            model.addRow(new Object[]{s.subject(), s.graded(), s.mean(), s.highest(), s.lowest(), s.median(), s.stdDev(), s.passRatePercent()});
        tableScroll.setPreferredSize(new Dimension(300, 260));
        List<StudentSummary> graded = d.students().stream().filter(s -> s.average() != null).toList();
        donut.setData(d.grades());
        histogram.setData(d.histogram());
        curve.setData(graded.stream().sorted(Comparator.comparing(StudentSummary::rollNumber))
                .map(s -> new KpiSnapshot.Ranked(s.name(), s.average())).toList());
        radar.setData(d.subjects().stream().map(s -> new KpiSnapshot.Ranked(s.subject(), s.mean())).toList());
        ranking.setData(graded.stream().sorted(Comparator.comparing(StudentSummary::average).reversed().thenComparing(StudentSummary::name))
                .limit(8).map(s -> new KpiSnapshot.Ranked(s.name(), s.average())).toList());
        revalidate();
    }
}
