package com.codealpha.gradetracker.service;

import com.codealpha.gradetracker.config.*;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.*;
import com.codealpha.gradetracker.util.PasswordHasher;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

/** Sign-in, lockout (5 failures = 2 minutes), account management. Account actions require an ADMIN actor. */
public final class AuthService {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String BAD = "Wrong username or password";
    private static final Pattern USERNAME = Pattern.compile("\\w{3,20}");
    private static final Pattern NAME = Pattern.compile("[\\p{L} .'-]{2,60}");

    private record Outcome(User user, String error) { }

    private final ConnectionProvider provider;
    private final UserRepository users;
    private final AuditRepository audit;

    public AuthService(ConnectionProvider provider, UserRepository users, AuditRepository audit) {
        this.provider = provider; this.users = users; this.audit = audit;
    }

    /**
     * First run only: creates the starter accounts admin / teacher. Both MUST change their password at first sign-in.
     */
    public void seedDefaults() {
        provider.runInTransaction(db -> {
            if (users.count(db) > 0) return;
            create(db, "admin", "Administrator", Role.ADMIN, "Admin@123", true);
            create(db, "teacher", "Class Teacher", Role.TEACHER, "Teacher@123", true);
        });
    }

    public User login(String username, char[] password) {
        Outcome o = provider.inTransaction(db -> {
            UserRepository.Credentials c = users.findCredentials(db, username.trim()).orElse(null);
            if (c == null) return new Outcome(null, BAD);
            long id = c.user().id();
            if (!c.user().active()) return new Outcome(null, "This account is disabled");
            if (c.lockedUntil() != null && c.lockedUntil().compareTo(LocalDateTime.now().format(FMT)) > 0)
                return new Outcome(null, "Too many failed attempts. Try again in 2 minutes.");
            if (!PasswordHasher.matches(password, c.salt(), c.hash())) {
                int n = c.failedAttempts() + 1;
                users.recordFailure(db, id, n >= 5 ? 0 : n, n >= 5 ? LocalDateTime.now().plusMinutes(2).format(FMT) : null);
                return new Outcome(null, BAD);
            }
            users.clearFailures(db, id);
            audit.insert(db, id, "LOGIN", "user", String.valueOf(id), "");
            return new Outcome(c.user(), null);
        });
        if (o.error() != null) throw new ValidationException(o.error());
        return o.user();
    }

    public List<User> users(User actor) {
        requireAdmin(actor);
        return provider.read(users::findAll);
    }

    public List<AuditEntry> recentAudit(User actor, int limit) {
        requireAdmin(actor);
        return provider.read(db -> audit.recent(db, limit));
    }

    public void createUser(User actor, String username, String fullName, Role role, String password) {
        requireAdmin(actor);
        String u = username.trim(), n = fullName.trim();
        if (!USERNAME.matcher(u).matches()) throw new ValidationException("Username: 3-20 letters, digits or _");
        if (!NAME.matcher(n).matches()) throw new ValidationException("Name: 2-60 letters and spaces");
        checkPolicy(password);
        provider.runInTransaction(db -> {
            if (users.findCredentials(db, u).isPresent()) throw new ValidationException("Username already taken");
            long id = create(db, u, n, role, password, true);
            audit.insert(db, actor.id(), "CREATE", "user", String.valueOf(id), u + " " + role);
        });
    }

    public void resetPassword(User actor, long userId, String password) {
        requireAdmin(actor);
        checkPolicy(password);
        provider.runInTransaction(db -> {
            String salt = PasswordHasher.newSalt();
            users.updatePassword(db, userId, PasswordHasher.hash(password.toCharArray(), salt), salt, true);
            audit.insert(db, actor.id(), "RESET_PASSWORD", "user", String.valueOf(userId), "");
        });
    }

    public void setActive(User actor, long userId, boolean active) {
        requireAdmin(actor);
        if (actor.id() == userId && !active) throw new ValidationException("You cannot disable your own account");
        provider.runInTransaction(db -> {
            users.setActive(db, userId, active);
            audit.insert(db, actor.id(), active ? "ENABLE" : "DISABLE", "user", String.valueOf(userId), "");
        });
    }

    public void changePassword(User user, char[] oldPassword, char[] newPassword) {
        String fresh = new String(newPassword);
        checkPolicy(fresh);
        provider.runInTransaction(db -> {
            UserRepository.Credentials c = users.findCredentials(db, user.username())
                    .orElseThrow(() -> new ValidationException("Account not found"));
            if (!PasswordHasher.matches(oldPassword, c.salt(), c.hash())) throw new ValidationException("Current password is wrong");
            String salt = PasswordHasher.newSalt();
            users.updatePassword(db, user.id(), PasswordHasher.hash(newPassword, salt), salt, false);
            audit.insert(db, user.id(), "CHANGE_PASSWORD", "user", String.valueOf(user.id()), "");
        });
    }

    private long create(Db db, String username, String fullName, Role role, String password, boolean mustChange) {
        String salt = PasswordHasher.newSalt();
        return users.insert(db, username, fullName, role, PasswordHasher.hash(password.toCharArray(), salt), salt, mustChange);
    }

    private static void checkPolicy(String password) {
        if (password.length() < 8 || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*"))
            throw new ValidationException("Password needs at least 8 characters with a letter and a digit");
    }

    private static void requireAdmin(User actor) {
        if (actor == null || actor.role() != Role.ADMIN) throw new ValidationException("Admin access required");
    }
}
