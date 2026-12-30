package com.codealpha.gradetracker.model;

/** id is 0 for a student that has not been saved yet. */
public record Student(long id, String rollNumber, String fullName, String email, String program, int semester) { }
