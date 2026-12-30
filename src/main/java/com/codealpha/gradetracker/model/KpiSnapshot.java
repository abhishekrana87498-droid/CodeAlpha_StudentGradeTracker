package com.codealpha.gradetracker.model;

import java.math.BigDecimal;
import java.util.*;

/** Dashboard numbers. Percentages have 2 decimals; highest/lowest are single assessment scores in percent. */
public record KpiSnapshot(int totalStudents, int gradedStudents, BigDecimal classAverage, BigDecimal highest,
                          String topperName, BigDecimal lowest, int passed, int passRatePercent,
                          Map<String, Integer> distribution, List<Ranked> topPerformers) {
    public record Ranked(String name, BigDecimal average) { }
}
