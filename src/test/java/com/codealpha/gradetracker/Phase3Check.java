package com.codealpha.gradetracker;

import com.codealpha.gradetracker.config.*;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.*;
import com.codealpha.gradetracker.repository.sqlite.*;
import com.codealpha.gradetracker.service.*;
import java.math.*;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Supplier;

/** Phase 3 check: calculator rules, services, audit, atomic saves, undo and the dashboard golden numbers. */
public final class Phase3Check {
    private static int failures;

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }

    private static boolean rejects(Runnable r) {
        try { r.run(); return false; } catch (ValidationException e) { return true; }
    }

    private static boolean eq(BigDecimal actual, String expected) { return actual.compareTo(new BigDecimal(expected)) == 0; }

    public static void main(String[] args) throws Exception {
        ConnectionProvider provider = new ConnectionProvider(Files.createTempDirectory("gradetracker-p3").resolve("p3.db"));
        DatabaseInitializer.migrate(provider);
        StudentRepository students = new SqliteStudentRepository();
        CatalogRepository catalog = new SqliteCatalogRepository();
        MarkRepository marks = new SqliteMarkRepository();
        GradeScaleRepository scales = new SqliteGradeScaleRepository();
        AuditRepository audit = new SqliteAuditRepository();
        new SampleDataService(provider, students, catalog, marks).seed();
        Supplier<Long> nobody = () -> null;
        StudentService studentService = new StudentService(provider, students, audit, nobody);
        MarkService markService = new MarkService(provider, catalog, marks, audit, nobody);
        GradeScale scale = provider.read(scales::findActive);

        // Dashboard golden numbers (must match the original app)
        KpiSnapshot k = new AnalyticsService(provider, students, catalog, marks, scales).dashboard();
        check("dashboard: 10 students, 10 graded", k.totalStudents() == 10 && k.gradedStudents() == 10);
        check("dashboard: class average 75.1", k.classAverage().setScale(1, RoundingMode.HALF_UP).compareTo(new BigDecimal("75.1")) == 0);
        check("dashboard: highest 99 by Sneha Reddy", eq(k.highest(), "99") && k.topperName().equals("Sneha Reddy"));
        check("dashboard: lowest 35", eq(k.lowest(), "35"));
        check("dashboard: pass rate 90% (9 passed)", k.passed() == 9 && k.passRatePercent() == 90);
        check("dashboard: distribution", k.distribution().toString().equals("{A+=2, A=3, B=2, C=1, D=1, F=1}"));
        check("dashboard: top performer Sneha Reddy 95.60", k.topPerformers().get(0).name().equals("Sneha Reddy")
                && eq(k.topPerformers().get(0).average(), "95.6"));

        // Calculator
        check("active scale is Classic, pass 50", scale.name().startsWith("Classic") && scale.passPercent() == 50);
        check("percent 8750/10000 = 87.50", eq(GradeCalculator.percent(8750, 10000), "87.5"));
        check("percent rounds HALF_UP (2/3 = 66.67)", eq(GradeCalculator.percent(2, 3), "66.67"));
        var absent = GradeCalculator.standing(List.of(new GradeCalculator.Item(50, 8000, 10000, MarkStatus.GRADED),
                new GradeCalculator.Item(50, null, 10000, MarkStatus.ABSENT))).orElseThrow();
        check("ABSENT counts as zero (40.00, complete)", eq(absent.percent(), "40") && absent.complete());
        var excused = GradeCalculator.standing(List.of(new GradeCalculator.Item(50, 8000, 10000, MarkStatus.GRADED),
                new GradeCalculator.Item(50, null, 10000, MarkStatus.EXCUSED))).orElseThrow();
        check("EXCUSED is ignored (80.00)", eq(excused.percent(), "80"));
        var pending = GradeCalculator.standing(List.of(new GradeCalculator.Item(40, 9000, 10000, MarkStatus.GRADED),
                new GradeCalculator.Item(60, null, 10000, null))).orElseThrow();
        check("ungraded is ignored and not complete", eq(pending.percent(), "90") && !pending.complete());
        check("nothing graded gives no standing", GradeCalculator.standing(List.of()).isEmpty());
        check("pass boundary 49.99 fails, 50.00 passes", !scale.passed(new BigDecimal("49.99")) && scale.passed(new BigDecimal("50.00")));
        check("letters: 89.99 A, 90.00 A+, 42 F",
                GradeCalculator.band(scale, new BigDecimal("89.99")).letter().equals("A")
                && GradeCalculator.band(scale, new BigDecimal("90.00")).letter().equals("A+")
                && GradeCalculator.band(scale, new BigDecimal("42")).letter().equals("F"));
        check("SGPA 3.33", eq(GradeCalculator.sgpa(List.of(new GradeCalculator.CourseResult(4, 400),
                new GradeCalculator.CourseResult(2, 200))), "3.33"));

        // Student service
        int auditBefore = provider.read(db -> db.query("SELECT COUNT(*) FROM audit_log", rs -> rs.getInt(1)).get(0));
        long id = studentService.create(new Student(0, " CA900 ", "Test Student", "t@example.com", "BCA", 1));
        check("create trims and saves", studentService.list().size() == 11);
        check("duplicate roll rejected, case-insensitive", rejects(() -> studentService.create(new Student(0, "ca101", "Dup Student", "", "", 1))));
        check("invalid email rejected", rejects(() -> studentService.create(new Student(0, "CA901", "Bad Email", "nope", "", 1))));
        check("invalid semester rejected", rejects(() -> studentService.create(new Student(0, "CA902", "Bad Sem", "", "", 13))));
        studentService.update(new Student(id, "CA900", "Renamed Student", "t@example.com", "BCA", 2));
        check("update saves", studentService.list().stream().anyMatch(s -> s.fullName().equals("Renamed Student")));
        UndoManager undo = new UndoManager();
        studentService.delete(id, undo);
        check("delete hides the student", studentService.list().size() == 10);
        undo.undo();
        check("undo restores the student", studentService.list().size() == 11);
        undo.redo();
        check("redo deletes again", studentService.list().size() == 10);
        check("nothing left to redo", undo.redo().isEmpty());

        // Mark service
        long sid = studentService.list().get(0).id();
        Mark first = provider.read(db -> marks.findByStudent(db, sid)).get(0);
        Mark second = provider.read(db -> marks.findByStudent(db, sid)).get(1);
        check("batch with one bad row saves nothing", rejects(() -> markService.saveBatch(List.of(
                new Mark(0, first.assessmentId(), sid, 5000, MarkStatus.GRADED),
                new Mark(0, second.assessmentId(), sid, 10001, MarkStatus.GRADED)))));
        check("rolled-back row keeps its old value",
                provider.read(db -> marks.find(db, first.assessmentId(), sid)).orElseThrow().marks().equals(first.marks()));
        check("ABSENT with marks rejected", rejects(() -> markService.saveBatch(List.of(
                new Mark(0, first.assessmentId(), sid, 100, MarkStatus.ABSENT)))));
        int auditMid = provider.read(db -> db.query("SELECT COUNT(*) FROM audit_log", rs -> rs.getInt(1)).get(0));
        markService.saveBatch(List.of(new Mark(0, first.assessmentId(), sid, 7500, MarkStatus.GRADED)));
        check("valid batch saves the new value",
                provider.read(db -> marks.find(db, first.assessmentId(), sid)).orElseThrow().marks() == 7500);
        int auditAfter = provider.read(db -> db.query("SELECT COUNT(*) FROM audit_log", rs -> rs.getInt(1)).get(0));
        check("every change was audited", auditMid > auditBefore && auditAfter == auditMid + 1);

        System.out.println(failures == 0 ? "ALL CHECKS PASSED" : failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
