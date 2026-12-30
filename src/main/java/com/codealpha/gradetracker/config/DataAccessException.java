package com.codealpha.gradetracker.config;

/** Unchecked wrapper for JDBC failures; repositories and services never leak SQLException. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(Throwable cause) { super(cause.getMessage(), cause); }
}
