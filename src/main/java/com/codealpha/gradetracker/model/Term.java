package com.codealpha.gradetracker.model;

import java.time.LocalDate;

public record Term(long id, String name, LocalDate start, LocalDate end) { }
