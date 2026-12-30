package com.codealpha.gradetracker.repository;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.*;
import java.util.*;

public interface UserRepository {
    record Credentials(User user, String hash, String salt, int failedAttempts, String lockedUntil) { }

    int count(Db db);
    Optional<Credentials> findCredentials(Db db, String username);
    List<User> findAll(Db db);
    long insert(Db db, String username, String fullName, Role role, String hash, String salt, boolean mustChange);
    void updatePassword(Db db, long id, String hash, String salt, boolean mustChange);
    void setActive(Db db, long id, boolean active);
    /** lockedUntil is null when the account is not locked. */
    void recordFailure(Db db, long id, int attempts, String lockedUntil);
    void clearFailures(Db db, long id);
}
