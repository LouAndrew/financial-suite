package shop_pos;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

final class ShopOfflineDatabase {

    private static final List<String> TABLES = List.of(
            "staff", "product", "customer", "business_settings", "customer_balance",
            "register_session", "sale", "sale_item", "stock_movement", "payment",
            "customer_account_entry", "cash_movement");
    private static final List<String> CHANGE_TABLES = List.of(
            "staff", "business_settings", "register_session", "sale", "sale_item",
            "stock_movement", "payment", "customer_account_entry", "cash_movement");
    private static final List<String> DELETE_ORDER = List.of(
            "customer_account_entry", "payment", "stock_movement", "sale_item", "sale",
            "cash_movement", "register_session", "customer_balance", "business_settings",
            "customer", "product", "staff");

    private final Path databasePath;
    private List<Column> columns = List.of();

    ShopOfflineDatabase(Path databasePath) {
        this.databasePath = databasePath;
    }

    Path getDatabasePath() {
        return databasePath;
    }

    Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    synchronized void prepare(Connection postgres) throws SQLException {
        try {
            Files.createDirectories(databasePath.getParent());
        } catch (IOException exception) {
            throw new SQLException("Could not create the local shop database directory.", exception);
        }
        loadColumns(postgres);
        try (Connection sqlite = connect(); Statement statement = sqlite.createStatement()) {
            for (String table : TABLES) {
                createTable(statement, table);
            }
            statement.execute("CREATE TABLE IF NOT EXISTS offline_state "
                    + "(id INTEGER PRIMARY KEY CHECK (id = 1), pending_changes INTEGER NOT NULL DEFAULT 0)");
            statement.execute("CREATE TABLE IF NOT EXISTS offline_change_log "
                    + "(id INTEGER PRIMARY KEY AUTOINCREMENT, table_name TEXT NOT NULL, "
                    + "operation TEXT NOT NULL, record_id TEXT NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS offline_balance_adjustment "
                    + "(customer_id INTEGER PRIMARY KEY, amount_owed NUMERIC NOT NULL)");
            statement.execute("INSERT OR IGNORE INTO offline_state (id, pending_changes) VALUES (1, 0)");
            for (String table : CHANGE_TABLES) {
                createChangeTriggers(statement, table);
            }
        }
    }

    boolean isProvisioned() throws SQLException {
        try (Connection connection = connect(); Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT (SELECT COUNT(*) FROM staff), (SELECT COUNT(*) FROM product)")) {
            return result.next() && result.getLong(1) > 0 && result.getLong(2) > 0;
        }
    }

    boolean hasPendingChanges() throws SQLException {
        try (Connection connection = connect(); Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT pending_changes FROM offline_state WHERE id = 1")) {
            return result.next() && result.getInt(1) != 0;
        }
    }

    synchronized boolean refreshFromPostgres(Connection postgres) throws SQLException {
        postgres.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
        postgres.setAutoCommit(false);
        try (Connection sqlite = connect()) {
            sqlite.setAutoCommit(false);
            try (Statement statement = sqlite.createStatement()) {
                statement.executeUpdate(
                        "UPDATE offline_state SET pending_changes = pending_changes WHERE id = 1");
                try (ResultSet state = statement.executeQuery(
                        "SELECT pending_changes FROM offline_state WHERE id = 1")) {
                    if (state.next() && state.getInt(1) != 0) {
                        sqlite.rollback();
                        postgres.rollback();
                        return false;
                    }
                }
                dropChangeTriggers(statement);
                for (String table : DELETE_ORDER) {
                    statement.executeUpdate("DELETE FROM " + quote(table));
                }
                statement.executeUpdate("DELETE FROM offline_balance_adjustment");
                for (String table : TABLES) {
                    copyTable(postgres, sqlite, table);
                }
                for (String table : CHANGE_TABLES) {
                    createChangeTriggers(statement, table);
                }
                sqlite.commit();
                postgres.commit();
                return true;
            } catch (SQLException exception) {
                rollback(sqlite, exception);
                rollback(postgres, exception);
                throw exception;
            }
        }
    }

