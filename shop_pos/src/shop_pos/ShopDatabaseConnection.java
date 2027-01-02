package shop_pos;

import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;

final class ShopDatabaseConnection {

    private static final Logger LOGGER = Logger.getLogger(ShopDatabaseConnection.class.getName());
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/shop_db";
    private static volatile ShopOfflineDatabase offlineDatabase;
    private static volatile Path databasePath;
    private static volatile boolean prepared;
    private static volatile boolean cacheReady;
    private static volatile boolean offlineNoticeShown;
    private static volatile Mode activeMode;
    private static volatile String statusMessage = "Database connection has not been initialized.";

    private ShopDatabaseConnection() {
    }

    private static void notifyOfflineTransition() {
        if (offlineNoticeShown || GraphicsEnvironment.isHeadless()) {
            return;
        }
        offlineNoticeShown = true;
        EventQueue.invokeLater(() -> JOptionPane.showMessageDialog(null, statusMessage,
                "Shop database offline", JOptionPane.WARNING_MESSAGE));
    }

    static Connection getConnection() throws SQLException {
        Settings settings = settings();
        if (!List.of("auto", "postgres", "sqlite").contains(settings.mode())) {
            throw new SQLException("Invalid shop database mode '" + settings.mode()
                    + "'. Choose auto, postgres, or sqlite.");
        }
        prepareDatabase(settings.path());
        if (settings.mode().equals("sqlite")) {
            return openOffline();
        }

        boolean wasOffline = activeMode == Mode.SQLITE;
        Connection postgres;
        try {
            postgres = openPostgres(settings);
        } catch (SQLException exception) {
            if (!settings.mode().equals("auto") || !isConnectionFailure(exception)) {
                throw exception;
            }
            return fallbackToOffline(exception);
        }

        try {
            boolean refresh = !prepared;
            boolean synchronizedChanges = false;
            if (!prepared) {
                offlineDatabase.prepare(postgres);
                prepared = true;
            }
            if (offlineDatabase.hasPendingChanges()) {
                offlineDatabase.synchronizeToPostgres(postgres);
                refresh = true;
                synchronizedChanges = true;
            } else if (wasOffline) {
                refresh = true;
            }
            if (refresh && !offlineDatabase.refreshFromPostgres(postgres)) {
                throw new SQLException("Offline changes were added while refreshing the local cache. "
                        + "The cache was preserved; reconnect to retry synchronization.");
            }
            cacheReady = true;
            activeMode = Mode.POSTGRES;
            statusMessage = synchronizedChanges
                    ? "Connected to PostgreSQL. Offline changes were synchronized."
                    : "Connected to PostgreSQL. The local database is ready for offline use.";
            return trackPostgresConnection(postgres, settings);
        } catch (SQLException exception) {
            try {
                postgres.close();
            } catch (SQLException closeException) {
                exception.addSuppressed(closeException);
            }
            if (settings.mode().equals("auto") && isProvisioned()) {
                boolean enteringOffline = activeMode != Mode.SQLITE;
                activeMode = Mode.SQLITE;
                statusMessage = "Offline changes could not be synchronized: " + exception.getMessage()
                        + " They remain saved locally and will be retried when the connection is available.";
                LOGGER.log(Level.SEVERE, statusMessage, exception);
                if (enteringOffline) {
                    notifyOfflineTransition();
                }
                return offlineDatabase.connect();
            }
            throw exception;
        }
    }

    static boolean isSqliteConnection(Connection connection) throws SQLException {
        return connection.getMetaData().getURL().startsWith("jdbc:sqlite:");
    }

    static boolean isOfflineMode() {
        return activeMode == Mode.SQLITE;
    }

    static String getStatusMessage() {
        return statusMessage;
    }

    static int resolveRegisterId(int localId) {
        return localId;
    }

    static long nextLocalId(String table) throws SQLException {
        if (offlineDatabase == null) {
            throw new SQLException("The local shop database has not been initialized.");
        }
        return offlineDatabase.nextLocalId(table);
    }

    private static synchronized void prepareDatabase(Path path) {
        if (offlineDatabase != null && path.equals(databasePath)) {
            return;
        }
        databasePath = path;
        offlineDatabase = new ShopOfflineDatabase(path);
        prepared = false;
        cacheReady = false;
    }

    private static Connection openOffline() throws SQLException {
        if (!isProvisioned()) {
            throw new SQLException("The local SQLite database at " + databasePath
                    + " has not been provisioned with shop data. Connect to PostgreSQL once "
                    + "before forcing offline mode.");
        }
        boolean enteringOffline = activeMode != Mode.SQLITE;
        activeMode = Mode.SQLITE;
        statusMessage = offlineStatus();
        if (enteringOffline) {
            notifyOfflineTransition();
        }
        return offlineDatabase.connect();
    }

    private static Connection fallbackToOffline(SQLException connectionFailure) throws SQLException {
        if (!cacheReady && !isProvisioned()) {
            throw new SQLException("PostgreSQL is unavailable and no provisioned local SQLite "
                    + "database is available for offline operation at " + databasePath + ".",
                    connectionFailure);
        }
        boolean enteringOffline = activeMode != Mode.SQLITE;
        activeMode = Mode.SQLITE;
        statusMessage = offlineStatus();
        LOGGER.log(Level.WARNING, statusMessage, connectionFailure);
        if (enteringOffline) {
            notifyOfflineTransition();
        }
        return offlineDatabase.connect();
    }

