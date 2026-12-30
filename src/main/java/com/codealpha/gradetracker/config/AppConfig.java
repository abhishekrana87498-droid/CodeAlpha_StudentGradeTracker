package com.codealpha.gradetracker.config;

import java.nio.file.Path;

/** Central paths and constants. */
public final class AppConfig {
    public static final Path DB_FILE = Path.of("data", "gradetracker.db");

    private AppConfig() { }
}