    synchronized void synchronizeToPostgres(Connection postgres) throws SQLException {
        if (!hasPendingChanges()) {
            return;
        }
        postgres.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
        postgres.setAutoCommit(false);
        try (Connection sqlite = connect()) {
            sqlite.setAutoCommit(false);
            try (Statement statement = sqlite.createStatement()) {
                statement.executeUpdate(
                        "UPDATE offline_state SET pending_changes = pending_changes WHERE id = 1");
            }
            List<Change> changes = readChanges(sqlite);
            changes.sort(Comparator.comparingInt(this::syncOrder));
            for (Change change : changes) {
                syncChange(postgres, sqlite, change);
            }
            postgres.commit();
            try {
                try (Statement statement = sqlite.createStatement()) {
                    statement.executeUpdate("DELETE FROM offline_change_log");
                    statement.executeUpdate(
                            "UPDATE offline_state SET pending_changes = 0 WHERE id = 1");
                }
                sqlite.commit();
            } catch (SQLException exception) {
                rollback(sqlite, exception);
                throw new SQLException("PostgreSQL accepted the offline changes, but the local "
                        + "sync marker could not be cleared. Keep this database file and retry.", exception);
            }
        } catch (SQLException exception) {
            rollback(postgres, exception);
            throw exception;
        }
    }

