package com.codealpha.gradetracker.repository.sqlite;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.GradeScale;
import com.codealpha.gradetracker.repository.GradeScaleRepository;
import java.util.List;

public final class SqliteGradeScaleRepository implements GradeScaleRepository {
    @Override public GradeScale findActive(Db db) {
        GradeScale head = db.query("SELECT id, name, pass_percent FROM grade_scales WHERE active = 1",
                rs -> new GradeScale(rs.getLong(1), rs.getString(2), rs.getInt(3), List.of()))
                .stream().findFirst().orElseThrow(() -> new IllegalStateException("No active grade scale"));
        List<GradeScale.GradeBand> bands = db.query(
                "SELECT letter, min_percent, grade_points FROM grade_bands WHERE scale_id = ? ORDER BY min_percent DESC",
                rs -> new GradeScale.GradeBand(rs.getString(1), rs.getInt(2), rs.getInt(3)), head.id());
        return new GradeScale(head.id(), head.name(), head.passPercent(), bands);
    }
}
