package simple_pos;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

public final class OfflineDatabaseTest {

    private OfflineDatabaseTest() {
    }

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("farmsms-offline-test");
        Path databasePath = directory.resolve("pos.db");
        System.setProperty("java.awt.headless", "true");
        System.setProperty("pos.db.mode", "auto");
        System.setProperty("pos.db.url", "jdbc:postgresql://127.0.0.1:1/pos_db");
        System.setProperty("pos.db.sqlite.path", databasePath.toString());

        try {
            DatabaseConnection.initialize();
            require(DatabaseConnection.isOfflineMode(), "SQLite mode was not selected.");
            require(DatabaseConnection.getStatusMessage().startsWith("Offline mode:"),
                    "Automatic offline mode was not reported.");
            require(DatabaseConnection.getStatusMessage().contains("no staff and menu setup"),
                    "An unprovisioned offline database was not identified.");

            BusinessSettingsDAO settings = new BusinessSettingsDAO();
            settings.save("Test Cafe", "Main Street", "0700000000", "TIN-1");
            require("Test Cafe".equals(settings.find().getName()), "Business settings were not saved.");

            try (Connection connection = DatabaseConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "INSERT INTO staff (full_name, username, password_hash, role) "
                         + "VALUES ('Test Cashier', 'cashier', 'test-hash', 'CASHIER')")) {
                statement.executeUpdate();
            }
            int staffId;
            try (Connection connection = DatabaseConnection.getConnection();
                 Statement statement = connection.createStatement();
                 ResultSet results = statement.executeQuery("SELECT id FROM staff WHERE username = 'cashier'")) {
                require(results.next(), "Test staff member was not inserted.");
                staffId = results.getInt(1);
            }

            AdminDAO admin = new AdminDAO();
            admin.addCategory("Meals");
            admin.addMenuItem("Test meal", "Meals", new BigDecimal("12.50"), "meal.jpg");
            List<MenuItem> menu = new MenuItemDAO().findAvailable();
            require(menu.size() == 1, "SQLite menu item query did not find the inserted item.");
            require("Test meal".equals(menu.get(0).getName()), "Menu item name did not round-trip.");

            RegisterSessionDAO registers = new RegisterSessionDAO();
            int registerId = registers.open(staffId, "test-terminal", new BigDecimal("20.00"), null);
            SaleDAO sales = new SaleDAO();
            sales.create(registerId, "TAKEAWAY", "CASH", new BigDecimal("12.50"),
                    new BigDecimal("12.50"), new BigDecimal("20.00"), new BigDecimal("7.50"),
                    List.of(new OrderLine(menu.get(0).getId(), "Test meal", 1,
                            new BigDecimal("12.50"), new BigDecimal("18.00"))));

            Object[] metrics = admin.findTodayMetrics();
            require(((Number) metrics[1]).longValue() == 1, "SQLite sales metrics were incorrect.");
            require(admin.findSalesTrend(null, null, "day").size() == 1,
                    "SQLite sales trend query returned no sales.");
            require(admin.findTopSellingItems(null, null).size() == 1,
                    "SQLite top-selling item query returned no items.");
            require(registers.findOpenSummary(registerId).getExpectedCash()
                    .compareTo(new BigDecimal("32.50")) == 0,
                    "SQLite register summary returned the wrong expected cash.");
            require(registers.close(registerId, new BigDecimal("32.50")),
                    "SQLite register session could not be closed.");

            OfflineDatabase offline = new OfflineDatabase(databasePath);
            require(offline.hasPendingChanges(), "Offline edits were not marked for reconciliation.");
            try (Connection connection = DatabaseConnection.getConnection();
                 Statement statement = connection.createStatement();
                 ResultSet results = statement.executeQuery("SELECT COUNT(*) FROM offline_change_log")) {
                require(results.next() && results.getInt(1) > 0,
                        "Offline edits were not recorded in the change log.");
            }
        } finally {
            Files.deleteIfExists(directory.resolve("pos.db-wal"));
            Files.deleteIfExists(directory.resolve("pos.db-shm"));
            Files.deleteIfExists(directory.resolve("pos.db-journal"));
            Files.deleteIfExists(databasePath);
            Files.deleteIfExists(directory);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
