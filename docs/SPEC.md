# Requirements this project is built to
- Java 17, Swing, FlatLaf; plain javac with jars in lib\ (no Maven needed); offline; SQLite only.
- Keep the original behaviours: add/edit/delete students, average/highest/lowest, grade distribution,
  top performers, pass rate, sample data, report export.
- Original KPI definitions: class average = mean of student averages; highest/lowest = single scores;
  pass = average at or above the pass mark (50 by default); bands A+ 90, A 80, B 70, C 60, D 50, F below.
- Quality bar: layered architecture, no SQL outside repositories, no business rules in views, all DB work
  off the EDT, transactions for multi-row saves, audit log for every change, no floating point for marks,
  warning-free javac -Xlint:all, accessible and responsive UI (1366x768 at 100% and 1920x1080 at 150%).
- Planned: roles (student portal vs staff console), grade entry grid, analytics, reports, backup/restore.
