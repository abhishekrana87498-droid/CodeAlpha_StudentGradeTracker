package com.codealpha.gradetracker.repository.sqlite;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.MarkRepository;
import java.sql.*;
import java.util.*;

public final class SqliteMarkRepository implements MarkRepository {
    private static final String SELECT = "SELECT id, assessment_id, student_id, marks, status FROM marks";

    private static Mark map(ResultSet rs) throws SQLException {
        int raw = rs.getInt(4);
        Integer marks = rs.wasNull() ? null : raw;
        return new Mark(rs.getLong(1), rs.getLong(2), rs.getLong(3), marks, MarkStatus.valueOf(rs.getString(5)));
    }

    @Override public void upsert(Db db, Mark m) {
        db.update("INSERT INTO marks(assessment_id, student_id, marks, status) VALUES (?,?,?,?) "
                + "ON CONFLICT(assessment_id, student_id) DO UPDATE SET marks = excluded.marks, "
                + "status = excluded.status, updated_at = datetime('now','localtime')",
                m.assessmentId(), m.studentId(), m.marks(), m.status().name());
    }

    @Override public List<Mark> findAll(Db db) { return db.query(SELECT + " ORDER BY id", SqliteMarkRepository::map); }

    @Override public List<Mark> findByStudent(Db db, long studentId) {
        return db.query(SELECT + " WHERE student_id = ? ORDER BY id", SqliteMarkRepository::map, studentId);
    }

    @Override public Optional<Mark> find(Db db, long assessmentId, long studentId) {
        return db.query(SELECT + " WHERE assessment_id = ? AND student_id = ?", SqliteMarkRepository::map,
                assessmentId, studentId).stream().findFirst();
    }
}
