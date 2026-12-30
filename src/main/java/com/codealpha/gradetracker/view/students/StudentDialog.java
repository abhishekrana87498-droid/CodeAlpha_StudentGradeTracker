package com.codealpha.gradetracker.view.students;

import com.codealpha.gradetracker.model.Student;
import com.codealpha.gradetracker.service.GradebookService;
import com.codealpha.gradetracker.util.Marks;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.swing.*;

/** Add / edit form with the student's details and one marks field per subject. Validation happens in the services. */
final class StudentDialog {
    /** marks maps assessmentId to the text typed (blank = no marks). */
    record Result(Student student, Map<Long, String> marks) { }

    private StudentDialog() { }

    static Optional<Result> ask(JFrame owner, Student initial, List<GradebookService.Column> columns, Map<Long, String> prefill) {
        JTextField roll = new JTextField(initial.rollNumber(), 18), name = new JTextField(initial.fullName());
        JTextField email = new JTextField(initial.email()), program = new JTextField(initial.program());
        JSpinner semester = new JSpinner(new SpinnerNumberModel(initial.semester(), 1, 12, 1));
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Roll number")); form.add(roll);
        form.add(new JLabel("Full name")); form.add(name);
        form.add(new JLabel("Email (optional)")); form.add(email);
        form.add(new JLabel("Program (optional)")); form.add(program);
        form.add(new JLabel("Semester")); form.add(semester);
        Map<Long, JTextField> markFields = new LinkedHashMap<>();
        if (!columns.isEmpty()) {
            form.add(new JLabel("Marks (leave blank if not graded)"));
            form.add(new JLabel(""));
        }
        for (GradebookService.Column c : columns) {
            JTextField f = new JTextField(prefill.getOrDefault(c.assessmentId(), ""));
            markFields.put(c.assessmentId(), f);
            form.add(new JLabel(c.subject() + "  (max " + new BigDecimal(Marks.format(c.maxMarks())).stripTrailingZeros().toPlainString() + ")"));
            form.add(f);
        }
        int answer = JOptionPane.showConfirmDialog(owner, form, initial.id() == 0 ? "Add student" : "Edit student",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return Optional.empty();
        Map<Long, String> typed = new LinkedHashMap<>();
        markFields.forEach((id, f) -> typed.put(id, f.getText().trim()));
        return Optional.of(new Result(new Student(initial.id(), roll.getText(), name.getText(), email.getText(),
                program.getText(), (Integer) semester.getValue()), typed));
    }
}
