# ADR 001: SQLite instead of files

Status: accepted

**Context.** Grades lived in lists and files; the app needs queries, integrity and atomic saves.

**Decision.** Use SQLite through sqlite-jdbc with foreign keys, WAL and versioned migrations written in Java.

**Consequences.** Constraints and transactions protect the data. The jar grows to about 16 MB because it bundles native libraries.
