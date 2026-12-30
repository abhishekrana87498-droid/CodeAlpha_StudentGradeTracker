package com.codealpha.gradetracker.repository;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.GradeScale;

public interface GradeScaleRepository {
    /** The single active scale with its bands sorted by minPercent descending. */
    GradeScale findActive(Db db);
}
