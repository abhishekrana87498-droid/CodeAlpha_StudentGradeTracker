package com.codealpha.gradetracker.view.students;

import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.service.*;
import com.codealpha.gradetracker.util.Marks;
import com.codealpha.gradetracker.view.common.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Objects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.table.*;

/** All students with search, sort, add / edit / delete (undoable), per-student subject chart and CSV export. */
public final class StudentsPage extends JPanel {
    private record Data(List<StudentSummary> rows, List<GradebookService.Column> columns, Map<Long, Map<Long, Integer>> marks) { }

    private final AnalyticsService analytics;
    private final StudentService students;
    private final GradebookService gradebook;
    private final MarkService marks;
    private final UndoManager undo;
    private final JFrame frame;
    private final Runnable onChanged;
    private Data data = new Data(List.of(), List.of(), Map.of());
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Roll No", "Name", "Subjects", "Average", "Highest", "Lowest", "Grade"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Class<?> getColumnClass(int c) {
            return c == 2 ? Integer.class : c >= 3 && c <= 5 ? BigDecimal.class : String.class;
        }
    };
    private final JTable table = new HoverTable(model);
    private final JTextField search = new JTextField();
    private final Banner banner = new Banner();
    private final Charts.Radar detail = new Charts.Radar();
    private final JLabel detailTitle = Theme.label("Select a student", Font.BOLD, 15, Theme::text);

    public StudentsPage(AnalyticsService analytics, StudentService students, GradebookService gradebook,
                        MarkService marks, UndoManager undo, JFrame frame, Runnable onChanged) {
        super(new BorderLayout(Theme.S3, Theme.S3));
        this.analytics = analytics; this.students = students; this.gradebook = gradebook; this.marks = marks;
        this.undo = undo; this.frame = frame; this.onChanged = onChanged;
        setBorder(BorderFactory.createEmptyBorder(Theme.S4, Theme.S4, Theme.S4, Theme.S4));

        search.putClientProperty("JTextField.placeholderText", "Search by name or roll number...");
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { filter(); }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.S2, 0));
        buttons.setOpaque(false);
        buttons.add(Theme.primary(button("+ Add Student", this::add)));
        buttons.add(button("Edit", this::editSelected));
        buttons.add(button("Delete", this::deleteSelected));
        buttons.add(button("Export CSV", this::export));
        JPanel bar = new JPanel(new BorderLayout(Theme.S3, 0));
        bar.setOpaque(false);
        bar.add(search);
        bar.add(buttons, BorderLayout.EAST);

        Theme.styleTable(table);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showDetail(); });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 1) celebrate(); else if (e.getClickCount() == 2) editSelected(); }
        });
        table.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, sel, focus, r, c);
                setBorder(BorderFactory.createEmptyBorder(0, 46, 0, 4));
                return comp;
            }

            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                Avatar.paint(g2, String.valueOf(getText()), 8, (getHeight() - 28) / 2, 28);
                g2.dispose();
            }
        });
        table.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            private String grade = "-";

            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
                super.getTableCellRendererComponent(t, "", sel, focus, r, c);
                grade = String.valueOf(v);
                return this;
            }

            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Color col = grade.startsWith("A") ? Theme.GOOD : grade.equals("B") ? Theme.INFO : grade.equals("C") ? Theme.WARN
                        : grade.equals("D") ? Theme.ORANGE : grade.equals("F") ? Theme.BAD : Theme.muted();
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = 44, h = 22, x = 8, y = (getHeight() - h) / 2;
                g2.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), 45));
                g2.fillRoundRect(x, y, w, h, h, h);
                g2.setColor(col);
                g2.setFont(Theme.font(Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(grade, x + (w - fm.stringWidth(grade)) / 2, y + (h + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        });
        Card tableCard = new Card(new BorderLayout());
        tableCard.add(Theme.scroll(table));

        detail.setPreferredSize(new Dimension(360, 320));
        Card detailCard = new Card(new BorderLayout(0, Theme.S2));
        JPanel north = new JPanel(new BorderLayout(0, Theme.S2));
        north.setOpaque(false);
        north.add(detailTitle, BorderLayout.NORTH);
        north.add(banner, BorderLayout.SOUTH);
        detailCard.add(north, BorderLayout.NORTH);
        detailCard.add(detail);
        detailCard.add(Theme.label("Subject strengths (%). Marks are edited in Grade Entry", Font.PLAIN, 12, Theme::muted), BorderLayout.SOUTH);
        JPanel east = new JPanel(new BorderLayout());
        east.setOpaque(false);
        east.add(detailCard, BorderLayout.NORTH);

        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(Theme.label("Students", Font.BOLD, 24, Theme::text));
        titles.add(Theme.label("Search, add and analyse student records. Click a student to see their strengths.", Font.PLAIN, 13, Theme::muted));
        JPanel head = new JPanel(new BorderLayout(0, Theme.S3));
        head.setOpaque(false);
        head.add(titles, BorderLayout.NORTH);
        head.add(bar);
        add(head, BorderLayout.NORTH);
        add(tableCard);
        add(east, BorderLayout.EAST);
    }

    @Override protected void paintComponent(Graphics g) { g.setColor(Theme.bg()); g.fillRect(0, 0, getWidth(), getHeight()); }

    private JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    public void refresh() {
        Async.run(() -> new Data(analytics.studentSummaries(), gradebook.columns(), gradebook.marksByStudent()),
                this::show, e -> Toast.show(frame, "Could not load students: " + e.getMessage()));
    }

    private void show(Data d) {
        StudentSummary keep = selected();
        data = d;
        model.setRowCount(0);
        for (StudentSummary s : d.rows())
            model.addRow(new Object[]{s.rollNumber(), s.name(), s.subjects(), one(s.average()), one(s.highest()), one(s.lowest()), s.grade()});
        for (int i = 0; keep != null && i < d.rows().size(); i++) {
            if (d.rows().get(i).id() == keep.id()) {
                int view = table.convertRowIndexToView(i);
                if (view >= 0) table.setRowSelectionInterval(view, view);
            }
        }
        showDetail();
    }

    private static BigDecimal one(BigDecimal v) { return v == null ? null : v.setScale(1, RoundingMode.HALF_UP); }

    @SuppressWarnings("unchecked")
    private void filter() {
        TableRowSorter<TableModel> sorter = (TableRowSorter<TableModel>) table.getRowSorter();
        String q = search.getText().trim();
        sorter.setRowFilter(q.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(q), 0, 1));
    }

    private StudentSummary selected() {
        int v = table.getSelectedRow();
        return v < 0 ? null : data.rows().get(table.convertRowIndexToModel(v));
    }

    private void showDetail() {
        banner.collapse();
        StudentSummary s = selected();
        List<KpiSnapshot.Ranked> bars = new ArrayList<>();
        if (s == null) {
            detailTitle.setText("Select a student");
        } else {
            detailTitle.setText(s.name() + "  -  " + s.rollNumber());
            Map<Long, Integer> m = data.marks().getOrDefault(s.id(), Map.of());
            for (GradebookService.Column c : data.columns()) {
                Integer h = m.get(c.assessmentId());
                if (h != null) bars.add(new KpiSnapshot.Ranked(c.subject(), GradeCalculator.percent(h, c.maxMarks())));
            }
        }
        detail.setData(bars);
    }

    /** Clicking a top student shows a congratulation banner and confetti. */
    private void celebrate() {
        StudentSummary s = selected();
        if (s == null) return;
        List<String> wins = achievements(s);
        if (wins.isEmpty()) return;
        String joined = String.join(", ", wins);
        int last = joined.lastIndexOf(", ");
        if (last >= 0) joined = joined.substring(0, last) + " and " + joined.substring(last + 2);
        banner.showMessage("Congratulations, " + s.name().split(" ")[0] + "! You got " + joined + ".");
        Confetti.burst(frame);
    }

    private List<String> achievements(StudentSummary s) {
        List<String> out = new ArrayList<>();
        BigDecimal best = data.rows().stream().map(StudentSummary::average).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);
        if (best != null && s.average() != null && s.average().compareTo(best) == 0) out.add("the highest overall average in the class");
        for (GradebookService.Column c : data.columns()) {
            int max = data.marks().values().stream().map(m -> m.get(c.assessmentId())).filter(Objects::nonNull)
                    .mapToInt(Integer::intValue).max().orElse(-1);
            Integer mine = data.marks().getOrDefault(s.id(), Map.of()).get(c.assessmentId());
            if (mine != null && max > 0 && mine == max) out.add("the highest marks in " + c.subject());
        }
        return out;
    }

    private static String plain(int hundredths) { return new BigDecimal(Marks.format(hundredths)).stripTrailingZeros().toPlainString(); }

    private void add() { edit(new Student(0, "", "", "", "", 1), Map.of()); }

    private void editSelected() {
        StudentSummary s = selected();
        if (s == null) { Toast.show(frame, "Select a student first"); return; }
        Map<Long, String> prefill = new HashMap<>();
        data.marks().getOrDefault(s.id(), Map.of()).forEach((assessment, h) -> prefill.put(assessment, plain(h)));
        students.list().stream().filter(x -> x.id() == s.id()).findFirst().ifPresent(st -> edit(st, prefill));
    }

    /** Saves the student and any typed marks. Everything is checked before anything is written. */
    private void edit(Student initial, Map<Long, String> prefill) {
        Optional<StudentDialog.Result> input = StudentDialog.ask(frame, initial, data.columns(), prefill);
        if (input.isEmpty()) return;
        StudentDialog.Result r = input.get();
        Map<Long, Integer> parsed = new HashMap<>();
        for (GradebookService.Column c : data.columns()) {
            String text = r.marks().getOrDefault(c.assessmentId(), "");
            if (text.isEmpty()) continue;
            try {
                int h = Marks.parse(text);
                if (h > c.maxMarks()) throw new IllegalArgumentException();
                parsed.put(c.assessmentId(), h);
            } catch (IllegalArgumentException e) {
                JOptionPane.showMessageDialog(frame, c.subject() + ": enter marks between 0 and " + plain(c.maxMarks()),
                        "Please check", JOptionPane.WARNING_MESSAGE);
                edit(r.student(), r.marks());
                return;
            }
        }
        Map<Long, Map<Long, Integer>> allMarks = data.marks();
        Async.run(() -> {
            long id = initial.id() == 0 ? students.create(r.student()) : initial.id();
            if (initial.id() != 0) students.update(r.student());
            Map<Long, Integer> existing = allMarks.getOrDefault(id, Map.of());
            List<Mark> rows = new ArrayList<>();
            parsed.forEach((assessment, h) -> {
                if (!h.equals(existing.get(assessment))) rows.add(new Mark(0, assessment, id, h, MarkStatus.GRADED));
            });
            if (!rows.isEmpty()) marks.saveBatch(rows);
            return null;
        }, ok -> {
            Toast.show(frame, initial.id() == 0 ? "Student added" : "Student updated");
            onChanged.run();
        }, err -> {
            if (err instanceof ValidationException) {
                JOptionPane.showMessageDialog(frame, err.getMessage(), "Please check", JOptionPane.WARNING_MESSAGE);
                edit(r.student(), r.marks());
            } else {
                Toast.show(frame, "Could not save: " + err.getMessage());
            }
        });
    }

    private void deleteSelected() {
        StudentSummary s = selected();
        if (s == null) { Toast.show(frame, "Select a student first"); return; }
        int ok = JOptionPane.showConfirmDialog(frame, "Delete " + s.name() + "? You can undo with Ctrl+Z.",
                "Delete student", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        Async.run(() -> { students.delete(s.id(), undo); return null; }, done -> {
            Toast.show(frame, "Deleted " + s.name() + "  (Ctrl+Z to undo)");
            onChanged.run();
        }, err -> Toast.show(frame, "Could not delete: " + err.getMessage()));
    }

    private void export() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("student-report.csv"));
        if (fc.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) return;
        StringBuilder sb = new StringBuilder("\uFEFFRoll No,Name,Subjects,Average,Highest,Lowest,Grade\n");
        for (StudentSummary s : data.rows())
            sb.append(quote(s.rollNumber())).append(',').append(quote(s.name())).append(',').append(s.subjects()).append(',')
                    .append(num(s.average())).append(',').append(num(s.highest())).append(',').append(num(s.lowest()))
                    .append(',').append(s.grade()).append('\n');
        try {
            Files.writeString(fc.getSelectedFile().toPath(), sb, StandardCharsets.UTF_8);
            Toast.show(frame, "Report saved");
        } catch (IOException e) {
            Toast.show(frame, "Could not save: " + e.getMessage());
        }
    }

    private static String quote(String s) { return "\"" + s.replace("\"", "\"\"") + "\""; }

    private static String num(BigDecimal v) { return v == null ? "" : v.setScale(2, RoundingMode.HALF_UP).toPlainString(); }

    /** Gold banner that slides open under the student's name. */
    private static final class Banner extends JPanel {
        private final JLabel text = new JLabel();
        private int height;

        Banner() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            text.setForeground(Color.WHITE);
            text.setFont(Theme.font(Font.BOLD, 14));
            add(text);
            setPreferredSize(new Dimension(1, 0));
        }

        void showMessage(String message) {
            text.setText("<html><body style='width:260px'>" + message.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>");
            animateTo(92);
        }

        void collapse() { if (height > 0) animateTo(0); }

        private void animateTo(int target) {
            int from = height;
            Animator.run(300, p -> {
                height = (int) (from + (target - from) * p);
                setPreferredSize(new Dimension(1, height));
                revalidate();
                repaint();
            }, null);
        }

        @Override protected void paintComponent(Graphics g) {
            if (height <= 0) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, new Color(0xF59E0B), getWidth(), getHeight(), new Color(0xEA580C)));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g2.dispose();
        }
    }
}
