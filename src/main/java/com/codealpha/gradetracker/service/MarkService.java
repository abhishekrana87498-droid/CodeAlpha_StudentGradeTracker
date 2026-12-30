package com.codealpha.gradetracker.service;

import com.codealpha.gradetracker.config.ConnectionProvider;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.*;
import com.codealpha.gradetracker.util.Marks;
import java.util.*;
import java.util.function.Supplier;

public final class MarkService {
    private final ConnectionProvider provider;
    private final CatalogRepository catalog;
    private final MarkRepository marks;
    private final AuditRepository audit;
    private final Supplier<Long> actor;

    public MarkService(ConnectionProvider provider, CatalogRepository catalog, MarkRepository marks,
                       AuditRepository audit, Supplier<Long> actor) {
        this.provider = provider; this.catalog = catalog; this.marks = marks; this.audit = audit; this.actor = actor;
    }

    /**
     * Validates and saves every row in ONE transaction: all rows are saved or none are.
     * Each change is audited with its old and new value.
     * @throws ValidationException when a mark is out of range or inconsistent with its status.
     */
    public void saveBatch(List<Mark> rows) {
        provider.runInTransaction(db -> {
            for (Mark m : rows) {
                Assessment a = catalog.findAssessment(db, m.assessmentId())
                        .orElseThrow(() -> new ValidationException("Unknown assessment " + m.assessmentId()));
                validate(m, a);
                Optional<Mark> old = marks.find(db, m.assessmentId(), m.studentId());
                marks.upsert(db, m);
                audit.insert(db, actor.get(), old.isPresent() ? "UPDATE" : "CREATE", "mark",
                        m.assessmentId() + ":" + m.studentId(), "old=" + describe(old.orElse(null)) + " new=" + describe(m));
            }
        });
    }

    private static void validate(Mark m, Assessment a) {
        if (m.status() == MarkStatus.GRADED) {
            if (m.marks() == null || m.marks() < 0 || m.marks() > a.maxMarks())
                throw new ValidationException("Marks must be between 0 and " + Marks.format(a.maxMarks()));
        } else if (m.marks() != null) {
            throw new ValidationException("ABSENT and EXCUSED entries must not have marks");
        }
    }

    private static String describe(Mark m) {
        return m == null ? "-" : m.status() + (m.marks() == null ? "" : ":" + Marks.format(m.marks()));
    }
}
