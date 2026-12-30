package com.codealpha.gradetracker.repository;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.Mark;
import java.util.*;

public interface MarkRepository {
    /** Insert, or update when (assessment, student) already has a mark. */
    void upsert(Db db, Mark m);
    List<Mark> findAll(Db db);
    Optional<Mark> find(Db db, long assessmentId, long studentId);
    List<Mark> findByStudent(Db db, long studentId);
}
