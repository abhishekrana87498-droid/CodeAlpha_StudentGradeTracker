package com.codealpha.gradetracker.service;

import com.codealpha.gradetracker.config.ConnectionProvider;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.*;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Pattern;

public final class SubjectService {
    private static final Pattern CODE = Pattern.compile("[A-Z0-9]{3,10}");
    private static final Pattern NAME = Pattern.compile("[\\p{L}0-9 &.-]{2,40}");

    private final ConnectionProvider provider;
    private final CatalogRepository catalog;
    private final AuditRepository audit;
    private final Supplier<Long> actor;

    public SubjectService(ConnectionProvider provider, CatalogRepository catalog, AuditRepository audit, Supplier<Long> actor) {
        this.provider = provider; this.catalog = catalog; this.audit = audit; this.actor = actor;
    }

    /** Adds a subject with one "Final" assessment (100 marks, weight 100) in the latest term, so marks can be entered at once. */
    public void addSubject(String code, String name, int credits) {
        String c = code.trim().toUpperCase(), n = name.trim();
        if (!CODE.matcher(c).matches()) throw new ValidationException("Subject code: 3-10 letters or digits, e.g. MTH101");
        if (!NAME.matcher(n).matches()) throw new ValidationException("Subject name: 2-40 letters, digits or spaces");
        if (credits < 1 || credits > 10) throw new ValidationException("Credits must be between 1 and 10");
        provider.runInTransaction(db -> {
            if (catalog.findSubjects(db).stream().anyMatch(s -> s.code().equalsIgnoreCase(c)))
                throw new ValidationException("Subject code " + c + " already exists");
            List<Term> terms = catalog.findTerms(db);
            long termId;
            if (terms.isEmpty()) {
                LocalDate start = LocalDate.of(LocalDate.now().getYear(), 1, 1);
                termId = catalog.insertTerm(db, new Term(0, "Term 1", start, start.plusYears(1).minusDays(1)));
            } else {
                termId = terms.get(terms.size() - 1).id();
            }
            long subjectId = catalog.insertSubject(db, new Subject(0, c, n, credits));
            catalog.insertAssessment(db, new Assessment(0, subjectId, termId, "Final", AssessmentType.FINAL, 10000, 100, LocalDate.now(), true));
            audit.insert(db, actor.get(), "CREATE", "subject", String.valueOf(subjectId), c + " " + n);
        });
    }
}
