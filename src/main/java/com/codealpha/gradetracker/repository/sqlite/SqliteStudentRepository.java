package com.codealpha.gradetracker.repository.sqlite;

import com.codealpha.gradetracker.config.Db;
import com.codealpha.gradetracker.model.Student;
import com.codealpha.gradetracker.repository.StudentRepository;
import java.sql.*;
import java.util.*;

public final class SqliteStudentRepository implements StudentRepository {
    private static final String SELECT = "SELECT id, roll_number, full_name, email, program, semester FROM students";

    private static Student map(ResultSet rs) throws SQLException {
        return new Student(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getInt(6));
    }

    @Override public long insert(Db db, Student s) {
        return db.insert("INSERT INTO students(roll_number, full_name, email, program, semester) VALUES (?,?,?,?,?)",
                s.rollNumber(), s.fullName(), s.email(), s.program(), s.semester());
    }

    @Override public void update(Db db, Student s) {
        db.update("UPDATE students SET roll_number=?, full_name=?, email=?, program=?, semester=? WHERE id=?",
                s.rollNumber(), s.fullName(), s.email(), s.program(), s.semester(), s.id());
    }

    @Override public Optional<Student> findById(Db db, long id) {
        return db.query(SELECT + " WHERE id = ? AND deleted_at IS NULL", SqliteStudentRepository::map, id).stream().findFirst();
    }

    @Override public List<Student> findAll(Db db) {
        return db.query(SELECT + " WHERE deleted_at IS NULL ORDER BY roll_number", SqliteStudentRepository::map);
    }

    @Override public void softDelete(Db db, long id) {
        db.update("UPDATE students SET deleted_at = datetime('now','localtime') WHERE id = ? AND deleted_at IS NULL", id);
    }

    @Override public void restore(Db db, long id) {
        db.update("UPDATE students SET deleted_at = NULL WHERE id = ?", id);
    }

    @Override public Optional<Student> findByRoll(Db db, String roll) {
        return db.query(SELECT + " WHERE roll_number = ?", SqliteStudentRepository::map, roll).stream().findFirst();
    }
}
