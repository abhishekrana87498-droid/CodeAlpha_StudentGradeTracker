package com.codealpha.gradetracker.model;

import java.math.BigDecimal;

/** Class statistics for one subject, in percent. stdDev is the population standard deviation. */
public record SubjectStat(String subject, int graded, BigDecimal mean, BigDecimal highest, BigDecimal lowest,
                          BigDecimal median, BigDecimal stdDev, int passRatePercent) { }
