# Offline database

The POS uses PostgreSQL when it is reachable and keeps a local SQLite copy at
`data/pos-offline.db` in the project directory. When the application is run from
outside the project, set `pos.db.sqlite.path` (or `POS_DB_SQLITE_PATH`) to choose
the database file. The SQLite JDBC driver is included in `newLibs`.

The default `auto` mode falls back to SQLite when PostgreSQL cannot be reached.
Set `pos.db.mode=postgres` to require PostgreSQL, or `pos.db.mode=sqlite` to
force local storage. These settings can be supplied as Java system properties,
environment variables, or in `~/.farmsms-pos.properties`.

The local database is initially populated from PostgreSQL while online. A new,
empty SQLite file does not yet contain staff or menu setup and cannot take sales
until that data has been provisioned.

While online, successful database operations refresh the local copy. Edits made
in SQLite are tracked in `offline_change_log` and are never uploaded or merged
automatically. If PostgreSQL becomes reachable while local edits are pending,
the app preserves the SQLite file and continues using PostgreSQL; it does not
replace the local copy.

## Manual reconciliation

1. Close the POS and make backups of both databases.
2. Compare the local SQLite records with PostgreSQL. `offline_change_log`
   identifies the SQLite tables and operations that changed locally.
3. Manually apply the intended changes to PostgreSQL and verify them.
   If you insert rows with explicit numeric IDs, also update the corresponding
   PostgreSQL sequences so future generated IDs do not collide.
4. Only after reconciliation is complete, clear the local pending marker:

   ```sql
   UPDATE offline_state SET pending_changes = 0 WHERE id = 1;
   DELETE FROM offline_change_log;
   ```

5. Start the POS with PostgreSQL reachable. It will refresh the local SQLite
   copy from PostgreSQL.

Do not clear the pending marker before reconciling; the next successful online
refresh replaces the local tables with PostgreSQL data. Each terminal's local
database is independent. Offline changes from multiple terminals can conflict
and must be reconciled manually; the application does not merge them.
