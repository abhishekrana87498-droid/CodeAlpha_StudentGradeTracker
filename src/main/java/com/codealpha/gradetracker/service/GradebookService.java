package com.codealpha.gradetracker.service;

import com.codealpha.gradetracker.config.ConnectionProvider;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.*;
import java.util.*;

/** Read model for the grade grid and the student detail panel. */
public final class GradebookService {
    /** One gradable column: an assessment with its subject name. */
    public record Column(long assessmentId, String subject, int maxMarks) { }

    private final ConnectionProvider provider;
    private final CatalogRepository catalog;
    private final MarkRepository marks;

    public GradebookService(ConnectionProvider provider, CatalogRepository catalog, MarkRepository marks) {
        this.provider = provider; this.catalog = catalog; this.marks = marks;
    }

    public List<Column> columns() {
        return provider.read(db -> {
            Map<Long, String> names = new HashMap<>();
            catalog.findSubjects(db).forEach(s -> names.put(s.id(), s.name()));
            List<Column> out = new ArrayList<>();
            for (Term t : catalog.findTerms(db))
                for (Assessment a : catalog.findAssessments(db, t.id()))
                    out.add(new Column(a.id(), names.getOrDefault(a.subjectId(), "?"), a.maxMarks()));
            return out;
        });
    }

    /** studentId -> (assessmentId -> marks in hundredths), GRADED marks only. */
    public Map<Long, Map<Long, Integer>> marksByStudent() {
        return provider.read(db -> {
            Map<Long, Map<Long, Integer>> out = new HashMap<>();
            for (Mark m : marks.findAll(db))
                if (m.status() == MarkStatus.GRADED)
                    out.computeIfAbsent(m.studentId(), k -> new HashMap<>()).put(m.assessmentId(), m.marks());
            return out;
        });
    }
}
