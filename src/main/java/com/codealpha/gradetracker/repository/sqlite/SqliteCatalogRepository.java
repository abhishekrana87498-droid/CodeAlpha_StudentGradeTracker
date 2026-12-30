package com.codealpha.gradetracker.repository.sqlite;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.CatalogRepository;
import java.time.LocalDate;
import java.sql.*;
import java.util.*;

public final class SqliteCatalogRepository implements CatalogRepository {
    @Override public long insertSubject(Db db, Subject s) {
        return db.insert("INSERT INTO subjects(code, name, credits) VALUES (?,?,?)", s.code(), s.name(), s.credits());
    }

    @Override public List<Subject> findSubjects(Db db) {
        return db.query("SELECT id, code, name, credits FROM subjects WHERE active = 1 ORDER BY code",
                rs -> new Subject(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getInt(4)));
    }

    @Override public long insertTerm(Db db, Term t) {
        return db.insert("INSERT INTO terms(name, start_date, end_date) VALUES (?,?,?)",
                t.name(), t.start().toString(), t.end().toString());
    }

    @Override public List<Term> findTerms(Db db) {
        return db.query("SELECT id, name, start_date, end_date FROM terms ORDER BY start_date",
                rs -> new Term(rs.getLong(1), rs.getString(2), LocalDate.parse(rs.getString(3)), LocalDate.parse(rs.getString(4))));
    }

    @Override public long insertAssessment(Db db, Assessment a) {
        return db.insert("INSERT INTO assessments(subject_id, term_id, name, type, max_marks, weight_percent, held_on, published) "
                + "VALUES (?,?,?,?,?,?,?,?)", a.subjectId(), a.termId(), a.name(), a.type().name(), a.maxMarks(),
                a.weightPercent(), a.heldOn().toString(), a.published() ? 1 : 0);
    }

    private static final String ASSESSMENT = "SELECT id, subject_id, term_id, name, type, max_marks, "
            + "weight_percent, held_on, published FROM assessments";

    private static Assessment mapAssessment(ResultSet rs) throws SQLException {
        return new Assessment(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getString(4),
                AssessmentType.valueOf(rs.getString(5)), rs.getInt(6), rs.getInt(7),
                LocalDate.parse(rs.getString(8)), rs.getInt(9) == 1);
    }

    @Override public List<Assessment> findAssessments(Db db, long termId) {
        return db.query(ASSESSMENT + " WHERE term_id = ? ORDER BY subject_id, held_on",
                SqliteCatalogRepository::mapAssessment, termId);
    }

    @Override public Optional<Assessment> findAssessment(Db db, long id) {
        return db.query(ASSESSMENT + " WHERE id = ?", SqliteCatalogRepository::mapAssessment, id).stream().findFirst();
    }
}
