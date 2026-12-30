package com.codealpha.gradetracker.model;

import java.math.BigDecimal;

/** One row of the student table. average, highest and lowest are null (grade "-") until the student has marks. */
public record StudentSummary(long id, String rollNumber, String name, int subjects, BigDecimal average,
                             BigDecimal highest, BigDecimal lowest, String grade) { }
