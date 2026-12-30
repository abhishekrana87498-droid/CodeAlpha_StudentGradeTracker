package com.codealpha.gradetracker.service;

import com.codealpha.gradetracker.model.*;
import java.math.*;
import java.util.*;

/** All grade maths lives here: BigDecimal, HALF_UP, 2 decimals. No floating point, no UI. */
public final class GradeCalculator {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /** status == null means "not graded yet". marks and maxMarks are hundredths. */
    public record Item(int weightPercent, Integer marks, int maxMarks, MarkStatus status) { }
    public record Standing(BigDecimal percent, boolean complete) { }
    public record CourseResult(int credits, int gradePoints) { }

    private GradeCalculator() { }

    public static BigDecimal percent(int marks, int maxMarks) {
        return BigDecimal.valueOf(marks).multiply(HUNDRED).divide(BigDecimal.valueOf(maxMarks), 2, RoundingMode.HALF_UP);
    }

    /**
     * GRADED counts, ABSENT counts as 0, EXCUSED is ignored, ungraded is ignored until graded.
     * Empty when nothing counts yet; complete only when every item is resolved.
     */
    public static Optional<Standing> standing(List<Item> items) {
        BigDecimal weighted = BigDecimal.ZERO;
        int counted = 0;
        boolean complete = true;
        for (Item i : items) {
            if (i.status() == null) { complete = false; continue; }
            if (i.status() == MarkStatus.EXCUSED) continue;
            BigDecimal pct = i.status() == MarkStatus.GRADED ? percent(i.marks(), i.maxMarks()) : BigDecimal.ZERO;
            weighted = weighted.add(pct.multiply(BigDecimal.valueOf(i.weightPercent())));
            counted += i.weightPercent();
        }
        if (counted == 0) return Optional.empty();
        return Optional.of(new Standing(weighted.divide(BigDecimal.valueOf(counted), 2, RoundingMode.HALF_UP), complete));
    }

    public static BigDecimal mean(List<BigDecimal> values) {
        if (values.isEmpty()) throw new IllegalArgumentException("No values");
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }

    /** Below the pass mark is always the lowest band (F), whatever the scale says. */
    public static GradeScale.GradeBand band(GradeScale scale, BigDecimal percent) {
        return scale.passed(percent) ? scale.bandFor(percent) : scale.bands().get(scale.bands().size() - 1);
    }

    /** sum(credits x points) / sum(credits); failed courses stay in the credit total. */
    public static BigDecimal sgpa(List<CourseResult> results) {
        long credits = 0, weighted = 0;
        for (CourseResult r : results) { credits += r.credits(); weighted += (long) r.credits() * r.gradePoints(); }
        if (credits == 0) throw new IllegalArgumentException("No credits");
        return BigDecimal.valueOf(weighted).divide(BigDecimal.valueOf(credits * 100), 2, RoundingMode.HALF_UP);
    }
}