    long nextLocalId(String table) throws SQLException {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT 1 FROM " + quote(table) + " WHERE id = ?")) {
            for (int attempt = 0; attempt < 100; attempt++) {
                int id = -ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE);
                statement.setInt(1, id);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        return id;
                    }
                }
            }
            throw new SQLException("Could not allocate a unique local " + table + " ID.");
        }
    }

    private void loadColumns(Connection postgres) throws SQLException {
        List<Column> result = new ArrayList<>();
        DatabaseMetaData metadata = postgres.getMetaData();
        for (String table : TABLES) {
            try (ResultSet rows = metadata.getColumns(null, "public", table, null)) {
                while (rows.next()) {
                    result.add(new Column(table, rows.getString("COLUMN_NAME"),
                            rows.getInt("DATA_TYPE"), rows.getString("TYPE_NAME"),
                            rows.getInt("NULLABLE") == DatabaseMetaData.columnNoNulls,
                            "YES".equalsIgnoreCase(rows.getString("IS_GENERATEDCOLUMN")),
                            rows.getString("COLUMN_DEF")));
                }
            }
        }
        for (String table : TABLES) {
            if (result.stream().noneMatch(column -> column.table().equals(table))) {
                throw new SQLException("Could not find the PostgreSQL table public." + table
                        + " needed for the local shop database.");
            }
            if (!table.equals("customer_balance") && result.stream().noneMatch(column ->
                    column.table().equals(table) && column.name().equalsIgnoreCase("id"))) {
                throw new SQLException("The PostgreSQL table public." + table
                        + " must have an id column for offline synchronization.");
            }
        }
        columns = List.copyOf(result);
    }

    private void createTable(Statement statement, String table) throws SQLException {
        List<Column> tableColumns = columnsFor(table);
        StringBuilder sql = new StringBuilder("CREATE TABLE IF NOT EXISTS ")
                .append(quote(table)).append(" (");
        for (int index = 0; index < tableColumns.size(); index++) {
            Column column = tableColumns.get(index);
            if (index > 0) {
                sql.append(", ");
            }
            sql.append(quote(column.name())).append(' ').append(sqliteType(column.jdbcType()));
            if (column.name().equalsIgnoreCase("id")) {
                sql.append(" PRIMARY KEY AUTOINCREMENT");
            } else if (table.equals("customer_balance")
                    && column.name().equalsIgnoreCase("customer_id")) {
                sql.append(" PRIMARY KEY");
            } else if (column.defaultValue() != null) {
                String defaultValue = sqliteDefault(column.defaultValue());
                if (defaultValue != null) {
                    if (column.notNull()) {
                        sql.append(" NOT NULL");
                    }
                    sql.append(" DEFAULT ").append(defaultValue);
                }
            } else if (column.notNull()) {
                sql.append(" NOT NULL");
            }
        }
        statement.execute(sql.append(')').toString());
    }

    private void createChangeTriggers(Statement statement, String table) throws SQLException {
        for (String operation : List.of("INSERT", "UPDATE", "DELETE")) {
            String suffix = operation.toLowerCase();
            String triggerName = quote("offline_dirty_" + table + "_" + suffix);
            String record = operation.equals("DELETE") ? "OLD.id" : "NEW.id";
            statement.execute("CREATE TRIGGER IF NOT EXISTS " + triggerName + " AFTER "
                    + operation + " ON " + quote(table) + " BEGIN "
                    + "UPDATE offline_state SET pending_changes = 1 WHERE id = 1; "
                    + "INSERT INTO offline_change_log (table_name, operation, record_id) VALUES ('"
                    + table + "', '" + operation + "', CAST(" + record + " AS TEXT)); END");
        }
    }

    private void dropChangeTriggers(Statement statement) throws SQLException {
        for (String table : CHANGE_TABLES) {
            for (String operation : List.of("INSERT", "UPDATE", "DELETE")) {
                statement.execute("DROP TRIGGER IF EXISTS "
                        + quote("offline_dirty_" + table + "_" + operation.toLowerCase()));
            }
        }
    }

    private void copyTable(Connection postgres, Connection sqlite, String table) throws SQLException {
        List<Column> tableColumns = columnsFor(table);
        String names = tableColumns.stream().map(column -> quote(column.name()))
                .reduce((left, right) -> left + ", " + right).orElseThrow();
        String placeholders = String.join(", ", java.util.Collections.nCopies(tableColumns.size(), "?"));
        try (Statement source = postgres.createStatement();
             ResultSet rows = source.executeQuery("SELECT " + names + " FROM " + quote(table));
             PreparedStatement target = sqlite.prepareStatement(
                     "INSERT INTO " + quote(table) + " (" + names + ") VALUES (" + placeholders + ")")) {
            while (rows.next()) {
                for (int index = 0; index < tableColumns.size(); index++) {
                    Object value = rows.getObject(index + 1);
                    bind(target, index + 1, value, tableColumns.get(index).jdbcType(), true);
                }
                target.addBatch();
            }
            target.executeBatch();
        }
    }

    private List<Change> readChanges(Connection sqlite) throws SQLException {
        Map<RowKey, Change> latest = new LinkedHashMap<>();
        try (Statement statement = sqlite.createStatement();
             ResultSet rows = statement.executeQuery(
                     "SELECT table_name, operation, record_id FROM offline_change_log ORDER BY id")) {
            while (rows.next()) {
                String table = rows.getString(1);
                String id = rows.getString(3);
                RowKey key = new RowKey(table, id);
                Change prior = latest.get(key);
                String operation = prior != null && prior.operation().equals("INSERT")
                        ? "INSERT" : rows.getString(2);
                latest.put(key, new Change(table, operation, id));
            }
        }
        return new ArrayList<>(latest.values());
    }

    private void syncChange(Connection postgres, Connection sqlite, Change change)
            throws SQLException {
        if (change.operation().equals("DELETE")) {
            if (isNumeric(change.id())) {
                try (PreparedStatement delete = postgres.prepareStatement(
                        "DELETE FROM " + quote(change.table()) + " WHERE id = ?")) {
                    delete.setLong(1, Long.parseLong(change.id()));
                    delete.executeUpdate();
                }
            }
            return;
        }

        Map<String, Object> row = readRow(sqlite, change.table(), change.id());
        if (row.isEmpty()) {
            return;
        }
        if (change.operation().equals("INSERT")) {
            insertRow(postgres, change.table(), row);
            return;
        }

        updateRow(postgres, change.table(), row, change.id());
    }

    private void insertRow(Connection postgres, String table, Map<String, Object> row)
            throws SQLException {
        List<Column> insertColumns = columnsFor(table).stream()
                .filter(column -> !column.generated())
                .filter(column -> row.get(column.name()) != null || column.defaultValue() == null)
                .toList();
        if (insertColumns.isEmpty()) {
            throw new SQLException("No writable columns found for " + table + ".");
        }
        String names = insertColumns.stream().map(column -> quote(column.name()))
                .reduce((left, right) -> left + ", " + right).orElseThrow();
        String placeholders = String.join(", ", java.util.Collections.nCopies(insertColumns.size(), "?"));
        String sql = "INSERT INTO " + quote(table) + " (" + names + ") OVERRIDING SYSTEM VALUE "
                + "VALUES (" + placeholders + ") ON CONFLICT (id) DO NOTHING RETURNING id";
        try (PreparedStatement insert = postgres.prepareStatement(sql)) {
            for (int index = 0; index < insertColumns.size(); index++) {
                Column column = insertColumns.get(index);
                bind(insert, index + 1, row.get(column.name()), column.jdbcType(), false);
            }
            try (ResultSet result = insert.executeQuery()) {
                if (result.next()) {
                    return;
                }
            }
        }
        verifyExistingInsert(postgres, table, insertColumns, row);
    }

    private void verifyExistingInsert(Connection postgres, String table, List<Column> columns,
            Map<String, Object> row) throws SQLException {
        List<Column> comparedColumns = columns.stream()
                .filter(column -> !column.name().equalsIgnoreCase("id")).toList();
        String predicates = comparedColumns.stream()
                .map(column -> quote(column.name()) + " IS NOT DISTINCT FROM ?")
                .reduce((left, right) -> left + " AND " + right).orElse("TRUE");
        try (PreparedStatement verify = postgres.prepareStatement(
                "SELECT id FROM " + quote(table) + " WHERE id = ? AND " + predicates)) {
            verify.setLong(1, ((Number) row.get("id")).longValue());
            for (int index = 0; index < comparedColumns.size(); index++) {
                Column column = comparedColumns.get(index);
                bind(verify, index + 2, row.get(column.name()), column.jdbcType(), false);
            }
            try (ResultSet result = verify.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Could not synchronize " + table + " ID "
                            + row.get("id") + " because PostgreSQL already uses that ID for "
                            + "different data. The offline changes remain queued for reconciliation.");
                }
            }
        }
    }

    private void updateRow(Connection postgres, String table, Map<String, Object> row, String id)
            throws SQLException {
        List<Column> updateColumns = columnsFor(table).stream()
                .filter(column -> !column.name().equalsIgnoreCase("id") && !column.generated())
                .toList();
        String assignments = updateColumns.stream()
                .map(column -> quote(column.name()) + " = ?")
                .reduce((left, right) -> left + ", " + right).orElseThrow();
        try (PreparedStatement update = postgres.prepareStatement(
                "UPDATE " + quote(table) + " SET " + assignments + " WHERE id = ?")) {
            for (int index = 0; index < updateColumns.size(); index++) {
                Column column = updateColumns.get(index);
                bind(update, index + 1, row.get(column.name()), column.jdbcType(), false);
            }
            update.setLong(updateColumns.size() + 1, Long.parseLong(id));
            if (update.executeUpdate() == 0) {
                throw new SQLException("Could not synchronize the changed " + table
                        + " row with ID " + id + "; the PostgreSQL record no longer exists.");
            }
        }
    }

    private Map<String, Object> readRow(Connection sqlite, String table, String id)
            throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        try (PreparedStatement statement = sqlite.prepareStatement(
                "SELECT * FROM " + quote(table) + " WHERE id = ?")) {
            statement.setLong(1, Long.parseLong(id));
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return row;
                }
                for (Column column : columnsFor(table)) {
                    row.put(column.name(), result.getObject(column.name()));
                }
            }
        }
        return row;
    }

    private List<Column> columnsFor(String table) {
        return columns.stream().filter(column -> column.table().equals(table)).toList();
    }

    private int tableOrder(String table) {
        int index = TABLES.indexOf(table);
        return index < 0 ? Integer.MAX_VALUE : index;
    }

    private int syncOrder(Change change) {
        int order = tableOrder(change.table());
        return change.operation().equals("DELETE") ? TABLES.size() - order : order;
    }

    private static void bind(PreparedStatement statement, int index, Object value,
            int jdbcType, boolean toSqlite) throws SQLException {
        if (value == null) {
            statement.setNull(index, jdbcType == Types.NULL ? Types.NULL : jdbcType);
            return;
        }
        if (toSqlite) {
            if (value instanceof Boolean booleanValue) {
                statement.setInt(index, booleanValue ? 1 : 0);
            } else if (value instanceof BigDecimal decimal) {
                statement.setString(index, decimal.toPlainString());
            } else if (value instanceof Timestamp timestamp) {
                statement.setString(index, timestamp.toString());
            } else if (value instanceof OffsetDateTime dateTime) {
                statement.setString(index, dateTime.toString());
            } else {
                statement.setObject(index, value);
            }
            return;
        }
        switch (jdbcType) {
            case Types.BOOLEAN, Types.BIT -> statement.setBoolean(index,
                    value instanceof Boolean booleanValue ? booleanValue
                            : ((Number) value).intValue() != 0);
            case Types.TIMESTAMP -> statement.setTimestamp(index, value instanceof Timestamp timestamp
                    ? timestamp : Timestamp.valueOf(value.toString()));
            case Types.TIMESTAMP_WITH_TIMEZONE -> {
                try {
                    statement.setObject(index, OffsetDateTime.parse(value.toString()));
                } catch (DateTimeParseException exception) {
                    statement.setObject(index, Timestamp.valueOf(value.toString()).toInstant()
                            .atOffset(java.time.ZoneOffset.UTC));
                }
            }
            case Types.DATE -> statement.setObject(index,
                    value instanceof java.sql.Date date ? date : java.sql.Date.valueOf(value.toString()));
            case Types.NUMERIC, Types.DECIMAL -> statement.setBigDecimal(index,
                    value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString()));
            case Types.INTEGER, Types.SMALLINT, Types.TINYINT -> statement.setInt(index,
                    ((Number) value).intValue());
            case Types.BIGINT -> statement.setLong(index, ((Number) value).longValue());
            case Types.DOUBLE, Types.FLOAT -> statement.setDouble(index, ((Number) value).doubleValue());
            case Types.REAL -> statement.setFloat(index, ((Number) value).floatValue());
            default -> statement.setObject(index, value);
        }
    }

    private static String sqliteType(int jdbcType) {
        return switch (jdbcType) {
            case Types.BOOLEAN, Types.BIT, Types.TINYINT, Types.SMALLINT, Types.INTEGER,
                    Types.BIGINT -> "INTEGER";
            case Types.NUMERIC, Types.DECIMAL, Types.REAL, Types.FLOAT, Types.DOUBLE -> "NUMERIC";
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB -> "BLOB";
            default -> "TEXT";
        };
    }

    private static String sqliteDefault(String postgresDefault) {
        String value = postgresDefault.trim().replaceAll("::[a-zA-Z_ ]+$", "");
        if (value.equalsIgnoreCase("true")) {
            return "1";
        }
        if (value.equalsIgnoreCase("false")) {
            return "0";
        }
        if (value.equalsIgnoreCase("now()") || value.equalsIgnoreCase("CURRENT_TIMESTAMP")) {
            return "CURRENT_TIMESTAMP";
        }
        if (value.matches("-?[0-9]+(\\.[0-9]+)?")) {
            return value;
        }
        if (value.startsWith("'") && value.endsWith("'")) {
            return value;
        }
        return null;
    }

    private static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private static boolean isNumeric(String value) {
        try {
            Long.parseLong(value);
            return true;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private static void rollback(Connection connection, Exception exception) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            exception.addSuppressed(rollbackException);
        }
    }

    private record Column(String table, String name, int jdbcType, String typeName,
            boolean notNull, boolean generated, String defaultValue) {
    }

    private record Change(String table, String operation, String id) {
    }

    private record RowKey(String table, String id) {
    }
}
