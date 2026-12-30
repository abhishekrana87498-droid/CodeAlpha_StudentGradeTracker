# CodeAlpha Student Grade Tracker v2

A database-backed rebuild of the Student Grade Tracker: SQLite storage, a tested service layer
(grade maths, validation, audit, undo) and an animated dashboard shell. Java 17, Swing, FlatLaf.

## Status
| Phase | Scope | State |
|---|---|---|
| 1 | Architecture, schema, jars, commands, page designs | Documented in docs/ARCHITECTURE.md |
| 2 | Database layer, models, repositories, sample data | Code written |
| 3 | GradeCalculator, services, audit, undo | Code written |
| 4 | App shell, command palette, animated dashboard | Code written |
| 5 | Students, profile, grades, analytics, reports | Planned |
| 6 | Login, roles, student portal, settings | Planned |
| 7 | CI, packaging, QA checklist, final docs | Planned |

The code has not been compiled or run yet by its author. Run `check.bat` first and report any error.

## Quick start (Windows, JDK 17 or newer)
1. `setup-lib.bat` downloads the four jars into `lib\` (or copy your existing ones there).
2. `check.bat` builds and runs both self-checks. Expect `ALL CHECKS PASSED` twice.
3. `run.bat` launches the app. Click **Load Sample Data** to fill the dashboard.

The database is created at `data\gradetracker.db` on first run.

## Records
- docs/PHASES.md: what each phase delivered, assumptions, checks, open items
- docs/ARCHITECTURE.md: layers, source files, ER diagram, schema notes, page and animation plan, risks
- docs/SPEC.md: the requirements this project is built to
- docs/adr/: five architecture decision records
