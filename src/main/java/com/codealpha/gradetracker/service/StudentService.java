package com.codealpha.gradetracker.service;

import com.codealpha.gradetracker.config.*;
import com.codealpha.gradetracker.model.Student;
import com.codealpha.gradetracker.repository.*;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/** Student rules: validation, soft delete, audit. Every change and its audit row share one transaction. */
public final class StudentService {
    private static final Pattern ROLL = Pattern.compile("[A-Za-z0-9_-]{2,20}");
    private static final Pattern NAME = Pattern.compile("[\\p{L} .'-]{2,60}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private final ConnectionProvider provider;
    private final StudentRepository students;
    private final AuditRepository audit;
    private final Supplier<Long> actor;

    /** actor supplies the signed-in user id (null until login arrives in Phase 6). */
    public StudentService(ConnectionProvider provider, StudentRepository students, AuditRepository audit, Supplier<Long> actor) {
        this.provider = provider; this.students = students; this.audit = audit; this.actor = actor;
    }

    public List<Student> list() { return provider.read(students::findAll); }

    /** @return the new student's id. @throws ValidationException with a user-facing message. */
    public long create(Student input) {
        Student s = validate(input);
        return provider.inTransaction(db -> {
            requireFreeRoll(db, s.rollNumber(), 0);
            long id = students.insert(db, s);
            audit.insert(db, actor.get(), "CREATE", "student", String.valueOf(id), s.rollNumber() + " " + s.fullName());
            return id;
        });
    }

    public void update(Student input) {
        Student s = validate(input);
        provider.runInTransaction(db -> {
            Student old = students.findById(db, s.id()).orElseThrow(() -> new ValidationException("Student not found"));
            requireFreeRoll(db, s.rollNumber(), s.id());
            students.update(db, s);
            audit.insert(db, actor.get(), "UPDATE", "student", String.valueOf(s.id()), old + " -> " + s);
        });
    }

    public void delete(long id) { setDeleted(id, true); }

    public void restore(long id) { setDeleted(id, false); }

    /** Soft delete that can be undone and redone through the UndoManager. */
    public void delete(long id, UndoManager undo) {
        delete(id);
        undo.record(new UndoManager.Command() {
            @Override public String label() { return "Delete student"; }
            @Override public void undo() { restore(id); }
            @Override public void redo() { delete(id); }
        });
    }

    static Student validate(Student s) {
        String roll = s.rollNumber().trim(), name = s.fullName().trim(), email = s.email().trim(), program = s.program().trim();
        if (!ROLL.matcher(roll).matches()) throw new ValidationException("Roll number: 2-20 letters, digits, - or _");
        if (!NAME.matcher(name).matches()) throw new ValidationException("Name: 2-60 letters, spaces, . ' or -");
        if (!email.isEmpty() && !EMAIL.matcher(email).matches()) throw new ValidationException("Email address is not valid");
        if (program.length() > 40) throw new ValidationException("Program: at most 40 characters");
        if (s.semester() < 1 || s.semester() > 12) throw new ValidationException("Semester must be between 1 and 12");
        return new Student(s.id(), roll, name, email, program, s.semester());
    }

    private void requireFreeRoll(Db db, String roll, long ownId) {
        students.findByRoll(db, roll).filter(other -> other.id() != ownId).ifPresent(other -> {
            throw new ValidationException("Roll number " + roll + " is already in use");
        });
    }

    private void setDeleted(long id, boolean deleted) {
        provider.runInTransaction(db -> {
            if (deleted) {
                students.findById(db, id).orElseThrow(() -> new ValidationException("Student not found"));
                students.softDelete(db, id);
            } else {
                students.restore(db, id);
            }
            audit.insert(db, actor.get(), deleted ? "DELETE" : "RESTORE", "student", String.valueOf(id), "");
        });
    }
}
