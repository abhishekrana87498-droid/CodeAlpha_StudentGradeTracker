package com.codealpha.gradetracker.model;

public record User(long id, String username, String fullName, Role role, boolean active, boolean mustChangePassword) { }
