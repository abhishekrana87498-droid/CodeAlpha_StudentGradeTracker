package com.codealpha.gradetracker.repository;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.AuditEntry;
import java.util.List;

public interface AuditRepository {
    /** actorId is null for the local/system user. The audit table is append-only. */
    void insert(Db db, Long actorId, String action, String entity, String entityId, String details);

    List<AuditEntry> recent(Db db, int limit);
}
