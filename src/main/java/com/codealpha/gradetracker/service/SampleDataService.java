package com.codealpha.gradetracker.service;

import com.codealpha.gradetracker.config.ConnectionProvider;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.*;
import java.time.LocalDate;
import java.util.List;

/**
 * "Load Sample Data". The marks reproduce the Average / Highest / Lowest shown for each student on the
 * original dashboard; subject names, CA110 and Sneha's lowest mark (92) are placeholders.
 */
public final class SampleDataService {
    private record Sample(String roll, String name, int[] marks) { }

    private static final String[][] SUBJECTS = {{"MTH101", "Mathematics"}, {"PHY101", "Physics"},
            {"CHM101", "Chemistry"}, {"ENG101", "English"}, {"CSC101", "Computer Science"}};

    private static final List<Sample> SAMPLES = List.of(
            new Sample("CA101", "Aarav Sharma", new int[]{98, 93, 92, 90, 85}),
            new Sample("CA102", "Diya Patel", new int[]{88, 82, 80, 78, 75}),
            new Sample("CA103", "Rohan Mehta", new int[]{72, 69, 68, 66, 58}),
            new Sample("CA104", "Ananya Iyer", new int[]{94, 91, 90, 88, 85}),
            new Sample("CA105", "Kabir Singh", new int[]{60, 53, 52, 50, 45}),
            new Sample("CA106", "Meera Nair", new int[]{80, 77, 75, 73, 70}),
            new Sample("CA107", "Arjun Verma", new int[]{50, 43, 42, 40, 35}),
            new Sample("CA108", "Isha Gupta", new int[]{91, 88, 86, 84, 79}),
            new Sample("CA109", "Vihaan Rao", new int[]{77, 74, 72, 70, 68}),
            new Sample("CA110", "Sneha Reddy", new int[]{99, 97, 96, 94, 92}));

    private final ConnectionProvider provider;
    private final StudentRepository students;
    private final CatalogRepository catalog;
    private final MarkRepository marks;

    public SampleDataService(ConnectionProvider provider, StudentRepository students,
                             CatalogRepository catalog, MarkRepository marks) {
        this.provider = provider; this.students = students; this.catalog = catalog; this.marks = marks;
    }

    /** Idempotent and atomic: does nothing when students already exist. Returns true if data was inserted. */
    public boolean seed() {
        return provider.inTransaction(db -> {
            if (!students.findAll(db).isEmpty()) return false;
            long term = catalog.insertTerm(db, new Term(0, "Term 1", LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31)));
            long[] finals = new long[SUBJECTS.length];
            for (int i = 0; i < SUBJECTS.length; i++) {
                long subject = catalog.insertSubject(db, new Subject(0, SUBJECTS[i][0], SUBJECTS[i][1], 4));
                finals[i] = catalog.insertAssessment(db, new Assessment(0, subject, term, "Final",
                        AssessmentType.FINAL, 10000, 100, LocalDate.of(2026, 12, 15), true));
            }
            for (Sample s : SAMPLES) {
                long id = students.insert(db, new Student(0, s.roll(), s.name(), "", "", 1));
                for (int i = 0; i < finals.length; i++)
                    marks.upsert(db, new Mark(0, finals[i], id, s.marks()[i] * 100, MarkStatus.GRADED));
            }
            return true;
        });
    }
}
