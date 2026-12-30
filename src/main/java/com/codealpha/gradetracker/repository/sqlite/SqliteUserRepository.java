package com.codealpha.gradetracker.repository.sqlite;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.UserRepository;
import java.sql.*;
import java.util.*;

public final class SqliteUserRepository implements UserRepository {
    private static final String COLS = "id, username, full_name, role, active, must_change_password";

    private static User user(ResultSet rs) throws SQLException {
        return new User(rs.getLong(1), rs.getString(2), rs.getString(3), Role.valueOf(rs.getString(4)),
                rs.getInt(5) == 1, rs.getInt(6) == 1);
    }

    @Override public int count(Db db) { return db.query("SELECT COUNT(*) FROM users", rs -> rs.getInt(1)).get(0); }

    @Override public Optional<Credentials> findCredentials(Db db, String username) {
        return db.query("SELECT " + COLS + ", password_hash, salt, failed_attempts, locked_until FROM users WHERE username = ?",
                rs -> new Credentials(user(rs), rs.getString(7), rs.getString(8), rs.getInt(9), rs.getString(10)), username)
                .stream().findFirst();
    }

    @Override public List<User> findAll(Db db) {
        return db.query("SELECT " + COLS + " FROM users ORDER BY username", SqliteUserRepository::user);
    }

    @Override public long insert(Db db, String username, String fullName, Role role, String hash, String salt, boolean mustChange) {
        return db.insert("INSERT INTO users(username, full_name, role, password_hash, salt, must_change_password) VALUES (?,?,?,?,?,?)",
                username, fullName, role.name(), hash, salt, mustChange ? 1 : 0);
    }

    @Override public void updatePassword(Db db, long id, String hash, String salt, boolean mustChange) {
        db.update("UPDATE users SET password_hash = ?, salt = ?, must_change_password = ?, failed_attempts = 0, locked_until = NULL WHERE id = ?",
                hash, salt, mustChange ? 1 : 0, id);
    }

    @Override public void setActive(Db db, long id, boolean active) { db.update("UPDATE users SET active = ? WHERE id = ?", active ? 1 : 0, id); }

    @Override public void recordFailure(Db db, long id, int attempts, String lockedUntil) {
        db.update("UPDATE users SET failed_attempts = ?, locked_until = ? WHERE id = ?", attempts, lockedUntil, id);
    }

    @Override public void clearFailures(Db db, long id) { db.update("UPDATE users SET failed_attempts = 0, locked_until = NULL WHERE id = ?", id); }
}
