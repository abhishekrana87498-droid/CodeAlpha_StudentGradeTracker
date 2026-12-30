# ADR 005: Soft delete and Command-based undo

Status: accepted

**Context.** Deleting a student must be recoverable without restoring backups.

**Decision.** Students get a deleted_at flag; UndoManager records Command objects (last 20) that restore or re-delete.

**Consequences.** Safe delete with undo and redo. Roll numbers of deleted students stay reserved until purged.
