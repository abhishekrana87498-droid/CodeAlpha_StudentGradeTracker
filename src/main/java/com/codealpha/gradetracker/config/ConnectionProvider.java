package com.codealpha.gradetracker.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.sql.*;
import java.util.function.*;
import org.sqlite.SQLiteConfig;

/** Opens short-lived connections with foreign keys, WAL, a busy timeout and IMMEDIATE write transactions. */
public final class ConnectionProvider {
    private final String url;

    public ConnectionProvider(Path dbFile) {
        try { Files.createDirectories(dbFile.toAbsolutePath().getParent()); }
        catch (IOException e) { throw new UncheckedIOException(e); }
        this.url = "jdbc:sqlite:" + dbFile.toAbsolutePath();
    }

    private Connection open() throws SQLException {
        SQLiteConfig cfg = new SQLiteConfig();
        cfg.enforceForeignKeys(true);
        cfg.setBusyTimeout(5000);
        cfg.setJournalMode(SQLiteConfig.JournalMode.WAL);
        cfg.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        return DriverManager.getConnection(url, cfg.toProperties());
    }

    /** Read-only or single-statement work (auto-commit). */
    public <T> T read(Function<Db, T> work) {
        try (Connection c = open()) { return work.apply(new Db(c)); }
        catch (SQLException e) { throw new DataAccessException(e); }
    }

    /** All work in ONE transaction: commit on success, full rollback on any exception. */
    public <T> T inTransaction(Function<Db, T> work) {
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try {
                T result = work.apply(new Db(c));
                c.commit();
                return result;
            } catch (RuntimeException e) { c.rollback(); throw e; }
        } catch (SQLException e) { throw new DataAccessException(e); }
    }

    public void runInTransaction(Consumer<Db> work) {
        inTransaction(db -> { work.accept(db); return null; });
    }
}
