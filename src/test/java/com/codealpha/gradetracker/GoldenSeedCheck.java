package com.codealpha.gradetracker;

import com.codealpha.gradetracker.config.*;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.*;
import com.codealpha.gradetracker.repository.sqlite.*;
import com.codealpha.gradetracker.service.SampleDataService;
import java.math.*;
import java.nio.file.*;
import java.util.*;

/** Phase 2 smoke test: migrations, seed, repositories and DB-level constraints. Exit code 1 on failure. */
public final class GoldenSeedCheck {
    private static int failures;

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) throws Exception {
        ConnectionProvider provider = new ConnectionProvider(
                Files.createTempDirectory("gradetracker-check").resolve("check.db"));
        DatabaseInitializer.migrate(provider);
        DatabaseInitializer.migrate(provider); // must be idempotent
        StudentRepository students = new SqliteStudentRepository();
        MarkRepository marks = new SqliteMarkRepository();
        SampleDataService seeder = new SampleDataService(provider, students, new SqliteCatalogRepository(), marks);
        check("seed inserts data", seeder.seed());
        check("seed is idempotent", !seeder.seed());

        List<Student> all = provider.read(students::findAll);
        List<Mark> allMarks = provider.read(marks::findAll);
        Map<Long, List<Integer>> byStudent = new TreeMap<>();
        for (Mark m : allMarks) byStudent.computeIfAbsent(m.studentId(), k -> new ArrayList<>()).add(m.marks());
        List<BigDecimal> averages = new ArrayList<>();
        for (List<Integer> v : byStudent.values()) {
            long sum = v.stream().mapToLong(Integer::longValue).sum();
            averages.add(BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(v.size() * 100L), 2, RoundingMode.HALF_UP));
        }
        BigDecimal classAvg = averages.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(averages.size()), 1, RoundingMode.HALF_UP);
        long passed = averages.stream().filter(a -> a.compareTo(BigDecimal.valueOf(50)) >= 0).count();
        int[] cuts = {90, 80, 70, 60, 50, 0};
        int[] dist = new int[cuts.length];
        for (BigDecimal a : averages)
            for (int i = 0; i < cuts.length; i++)
                if (a.compareTo(BigDecimal.valueOf(cuts[i])) >= 0) { dist[i]++; break; }

        check("10 students", all.size() == 10);
        check("class average 75.1", classAvg.compareTo(new BigDecimal("75.1")) == 0);
        check("highest score 99.0", allMarks.stream().mapToInt(Mark::marks).max().orElse(-1) == 9900);
        check("lowest score 35.0", allMarks.stream().mapToInt(Mark::marks).min().orElse(-1) == 3500);
        check("pass rate 90% (9 of 10)", passed == 9 && passed * 100 / averages.size() == 90);
        check("distribution A+ 2, A 3, B 2, C 1, D 1, F 1", Arrays.equals(dist, new int[]{2, 3, 2, 1, 1, 1}));

        Mark sample = allMarks.get(0);
        boolean tooHigh = false;
        try {
            provider.runInTransaction(db -> marks.upsert(db,
                    new Mark(0, sample.assessmentId(), sample.studentId(), 10001, MarkStatus.GRADED)));
        } catch (DataAccessException expected) { tooHigh = true; }
        check("marks above max are rejected by the database", tooHigh);

        boolean duplicate = false;
        try { provider.runInTransaction(db -> students.insert(db, new Student(0, "ca101", "Duplicate", "", "", 1))); }
        catch (DataAccessException expected) { duplicate = true; }
        check("duplicate roll number is rejected (case-insensitive)", duplicate);

        System.out.println(failures == 0 ? "ALL CHECKS PASSED" : failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
