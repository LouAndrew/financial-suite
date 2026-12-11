package simple_pos;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.List;

final class OfflineDatabase {

    private static final List<String> TABLES = List.of(
            "business_settings", "staff", "category", "menu_item", "modifier_group",
            "modifier_option", "register_session", "cash_movement", "customer_order",
            "order_item", "order_item_modifier");
    private static final List<String> DELETE_ORDER = List.of(
            "order_item_modifier", "order_item", "customer_order", "cash_movement",
            "register_session", "modifier_option", "modifier_group", "menu_item",
            "category", "staff", "business_settings");

    private final Path databasePath;

    OfflineDatabase(Path databasePath) {
        this.databasePath = databasePath;
    }

    Path getDatabasePath() {
        return databasePath;
    }

    Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    void initialize() throws SQLException {
        try {
            Files.createDirectories(databasePath.getParent());
        } catch (IOException ex) {
            throw new SQLException("Could not create the local database directory.", ex);
        }

        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            for (String sql : schema()) {
                statement.execute(sql);
            }
            statement.execute("INSERT OR IGNORE INTO offline_state (id, pending_changes) VALUES (1, 0)");
            createChangeTriggers(statement);
        }
    }

    boolean hasPendingChanges() throws SQLException {
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet results = statement.executeQuery(
                     "SELECT pending_changes FROM offline_state WHERE id = 1")) {
            return results.next() && results.getInt(1) != 0;
        }
    }

    boolean hasOperationalData() throws SQLException {
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet results = statement.executeQuery(
                     "SELECT (SELECT COUNT(*) FROM staff), (SELECT COUNT(*) FROM menu_item)")) {
            return results.next() && results.getLong(1) > 0 && results.getLong(2) > 0;
        }
    }

    synchronized boolean refreshFromPostgres(Connection postgres) throws SQLException {
        postgres.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
        postgres.setAutoCommit(false);
        try (Connection sqlite = connect()) {
            sqlite.setAutoCommit(false);
            try (Statement statement = sqlite.createStatement()) {
                statement.execute("PRAGMA defer_foreign_keys = ON");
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
                    statement.executeUpdate("DELETE FROM " + table);
                }

                for (String table : TABLES) {
                    copyTable(postgres, sqlite, table);
                }
                createChangeTriggers(statement);
                statement.executeUpdate("DELETE FROM offline_change_log");
                statement.executeUpdate(
                        "UPDATE offline_state SET pending_changes = 0 WHERE id = 1");
                sqlite.commit();
                postgres.commit();
                return true;
            } catch (SQLException ex) {
                try {
                    sqlite.rollback();
                } catch (SQLException rollbackException) {
                    ex.addSuppressed(rollbackException);
                }
                try {
                    postgres.rollback();
                } catch (SQLException rollbackException) {
                    ex.addSuppressed(rollbackException);
                }
                throw ex;
            }
        }
    }

    private void copyTable(Connection postgres, Connection sqlite, String table) throws SQLException {
        try (Statement source = postgres.createStatement();
             ResultSet rows = source.executeQuery("SELECT * FROM " + table)) {
            ResultSetMetaData metadata = rows.getMetaData();
            int columns = metadata.getColumnCount();
            StringBuilder insert = new StringBuilder("INSERT INTO ").append(table).append(" (");
            StringBuilder values = new StringBuilder(" VALUES (");
            for (int column = 1; column <= columns; column++) {
                if (column > 1) {
                    insert.append(", ");
                    values.append(", ");
                }
                insert.append(metadata.getColumnName(column));
                values.append('?');
            }
            insert.append(')').append(values).append(')');

            try (PreparedStatement target = sqlite.prepareStatement(insert.toString())) {
                while (rows.next()) {
                    for (int column = 1; column <= columns; column++) {
                        Object value = rows.getObject(column);
                        if (value instanceof Boolean booleanValue) {
                            target.setInt(column, booleanValue ? 1 : 0);
                        } else if (value instanceof BigDecimal decimal) {
                            target.setString(column, decimal.toPlainString());
                        } else if (value instanceof Timestamp timestamp) {
                            target.setString(column, timestamp.toString());
                        } else if (value == null) {
                            target.setNull(column, Types.NULL);
                        } else {
                            target.setObject(column, value);
                        }
                    }
                    target.addBatch();
                }
                target.executeBatch();
            }
        }
    }

    private void createChangeTriggers(Statement statement) throws SQLException {
        for (String table : TABLES) {
            for (String operation : List.of("INSERT", "UPDATE", "DELETE")) {
                String trigger = "offline_dirty_" + table + "_" + operation.toLowerCase();
                String recordId = operation.equals("DELETE") ? "OLD.id" : "NEW.id";
                statement.execute("CREATE TRIGGER IF NOT EXISTS " + trigger + " AFTER "
                        + operation + " ON " + table + " BEGIN "
                        + "UPDATE offline_state SET pending_changes = 1 WHERE id = 1; "
                        + "INSERT INTO offline_change_log (table_name, operation, record_id) VALUES ('"
                        + table + "', '" + operation + "', CAST(" + recordId + " AS TEXT)); END");
            }
        }
    }

    private void dropChangeTriggers(Statement statement) throws SQLException {
        for (String table : TABLES) {
            for (String operation : List.of("INSERT", "UPDATE", "DELETE")) {
                String trigger = "offline_dirty_" + table + "_" + operation.toLowerCase();
                statement.execute("DROP TRIGGER IF EXISTS " + trigger);
            }
        }
    }

    private List<String> schema() {
        return List.of(
                "CREATE TABLE IF NOT EXISTS business_settings ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, address TEXT, phone TEXT, "
                + "tin TEXT, logo_path TEXT, vat_rate NUMERIC NOT NULL DEFAULT 18.00, receipt_footer TEXT)",
                "CREATE TABLE IF NOT EXISTS staff ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, full_name TEXT NOT NULL, username TEXT NOT NULL UNIQUE, "
                + "password_hash TEXT NOT NULL, role TEXT NOT NULL CHECK (role IN ('ADMIN', 'CASHIER')), "
                + "is_active INTEGER NOT NULL DEFAULT 1, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)",
                "CREATE TABLE IF NOT EXISTS category ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE)",
                "CREATE TABLE IF NOT EXISTS menu_item ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, category_id INTEGER REFERENCES category(id), "
                + "name TEXT NOT NULL, base_price NUMERIC NOT NULL CHECK (base_price >= 0), image_path TEXT, "
                + "efris_commodity_code TEXT, vat_rate NUMERIC NOT NULL DEFAULT 18.00, "
                + "is_available INTEGER NOT NULL DEFAULT 1)",
                "CREATE TABLE IF NOT EXISTS modifier_group ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, menu_item_id INTEGER NOT NULL "
                + "REFERENCES menu_item(id) ON DELETE CASCADE, name TEXT NOT NULL, "
                + "is_required INTEGER NOT NULL DEFAULT 0, max_select INTEGER NOT NULL DEFAULT 1)",
                "CREATE TABLE IF NOT EXISTS modifier_option ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, modifier_group_id INTEGER NOT NULL "
                + "REFERENCES modifier_group(id) ON DELETE CASCADE, name TEXT NOT NULL, "
                + "price_delta NUMERIC NOT NULL DEFAULT 0)",
                "CREATE TABLE IF NOT EXISTS register_session ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, staff_id INTEGER NOT NULL REFERENCES staff(id), "
                + "terminal_id TEXT NOT NULL DEFAULT 'front-counter', "
                + "opened_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, closed_at TEXT, "
                + "starting_cash NUMERIC NOT NULL DEFAULT 0, counted_cash NUMERIC, notes TEXT)",
                "CREATE TABLE IF NOT EXISTS cash_movement ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, register_session_id INTEGER NOT NULL "
                + "REFERENCES register_session(id), staff_id INTEGER REFERENCES staff(id), "
                + "amount NUMERIC NOT NULL CHECK (amount <> 0), reason TEXT NOT NULL, "
                + "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)",
                "CREATE TABLE IF NOT EXISTS customer_order ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, register_session_id INTEGER NOT NULL "
                + "REFERENCES register_session(id), staff_id INTEGER NOT NULL REFERENCES staff(id), "
                + "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                + "order_type TEXT NOT NULL CHECK (order_type IN ('DINE_IN', 'TAKEAWAY')), "
                + "status TEXT NOT NULL CHECK (status IN ('COMPLETED', 'VOIDED', 'REFUNDED')), "
                + "subtotal NUMERIC NOT NULL DEFAULT 0, total NUMERIC NOT NULL DEFAULT 0, "
                + "payment_method TEXT NOT NULL CHECK (payment_method IN ('CASH', 'CARD', 'MOBILE_MONEY')), "
                + "cash_received NUMERIC, balance NUMERIC, efris_status TEXT NOT NULL DEFAULT 'PENDING' "
                + "CHECK (efris_status IN ('PENDING', 'SUBMITTED', 'FAILED')), "
                + "efris_fiscal_doc_no TEXT, efris_verification_code TEXT, efris_submitted_at TEXT)",
                "CREATE TABLE IF NOT EXISTS order_item ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, order_id INTEGER NOT NULL "
                + "REFERENCES customer_order(id) ON DELETE CASCADE, menu_item_id INTEGER NOT NULL "
                + "REFERENCES menu_item(id), quantity INTEGER NOT NULL CHECK (quantity > 0), "
                + "unit_price NUMERIC NOT NULL, line_total NUMERIC NOT NULL, item_name TEXT, vat_rate NUMERIC)",
                "CREATE TABLE IF NOT EXISTS order_item_modifier ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, order_item_id INTEGER NOT NULL "
                + "REFERENCES order_item(id) ON DELETE CASCADE, modifier_option_id INTEGER NOT NULL "
                + "REFERENCES modifier_option(id))",
                "CREATE TABLE IF NOT EXISTS offline_state ("
                + "id INTEGER PRIMARY KEY CHECK (id = 1), pending_changes INTEGER NOT NULL DEFAULT 0)",
                "CREATE TABLE IF NOT EXISTS offline_change_log ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, table_name TEXT NOT NULL, "
                + "operation TEXT NOT NULL, record_id TEXT, changed_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)",
                "CREATE INDEX IF NOT EXISTS idx_menu_item_category ON menu_item(category_id)",
                "CREATE INDEX IF NOT EXISTS idx_order_register ON customer_order(register_session_id)",
                "CREATE INDEX IF NOT EXISTS idx_order_created_at ON customer_order(created_at)",
                "CREATE INDEX IF NOT EXISTS idx_order_item_order ON order_item(order_id)",
                "CREATE INDEX IF NOT EXISTS idx_order_efris_status ON customer_order(efris_status)",
                "CREATE UNIQUE INDEX IF NOT EXISTS uq_register_open_terminal "
                + "ON register_session(terminal_id) WHERE closed_at IS NULL");
    }
}
