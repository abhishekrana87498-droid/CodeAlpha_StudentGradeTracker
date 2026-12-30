package com.codealpha.gradetracker.config;

import java.util.List;

/**
 * Versioned schema. One statement per entry because trigger bodies contain ';'.
 * Never edit a released migration; add a new one. Marks, max_marks and grade_points are stored in hundredths.
 */
final class Migrations {
    record Migration(int version, String description, List<String> statements) { }

    static final List<Migration> ALL = List.of(new Migration(1, "initial schema", List.of(
        """
        CREATE TABLE users (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          username TEXT NOT NULL UNIQUE COLLATE NOCASE CHECK (length(username) BETWEEN 3 AND 20),
          full_name TEXT NOT NULL,
          role TEXT NOT NULL CHECK (role IN ('STUDENT','TEACHER','ADMIN')),
          password_hash TEXT NOT NULL, salt TEXT NOT NULL,
          active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0,1)),
          must_change_password INTEGER NOT NULL DEFAULT 0 CHECK (must_change_password IN (0,1)),
          failed_attempts INTEGER NOT NULL DEFAULT 0, locked_until TEXT,
          created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')))""",
        """
        CREATE TABLE students (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          roll_number TEXT NOT NULL UNIQUE COLLATE NOCASE CHECK (length(roll_number) BETWEEN 2 AND 20),
          full_name TEXT NOT NULL CHECK (length(trim(full_name)) >= 2),
          email TEXT NOT NULL DEFAULT '', program TEXT NOT NULL DEFAULT '',
          semester INTEGER NOT NULL DEFAULT 1 CHECK (semester BETWEEN 1 AND 12),
          notes TEXT NOT NULL DEFAULT '',
          active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0,1)),
          user_id INTEGER UNIQUE REFERENCES users(id),
          deleted_at TEXT,
          created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')))""",
        """
        CREATE TABLE subjects (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          code TEXT NOT NULL UNIQUE COLLATE NOCASE, name TEXT NOT NULL,
          credits INTEGER NOT NULL DEFAULT 4 CHECK (credits BETWEEN 1 AND 10),
          active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0,1)))""",
        """
        CREATE TABLE terms (
          id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE,
          start_date TEXT NOT NULL, end_date TEXT NOT NULL, CHECK (end_date >= start_date))""",
        """
        CREATE TABLE assessments (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          subject_id INTEGER NOT NULL REFERENCES subjects(id),
          term_id INTEGER NOT NULL REFERENCES terms(id),
          name TEXT NOT NULL,
          type TEXT NOT NULL CHECK (type IN ('QUIZ','ASSIGNMENT','LAB','MIDTERM','PROJECT','FINAL')),
          max_marks INTEGER NOT NULL DEFAULT 10000 CHECK (max_marks > 0),
          weight_percent INTEGER NOT NULL CHECK (weight_percent BETWEEN 1 AND 100),
          held_on TEXT NOT NULL,
          published INTEGER NOT NULL DEFAULT 0 CHECK (published IN (0,1)),
          UNIQUE (subject_id, term_id, name))""",
        """
        CREATE TABLE marks (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          assessment_id INTEGER NOT NULL REFERENCES assessments(id),
          student_id INTEGER NOT NULL REFERENCES students(id),
          marks INTEGER,
          status TEXT NOT NULL DEFAULT 'GRADED' CHECK (status IN ('GRADED','ABSENT','EXCUSED')),
          updated_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
          UNIQUE (assessment_id, student_id),
          CHECK ((status = 'GRADED' AND marks IS NOT NULL AND marks >= 0)
              OR (status <> 'GRADED' AND marks IS NULL)))""",
        """
        CREATE TRIGGER trg_marks_max_ins BEFORE INSERT ON marks
        WHEN NEW.marks IS NOT NULL AND NEW.marks > (SELECT max_marks FROM assessments WHERE id = NEW.assessment_id)
        BEGIN SELECT RAISE(ABORT, 'MARKS_EXCEED_MAX'); END""",
        """
        CREATE TRIGGER trg_marks_max_upd BEFORE UPDATE OF marks ON marks
        WHEN NEW.marks IS NOT NULL AND NEW.marks > (SELECT max_marks FROM assessments WHERE id = NEW.assessment_id)
        BEGIN SELECT RAISE(ABORT, 'MARKS_EXCEED_MAX'); END""",
        """
        CREATE TABLE grade_scales (
          id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE,
          pass_percent INTEGER NOT NULL DEFAULT 50 CHECK (pass_percent BETWEEN 0 AND 100),
          active INTEGER NOT NULL DEFAULT 0 CHECK (active IN (0,1)))""",
        "CREATE UNIQUE INDEX uq_one_active_scale ON grade_scales(active) WHERE active = 1",
        """
        CREATE TABLE grade_bands (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          scale_id INTEGER NOT NULL REFERENCES grade_scales(id) ON DELETE CASCADE,
          letter TEXT NOT NULL,
          min_percent INTEGER NOT NULL CHECK (min_percent BETWEEN 0 AND 100),
          grade_points INTEGER NOT NULL,
          UNIQUE (scale_id, letter), UNIQUE (scale_id, min_percent))""",
        "CREATE TABLE settings (key TEXT PRIMARY KEY, value TEXT NOT NULL)",
        """
        CREATE TABLE audit_log (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          actor_id INTEGER REFERENCES users(id),
          action TEXT NOT NULL, entity TEXT NOT NULL,
          entity_id TEXT NOT NULL DEFAULT '', details TEXT NOT NULL DEFAULT '',
          created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')))""",
        "CREATE TRIGGER trg_audit_no_update BEFORE UPDATE ON audit_log BEGIN SELECT RAISE(ABORT, 'audit_log is append-only'); END",
        "CREATE TRIGGER trg_audit_no_delete BEFORE DELETE ON audit_log BEGIN SELECT RAISE(ABORT, 'audit_log is append-only'); END",
        "CREATE INDEX idx_students_list ON students(deleted_at, active, program, semester)",
        "CREATE INDEX idx_students_name ON students(full_name COLLATE NOCASE)",
        "CREATE INDEX idx_marks_student ON marks(student_id)",
        "CREATE INDEX idx_assess_subject ON assessments(subject_id, term_id)",
        "CREATE INDEX idx_audit_created ON audit_log(created_at)",
        "INSERT INTO grade_scales(id, name, pass_percent, active) VALUES (1,'Classic (A+ to F)',50,1),(2,'Indian 10-point',40,0),(3,'4.0 GPA',60,0)",
        """
        INSERT INTO grade_bands(scale_id, letter, min_percent, grade_points) VALUES
        (1,'A+',90,400),(1,'A',80,350),(1,'B',70,300),(1,'C',60,250),(1,'D',50,200),(1,'F',0,0),
        (2,'O',90,1000),(2,'A+',80,900),(2,'A',70,800),(2,'B+',60,700),(2,'B',50,600),(2,'C',40,500),(2,'F',0,0),
        (3,'A',90,400),(3,'B',80,300),(3,'C',70,200),(3,'D',60,100),(3,'F',0,0)"""
    )));

    private Migrations() { }
}
