package com.codealpha.gradetracker.config;

/** Applies pending migrations. Safe to call on every start; each migration is atomic. */
public final class DatabaseInitializer {
    private DatabaseInitializer() { }

    public static void migrate(ConnectionProvider provider) {
        provider.runInTransaction(db -> db.execute(
                "CREATE TABLE IF NOT EXISTS schema_version (version INTEGER PRIMARY KEY, description TEXT NOT NULL, "
                + "applied_at TEXT NOT NULL DEFAULT (datetime('now','localtime')))"));
        int current = provider.read(db -> db.query("SELECT COALESCE(MAX(version), 0) FROM schema_version",
                rs -> rs.getInt(1)).get(0));
        for (Migrations.Migration m : Migrations.ALL) {
            if (m.version() <= current) continue;
            provider.runInTransaction(db -> {
                m.statements().forEach(db::execute);
                db.update("INSERT INTO schema_version(version, description) VALUES (?, ?)", m.version(), m.description());
            });
        }
    }
}
