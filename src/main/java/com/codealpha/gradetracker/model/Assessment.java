package com.codealpha.gradetracker.model;

import java.time.LocalDate;

/** maxMarks is in hundredths (100 marks = 10000). */
public record Assessment(long id, long subjectId, long termId, String name, AssessmentType type,
                         int maxMarks, int weightPercent, LocalDate heldOn, boolean published) { }
