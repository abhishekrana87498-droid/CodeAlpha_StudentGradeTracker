# Phase records

Status legend: written = code exists but has not been compiled or run by its author.

## Open item (blocks Phases 2 and 5 integration)
The original project source (D:\CodeAlpha_StudentGradeTracker) has not been supplied. Still needed:
the importer for old saved data, the adapter that puts the database behind the old UI, wiring of the
old Load Sample Data button, and the ranked code review promised in Phase 1.

## Phase 1: design (documented)
Layered architecture, package tree, ER diagram, V1 schema, pinned jars, Windows commands,
per-page layout and animation table, risk register. See ARCHITECTURE.md.

## Phase 2: database foundation (written)
- config: AppConfig, Db (parameterised SQL helper), ConnectionProvider (foreign keys, WAL, busy timeout,
  IMMEDIATE transactions), Migrations (V1 schema and seeded grade scales), DatabaseInitializer
- model: Student, Subject, Term, Assessment, Mark, AssessmentType, MarkStatus; util.Marks (hundredths)
- repository: Student, Catalog (subjects, terms, assessments), Mark interfaces with SQLite implementations
- service.SampleDataService: idempotent "Load Sample Data"
- Check: GoldenSeedCheck, 10 checks (migrations twice, seed twice, KPI numbers, DB rejects marks above max,
  DB rejects duplicate roll numbers case-insensitively)
- Assumptions: sample marks were reconstructed from each student's Average, Highest and Lowest on the
  original dashboard; subject names, roll number CA110 and Sneha's lowest mark (92) are placeholders.

## Phase 3: services (written)
- GradeCalculator: percent, weighted standing (GRADED counts, ABSENT = 0, EXCUSED and ungraded ignored),
  pass boundary, letter bands (below pass is always the lowest band), SGPA weighted by credits
- StudentService: validation, case-insensitive roll check, soft delete and restore, undo/redo, audit rows
  in the same transaction
- MarkService.saveBatch: validates against assessment maximum and status, all rows or none, audits old and new
- AnalyticsService.dashboard(): the five KPIs, grade distribution, top 5, same definitions as the original app
- UndoManager (Command pattern, last 20), GradeScale and KpiSnapshot models, grade-scale and audit repositories
- Repository additions: findByRoll, findAssessment, mark find
- Check: Phase3Check, 31 checks
- Deferred: import, export and settings services; permission checks (need the Phase 6 login; services
  already take an actor hook that is null for now)

## Phase 4: UI shell and dashboard (written)
- view.common: Theme (tokens, light/dark, persisted), Animator (one shared timer, reduce motion), Async,
  Card, Toast, Charts (bars, ranked rows, ring), CommandPalette (Ctrl+K)
- view.AppFrame: sidebar with sliding indicator, top bar, fading page switches, theme toggle
- view.dashboard.DashboardPage: count-up KPIs, animated charts, insights, responsive wrap
- controller.AppController and Main: wiring and uncaught-exception dialog
- Pages 2 to 6 in the sidebar are placeholders until Phase 5
- Not done: Export Report, rotating log file

## Phase 5 to 7: planned
5. Students, student profile, subjects and assessments, grade entry, analytics, reports (delivered in parts)
6. Login, roles, student portal, settings with backup and restore
7. README polish, CI workflow, packaging, manual QA checklist, pom.xml update

## Corrections log
- The Phase 2 message said GoldenSeedCheck prints eight PASS lines; the correct number is 10.
