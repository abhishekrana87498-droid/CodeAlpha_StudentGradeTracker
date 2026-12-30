package com.codealpha.gradetracker.service;

import com.codealpha.gradetracker.config.*;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.*;
import java.math.*;
import java.util.*;

/** Dashboard KPIs, per-student summaries and per-subject statistics, all from one calculation pass. */
public final class AnalyticsService {
    private record Computed(GradeScale scale, List<StudentSummary> rows, BigDecimal high, BigDecimal low,
                            String topper, int total, List<SubjectStat> subjects, List<BigDecimal> scores) { }

    private final ConnectionProvider provider;
    private final StudentRepository students;
    private final CatalogRepository catalog;
    private final MarkRepository marks;
    private final GradeScaleRepository scales;

    public AnalyticsService(ConnectionProvider provider, StudentRepository students, CatalogRepository catalog,
                            MarkRepository marks, GradeScaleRepository scales) {
        this.provider = provider; this.students = students; this.catalog = catalog; this.marks = marks; this.scales = scales;
    }

    public List<StudentSummary> studentSummaries() { return provider.read(this::compute).rows(); }

    public List<SubjectStat> subjectStats() { return provider.read(this::compute).subjects(); }

    /** Count of graded scores per band: <40, 40s ... 80s, 90+. */
    public Map<String, Integer> scoreHistogram() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String k : new String[]{"<40", "40s", "50s", "60s", "70s", "80s", "90+"}) out.put(k, 0);
        for (BigDecimal s : provider.read(this::compute).scores()) {
            int v = s.intValue();
            out.merge(v < 40 ? "<40" : v >= 90 ? "90+" : (v / 10 * 10) + "s", 1, Integer::sum);
        }
        return out;
    }

    public KpiSnapshot dashboard() {
        Computed c = provider.read(this::compute);
        List<KpiSnapshot.Ranked> averages = c.rows().stream().filter(r -> r.average() != null)
                .map(r -> new KpiSnapshot.Ranked(r.name(), r.average())).toList();
        int passed = (int) averages.stream().filter(r -> c.scale().passed(r.average())).count();
        Map<String, Integer> distribution = new LinkedHashMap<>();
        c.scale().bands().forEach(b -> distribution.put(b.letter(), 0));
        averages.forEach(r -> distribution.merge(GradeCalculator.band(c.scale(), r.average()).letter(), 1, Integer::sum));
        List<KpiSnapshot.Ranked> top = averages.stream()
                .sorted(Comparator.comparing(KpiSnapshot.Ranked::average).reversed().thenComparing(KpiSnapshot.Ranked::name))
                .limit(5).toList();
        BigDecimal classAverage = averages.isEmpty() ? BigDecimal.ZERO
                : GradeCalculator.mean(averages.stream().map(KpiSnapshot.Ranked::average).toList());
        int passRate = averages.isEmpty() ? 0 : BigDecimal.valueOf(passed * 100L)
                .divide(BigDecimal.valueOf(averages.size()), 0, RoundingMode.HALF_UP).intValue();
        return new KpiSnapshot(c.total(), averages.size(), classAverage, c.high() == null ? BigDecimal.ZERO : c.high(),
                c.topper(), c.low() == null ? BigDecimal.ZERO : c.low(), passed, passRate, distribution, top);
    }

    private Computed compute(Db db) {
        GradeScale scale = scales.findActive(db);
        List<Student> all = students.findAll(db);
        List<Subject> subjects = catalog.findSubjects(db);
        Map<Long, List<Assessment>> bySubject = new LinkedHashMap<>();
        for (Term t : catalog.findTerms(db))
            for (Assessment a : catalog.findAssessments(db, t.id()))
                bySubject.computeIfAbsent(a.subjectId(), k -> new ArrayList<>()).add(a);
        Map<String, Mark> markOf = new HashMap<>();
        for (Mark m : marks.findAll(db)) markOf.put(m.assessmentId() + ":" + m.studentId(), m);

        Map<Long, List<BigDecimal>> perSubject = new HashMap<>();
        List<StudentSummary> rows = new ArrayList<>();
        BigDecimal high = null, low = null;
        String topper = "-";
        for (Student s : all) {
            List<BigDecimal> standings = new ArrayList<>();
            BigDecimal sHigh = null, sLow = null;
            for (Map.Entry<Long, List<Assessment>> e : bySubject.entrySet()) {
                List<GradeCalculator.Item> items = new ArrayList<>();
                for (Assessment a : e.getValue()) {
                    Mark m = markOf.get(a.id() + ":" + s.id());
                    items.add(new GradeCalculator.Item(a.weightPercent(), m == null ? null : m.marks(),
                            a.maxMarks(), m == null ? null : m.status()));
                    if (m != null && m.status() == MarkStatus.GRADED) {
                        BigDecimal p = GradeCalculator.percent(m.marks(), a.maxMarks());
                        perSubject.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).add(p);
                        if (sHigh == null || p.compareTo(sHigh) > 0) sHigh = p;
                        if (sLow == null || p.compareTo(sLow) < 0) sLow = p;
                        if (high == null || p.compareTo(high) > 0) { high = p; topper = s.fullName(); }
                        if (low == null || p.compareTo(low) < 0) low = p;
                    }
                }
                GradeCalculator.standing(items).ifPresent(st -> standings.add(st.percent()));
            }
            if (standings.isEmpty()) {
                rows.add(new StudentSummary(s.id(), s.rollNumber(), s.fullName(), 0, null, null, null, "-"));
            } else {
                BigDecimal avg = GradeCalculator.mean(standings);
                rows.add(new StudentSummary(s.id(), s.rollNumber(), s.fullName(), standings.size(), avg, sHigh, sLow,
                        GradeCalculator.band(scale, avg).letter()));
            }
        }
        List<SubjectStat> stats = new ArrayList<>();
        for (Subject sub : subjects) {
            List<BigDecimal> v = perSubject.get(sub.id());
            if (v != null) stats.add(stat(sub.name(), v, scale));
        }
        return new Computed(scale, rows, high, low, topper, all.size(), stats,
                perSubject.values().stream().flatMap(List::stream).toList());
    }

    private static SubjectStat stat(String name, List<BigDecimal> values, GradeScale scale) {
        List<BigDecimal> sorted = values.stream().sorted().toList();
        int n = sorted.size();
        BigDecimal mean = GradeCalculator.mean(values);
        BigDecimal median = n % 2 == 1 ? sorted.get(n / 2)
                : sorted.get(n / 2 - 1).add(sorted.get(n / 2)).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
        BigDecimal variance = values.stream().map(x -> x.subtract(mean).pow(2)).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(n), MathContext.DECIMAL64);
        BigDecimal sd = variance.sqrt(MathContext.DECIMAL64).setScale(2, RoundingMode.HALF_UP);
        long passed = values.stream().filter(scale::passed).count();
        int rate = BigDecimal.valueOf(passed * 100).divide(BigDecimal.valueOf(n), 0, RoundingMode.HALF_UP).intValue();
        return new SubjectStat(name, n, mean, sorted.get(n - 1), sorted.get(0), median, sd, rate);
    }
}