    private static Connection trackPostgresConnection(Connection delegate, Settings settings) {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class},
                (proxy, method, arguments) -> {
                    try {
                        Object result = method.invoke(delegate, arguments);
                        if (method.getName().equals("close")) {
                            refreshLocalDatabase(settings);
                        }
                        return result;
                    } catch (InvocationTargetException exception) {
                        throw exception.getCause();
                    }
                });
    }

    private static synchronized void refreshLocalDatabase(Settings settings) {
        if (offlineDatabase == null || !prepared) {
            return;
        }
        try {
            if (offlineDatabase.hasPendingChanges()) {
                return;
            }
            try (Connection postgres = openPostgres(settings)) {
                if (!offlineDatabase.refreshFromPostgres(postgres)) {
                    statusMessage = "The local database has pending offline changes and was not overwritten.";
                    return;
                }
                cacheReady = true;
                statusMessage = "Connected to PostgreSQL. The local database is ready for offline use.";
            }
        } catch (SQLException exception) {
            cacheReady = false;
            statusMessage = "PostgreSQL is connected, but the local offline cache could not be refreshed: "
                    + exception.getMessage();
            LOGGER.log(Level.WARNING, statusMessage, exception);
        }
    }

    private static boolean isProvisioned() {
        if (offlineDatabase == null) {
            return false;
        }
        try {
            return offlineDatabase.isProvisioned();
        } catch (SQLException exception) {
            LOGGER.log(Level.WARNING, "Could not verify the local shop database.", exception);
            return false;
        }
    }

    private static boolean isConnectionFailure(SQLException exception) {
        for (SQLException current = exception; current != null; current = current.getNextException()) {
            String state = current.getSQLState();
            if (state != null && state.startsWith("08")) {
                return true;
            }
        }
        return false;
    }

    private static String offlineStatus() {
        boolean pending = false;
        try {
            pending = offlineDatabase.hasPendingChanges();
        } catch (SQLException exception) {
            LOGGER.log(Level.WARNING, "Could not check pending shop database changes.", exception);
        }
        return "Offline mode: using local SQLite at " + databasePath
                + (pending ? ". Transactions are saved and will be forwarded to PostgreSQL "
                        + "when the connection returns."
                        : ". Changes will be saved locally and forwarded when the connection returns.");
    }

    private static Connection openPostgres(Settings settings) throws SQLException {
        Properties properties = new Properties();
        if (!settings.user().isBlank()) {
            properties.setProperty("user", settings.user());
        }
        if (!settings.password().isBlank()) {
            properties.setProperty("password", settings.password());
        }
        properties.setProperty("connectTimeout", "5");
        return DriverManager.getConnection(settings.url(), properties);
    }

    private static Settings settings() throws SQLException {
        Path home = Path.of(System.getProperty("user.home"));
        Properties fileProperties = loadProperties(home.resolve(".shop_pos.properties"));
        Properties sharedCredentials = loadProperties(home.resolve(".farmsms-compliance.properties"));
        String fallbackUser = firstNonBlank(System.getenv("PGUSER"),
                System.getenv("COMPLIANCE_DB_USER"),
                sharedCredentials.getProperty("compliance.db.user"), "postgres");
        String fallbackPassword = firstNonBlank(System.getenv("PGPASSWORD"),
                System.getenv("COMPLIANCE_DB_PASSWORD"),
                sharedCredentials.getProperty("compliance.db.password"), "");
        String url = configuredValue(fileProperties, "shop.db.url", "SHOP_DB_URL", DEFAULT_URL);
        String user = configuredValue(fileProperties, "shop.db.user", "SHOP_DB_USER", fallbackUser);
        String password = configuredValue(fileProperties, "shop.db.password", "SHOP_DB_PASSWORD",
                fallbackPassword);
        String mode = configuredValue(fileProperties, "shop.db.mode", "SHOP_DB_MODE", "auto")
                .toLowerCase();
        String path = configuredValue(fileProperties, "shop.db.sqlite.path",
                "SHOP_DB_SQLITE_PATH", "");
        return new Settings(url, user, password, mode, resolvePath(path));
    }

    private static Properties loadProperties(Path configPath) throws SQLException {
        Properties properties = new Properties();
        if (!Files.exists(configPath)) {
            return properties;
        }
        try (InputStream input = Files.newInputStream(configPath)) {
            properties.load(input);
            return properties;
        } catch (IOException exception) {
            throw new SQLException("Could not read shop database settings from " + configPath, exception);
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private static String configuredValue(Properties properties, String propertyName,
            String environmentName, String defaultValue) {
        String systemValue = System.getProperty(propertyName);
        if (systemValue != null && !systemValue.isBlank()) {
            return systemValue.trim();
        }
        String environmentValue = System.getenv(environmentName);
        if (environmentValue != null && !environmentValue.isBlank()) {
            return environmentValue.trim();
        }
        String fileValue = properties.getProperty(propertyName);
        return fileValue == null || fileValue.isBlank() ? defaultValue : fileValue.trim();
    }

    private static Path resolvePath(String configuredPath) {
        if (!configuredPath.isBlank()) {
            return Path.of(configuredPath).toAbsolutePath().normalize();
        }
        Path current = Path.of("").toAbsolutePath().normalize();
        for (Path candidate = current; candidate != null; candidate = candidate.getParent()) {
            Path project = candidate.resolve("shop_pos");
            if (Files.isRegularFile(project.resolve("nbproject/project.properties"))) {
                return project.resolve("data/shop-offline.db");
            }
            if (Files.isRegularFile(candidate.resolve("nbproject/project.properties"))
                    && candidate.getFileName() != null
                    && candidate.getFileName().toString().equals("shop_pos")) {
                return candidate.resolve("data/shop-offline.db");
            }
        }
        return current.resolve("data/shop-offline.db");
    }

    private enum Mode {
        POSTGRES,
        SQLITE
    }

    private record Settings(String url, String user, String password, String mode, Path path) {
    }
}
