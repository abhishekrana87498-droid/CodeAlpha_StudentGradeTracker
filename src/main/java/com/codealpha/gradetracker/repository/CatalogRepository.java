package com.codealpha.gradetracker.repository;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.*;
import java.util.*;

/** Subjects, terms and assessments. */
public interface CatalogRepository {
    long insertSubject(Db db, Subject s);
    List<Subject> findSubjects(Db db);
    long insertTerm(Db db, Term t);
    List<Term> findTerms(Db db);
    long insertAssessment(Db db, Assessment a);
    List<Assessment> findAssessments(Db db, long termId);
    Optional<Assessment> findAssessment(Db db, long id);
}
