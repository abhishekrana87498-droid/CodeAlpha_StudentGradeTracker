package com.codealpha.gradetracker.repository;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.Student;
import java.util.*;

/** Methods take a Db so a service can compose several repositories in one transaction. */
public interface StudentRepository {
    long insert(Db db, Student s);
    void update(Db db, Student s);
    Optional<Student> findById(Db db, long id);
    /** Excludes soft-deleted students. */
    List<Student> findAll(Db db);
    /** Includes soft-deleted students: their roll numbers stay reserved until purged. */
    Optional<Student> findByRoll(Db db, String roll);
    void softDelete(Db db, long id);
    void restore(Db db, long id);
}
