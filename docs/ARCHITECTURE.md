# Architecture

## Layers
```
view  ->  controller  ->  service  ->  repository (interfaces)  ->  sqlite impl  ->  data/gradetracker.db
 EDT      Async helper    rules, validation,      no SQL outside       PreparedStatement only,
                          transactions, audit     this package         one ConnectionProvider
```
- Services are synchronous; the UI calls them off the EDT through Async.
- Repository methods take a Db so a service can run several of them in ONE transaction.
- Marks, maximum marks and grade points are stored as integer hundredths; all maths uses BigDecimal HALF_UP.
- Dates are ISO text; check-in style ranges are not used here, marks belong to (assessment, student).

## Source files
  src/main/java/com/codealpha/gradetracker/Main.java
  src/main/java/com/codealpha/gradetracker/config/AppConfig.java
  src/main/java/com/codealpha/gradetracker/config/ConnectionProvider.java
  src/main/java/com/codealpha/gradetracker/config/DataAccessException.java
  src/main/java/com/codealpha/gradetracker/config/DatabaseInitializer.java
  src/main/java/com/codealpha/gradetracker/config/Db.java
  src/main/java/com/codealpha/gradetracker/config/Migrations.java
  src/main/java/com/codealpha/gradetracker/controller/AppController.java
  src/main/java/com/codealpha/gradetracker/model/Assessment.java
  src/main/java/com/codealpha/gradetracker/model/AssessmentType.java
  src/main/java/com/codealpha/gradetracker/model/GradeScale.java
  src/main/java/com/codealpha/gradetracker/model/KpiSnapshot.java
  src/main/java/com/codealpha/gradetracker/model/Mark.java
  src/main/java/com/codealpha/gradetracker/model/MarkStatus.java
  src/main/java/com/codealpha/gradetracker/model/Student.java
  src/main/java/com/codealpha/gradetracker/model/Subject.java
  src/main/java/com/codealpha/gradetracker/model/Term.java
  src/main/java/com/codealpha/gradetracker/repository/AuditRepository.java
  src/main/java/com/codealpha/gradetracker/repository/CatalogRepository.java
  src/main/java/com/codealpha/gradetracker/repository/GradeScaleRepository.java
  src/main/java/com/codealpha/gradetracker/repository/MarkRepository.java
  src/main/java/com/codealpha/gradetracker/repository/StudentRepository.java
  src/main/java/com/codealpha/gradetracker/repository/sqlite/SqliteAuditRepository.java
  src/main/java/com/codealpha/gradetracker/repository/sqlite/SqliteCatalogRepository.java
  src/main/java/com/codealpha/gradetracker/repository/sqlite/SqliteGradeScaleRepository.java
  src/main/java/com/codealpha/gradetracker/repository/sqlite/SqliteMarkRepository.java
  src/main/java/com/codealpha/gradetracker/repository/sqlite/SqliteStudentRepository.java
  src/main/java/com/codealpha/gradetracker/service/AnalyticsService.java
  src/main/java/com/codealpha/gradetracker/service/GradeCalculator.java
  src/main/java/com/codealpha/gradetracker/service/MarkService.java
  src/main/java/com/codealpha/gradetracker/service/SampleDataService.java
  src/main/java/com/codealpha/gradetracker/service/StudentService.java
  src/main/java/com/codealpha/gradetracker/service/UndoManager.java
  src/main/java/com/codealpha/gradetracker/service/ValidationException.java
  src/main/java/com/codealpha/gradetracker/util/Marks.java
  src/main/java/com/codealpha/gradetracker/view/AppFrame.java
  src/main/java/com/codealpha/gradetracker/view/common/Animator.java
  src/main/java/com/codealpha/gradetracker/view/common/Async.java
  src/main/java/com/codealpha/gradetracker/view/common/Card.java
  src/main/java/com/codealpha/gradetracker/view/common/Charts.java
  src/main/java/com/codealpha/gradetracker/view/common/CommandPalette.java
  src/main/java/com/codealpha/gradetracker/view/common/Theme.java
  src/main/java/com/codealpha/gradetracker/view/common/Toast.java
  src/main/java/com/codealpha/gradetracker/view/dashboard/DashboardPage.java
  src/test/java/com/codealpha/gradetracker/GoldenSeedCheck.java
  src/test/java/com/codealpha/gradetracker/Phase3Check.java

## ER diagram
```
users 1 --- 0..1 students 1 ---< marks >--- 1 assessments >--- 1 subjects
  |                                              |
  |                                              +--- 1 terms
  +---< audit_log (actor_id, nullable)

grade_scales 1 ---< grade_bands          settings (key, value)
```
The full schema is in config/Migrations.java (single source of truth). Notable rules enforced by the database:
unique case-insensitive roll numbers and usernames, a CHECK tying marks to status, triggers that reject marks
above the assessment maximum, an append-only audit_log, and exactly one active grade scale.
Seeded scales: Classic (A+ >=90 ... F, pass 50), Indian 10-point (pass 40), 4.0 GPA (pass 60).

## Page and animation plan
| Page | Layout | Entry animation |
|---|---|---|
| Dashboard (built) | KPI strip, asymmetric two-column widgets | KPI count-up with stagger, charts grow in |
| Students | Filter bar, table, side drawer | Rows fade in, drawer slides |
| Student profile | Hero header, 2x2 widget grid | Slide in, radar expands, trend line draws |
| Subjects and assessments | Subject list, assessment cards with weight meter | Meter fills, badge pulses at 100 |
| Grade entry | Full-width grid, sticky name column, summary footer | Fade in, green flash on save |
| Analytics | Tab strip over chart canvas | Tabs cross-fade, charts tween |
| Reports | Report-type rail, live preview | Preview slides and fades |
| Settings | Sticky section nav | Section highlight slides |

## Risks
| Risk | Mitigation |
|---|---|
| Losing existing data | Back up old files before first run; the importer only reads them |
| Dashboard numbers drift | The two checks encode the original numbers and gate every phase |
| SQLite native library blocked | Run with -Dorg.sqlite.tmpdir=<writable folder> |
| Janky UI | Work off the EDT, one shared animation timer, reduce-motion setting |
