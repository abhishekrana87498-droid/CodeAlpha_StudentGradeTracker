package com.codealpha.gradetracker.model;

public record AuditEntry(String time, String user, String action, String item, String details) { }
