package com.codealpha.gradetracker.service;

/** A rule was broken by user input; the message is safe to show in the UI. */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) { super(message); }
}
