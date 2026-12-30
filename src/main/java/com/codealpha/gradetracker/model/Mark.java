package com.codealpha.gradetracker.model;

/** marks is in hundredths and null unless status is GRADED. */
public record Mark(long id, long assessmentId, long studentId, Integer marks, MarkStatus status) { }
