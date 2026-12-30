package com.codealpha.gradetracker.model;

import java.math.BigDecimal;
import java.util.List;

/** bands must be sorted by minPercent descending. gradePoints are in hundredths (4.0 = 400). */
public record GradeScale(long id, String name, int passPercent, List<GradeBand> bands) {
    public record GradeBand(String letter, int minPercent, int gradePoints) { }

    public GradeBand bandFor(BigDecimal percent) {
        for (GradeBand b : bands) if (percent.compareTo(BigDecimal.valueOf(b.minPercent())) >= 0) return b;
        return bands.get(bands.size() - 1);
    }

    public boolean passed(BigDecimal percent) { return percent.compareTo(BigDecimal.valueOf(passPercent)) >= 0; }
}
