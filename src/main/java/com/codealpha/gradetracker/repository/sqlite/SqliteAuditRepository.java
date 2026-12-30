package com.codealpha.gradetracker.repository.sqlite;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.AuditEntry;
import com.codealpha.gradetracker.repository.AuditRepository;
import java.util.List;

public final class SqliteAuditRepository implements AuditRepository {
    @Override public void insert(Db db, Long actorId, String action, String entity, String entityId, String details) {
        db.update("INSERT INTO audit_log(actor_id, action, entity, entity_id, details) VALUES (?,?,?,?,?)",
                actorId, action, entity, entityId, details);
    }

    @Override public List<AuditEntry> recent(Db db, int limit) {
        return db.query("SELECT a.created_at, COALESCE(u.username, 'system'), a.action, a.entity || ' ' || a.entity_id, a.details "
                + "FROM audit_log a LEFT JOIN users u ON u.id = a.actor_id ORDER BY a.id DESC LIMIT ?",
                rs -> new AuditEntry(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5)), limit);
    }
}
