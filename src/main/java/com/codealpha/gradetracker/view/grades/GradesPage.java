package com.codealpha.gradetracker.view.grades;

import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.service.*;
import com.codealpha.gradetracker.util.Marks;
import com.codealpha.gradetracker.view.common.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.*;
import javax.swing.table.*;

/** Grade entry grid: one row per student, one column per subject. Edited cells turn amber until saved. */
public final class GradesPage extends JPanel {
    private record Data(List<Student> students, List<GradebookService.Column> columns, Map<Long, Map<Long, Integer>> marks) { }

    private final StudentService students;
    private final GradebookService gradebook;
    private final MarkService marks;
    private final SubjectService subjects;
    private final JFrame frame;
    private final Runnable onChanged;
    private Data data = new Data(List.of(), List.of(), Map.of());
    private final Set<String> dirty = new HashSet<>();
    private final DefaultTableModel model = new DefaultTableModel() {
        @Override public boolean isCellEditable(int r, int c) { return c >= 2; }
        @Override public void setValueAt(Object v, int r, int c) { super.setValueAt(v, r, c); dirty.add(r + ":" + c); }
    };
    private final JTable table = new HoverTable(model);

    public GradesPage(StudentService students, GradebookService gradebook, MarkService marks, SubjectService subjects, JFrame frame, Runnable onChanged) {
        super(new BorderLayout(Theme.S3, Theme.S3));
        this.students = students; this.gradebook = gradebook; this.marks = marks; this.subjects = subjects; this.frame = frame; this.onChanged = onChanged;
        setBorder(BorderFactory.createEmptyBorder(Theme.S4, Theme.S4, Theme.S4, Theme.S4));
        JPanel titles = new JPanel(new java.awt.GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(Theme.label("Grade entry", Font.BOLD, 24, Theme::text));
        titles.add(Theme.label("Click a cell, type the marks, press Enter. Edited cells turn amber. Then press Save changes.",
                Font.PLAIN, 13, Theme::muted));
        JButton save = new JButton("Save changes"), discard = new JButton("Discard"), addSubject = new JButton("+ Add Subject");
        addSubject.addActionListener(e -> addSubject());
        save.addActionListener(e -> save());
        discard.addActionListener(e -> refresh());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.S2, 0));
        buttons.setOpaque(false);
        buttons.add(addSubject);
        buttons.add(discard);
        buttons.add(Theme.primary(save));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(titles);
        head.add(buttons, BorderLayout.EAST);

        Theme.styleTable(table);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, sel, focus, r, c);
                if (!sel) comp.setBackground(dirty.contains(r + ":" + c) ? Theme.blend(t.getBackground(), Theme.WARN, 0.3) : t.getBackground());
                return comp;
            }
        });
        Card card = new Card(new BorderLayout());
        card.add(Theme.scroll(table));
        add(head, BorderLayout.NORTH);
        add(card);
    }

    @Override protected void paintComponent(Graphics g) { g.setColor(Theme.bg()); g.fillRect(0, 0, getWidth(), getHeight()); }

    public void refresh() {
        Async.run(() -> new Data(students.list(), gradebook.columns(), gradebook.marksByStudent()), this::show,
                e -> Toast.show(frame, "Could not load grades: " + e.getMessage()));
    }

    private void show(Data d) {
        data = d;
        List<String> headers = new ArrayList<>(List.of("Roll No", "Name"));
        for (GradebookService.Column c : d.columns()) headers.add(c.subject() + " (" + plain(c.maxMarks()) + ")");
        model.setRowCount(0);
        model.setColumnIdentifiers(headers.toArray());
        for (Student s : d.students()) {
            Object[] row = new Object[headers.size()];
            row[0] = s.rollNumber();
            row[1] = s.fullName();
            Map<Long, Integer> m = d.marks().getOrDefault(s.id(), Map.of());
            for (int i = 0; i < d.columns().size(); i++) {
                Integer h = m.get(d.columns().get(i).assessmentId());
                row[i + 2] = h == null ? "" : plain(h);
            }
            model.addRow(row);
        }
        dirty.clear();
    }

    private static String plain(int hundredths) { return new BigDecimal(Marks.format(hundredths)).stripTrailingZeros().toPlainString(); }

    private void save() {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        List<Mark> rows = new ArrayList<>();
        for (String key : dirty) {
            String[] p = key.split(":");
            int r = Integer.parseInt(p[0]), c = Integer.parseInt(p[1]);
            Object cell = model.getValueAt(r, c);
            String text = cell == null ? "" : cell.toString().trim();
            if (text.isEmpty()) continue;
            GradebookService.Column col = data.columns().get(c - 2);
            try {
                rows.add(new Mark(0, col.assessmentId(), data.students().get(r).id(), Marks.parse(text), MarkStatus.GRADED));
            } catch (IllegalArgumentException e) {
                warn("Row " + (r + 1) + ", " + col.subject() + ": enter marks as a number such as 87 or 87.5");
                return;
            }
        }
        if (rows.isEmpty()) { Toast.show(frame, "Nothing to save"); return; }
        Async.run(() -> { marks.saveBatch(rows); return rows.size(); }, n -> {
            Toast.show(frame, "Saved " + n + " marks");
            onChanged.run();
        }, err -> warn(err instanceof ValidationException ? err.getMessage() : "Could not save: " + err.getMessage()));
    }

    private void addSubject() {
        JTextField code = new JTextField(10), name = new JTextField();
        JSpinner credits = new JSpinner(new SpinnerNumberModel(4, 1, 10, 1));
        JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Subject code (e.g. MTH101)")); form.add(code);
        form.add(new JLabel("Subject name")); form.add(name);
        form.add(new JLabel("Credits")); form.add(credits);
        if (JOptionPane.showConfirmDialog(frame, form, "Add subject", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                != JOptionPane.OK_OPTION) return;
        Async.run(() -> { subjects.addSubject(code.getText(), name.getText(), (Integer) credits.getValue()); return null; },
                ok -> { Toast.show(frame, "Subject added. Enter its marks in the new column."); onChanged.run(); },
                err -> warn(err instanceof ValidationException ? err.getMessage() : "Could not add subject: " + err.getMessage()));
    }

    private void warn(String message) { JOptionPane.showMessageDialog(frame, message, "Please check", JOptionPane.WARNING_MESSAGE); }
}
