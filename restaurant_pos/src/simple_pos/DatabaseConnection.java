package simple_pos;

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

public final class DatabaseConnection {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/pos_db";
    private static final Logger LOGGER = Logger.getLogger(DatabaseConnection.class.getName());
    private static volatile DatabaseMode activeMode;
    private static volatile boolean initialized;
    private static volatile boolean localChangesNeedReconciliation;
    private static volatile boolean localDatabaseInitialized;
    private static volatile boolean localCacheAvailable;
    private static volatile boolean localDataProvisioned;
    private static volatile String statusMessage = "Database connection has not been initialized.";
    private static OfflineDatabase offlineDatabase;

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        initialize();
        if (activeMode == DatabaseMode.SQLITE) {
            return offlineDatabase.connect();
        }

        Properties localSettings = loadLocalSettings();
        String url = setting("pos.db.url", "POS_DB_URL", DEFAULT_URL, localSettings);
        String user = setting("pos.db.user", "POS_DB_USER", "", localSettings);
        String password = setting("pos.db.password", "POS_DB_PASSWORD", "", localSettings);
        try {
            Connection postgres = openPostgresConnection(url, user, password);
            if (!localCacheAvailable && !localChangesNeedReconciliation) {
                refreshLocalDatabase();
            }
            return trackPostgresConnection(postgres);
        } catch (SQLException ex) {
            String configuredMode = setting("pos.db.mode", "POS_DB_MODE", "auto", localSettings);
            if (!configuredMode.equalsIgnoreCase("auto") || !isConnectionFailure(ex)) {
                throw ex;
            }
            if (!localCacheAvailable) {
                throw new SQLException("PostgreSQL is unavailable and automatic offline fallback "
                        + "is disabled because the local SQLite copy is not current. "
                        + statusMessage, ex);
            }
            activeMode = DatabaseMode.SQLITE;
            localChangesNeedReconciliation = offlineDatabase.hasPendingChanges();
            localDataProvisioned = offlineDatabase.hasOperationalData();
            statusMessage = offlineStatus();
            LOGGER.log(Level.WARNING, statusMessage, ex);
            notifyOfflineTransition();
            return offlineDatabase.connect();
        }
    }

    public static synchronized void initialize() throws SQLException {
        if (initialized) {
            return;
        }

        Properties localSettings = loadLocalSettings();
        String mode = setting("pos.db.mode", "POS_DB_MODE", "auto", localSettings).toLowerCase();
        if (!List.of("auto", "postgres", "sqlite").contains(mode)) {
            throw new SQLException("Invalid POS database mode '" + mode
                    + "'. Choose auto, postgres, or sqlite.");
        }
        String configuredPath = setting("pos.db.sqlite.path", "POS_DB_SQLITE_PATH", "",
                localSettings);
        offlineDatabase = new OfflineDatabase(resolveDatabasePath(configuredPath));
        SQLException offlineInitializationError = null;
        try {
            offlineDatabase.initialize();
            localDatabaseInitialized = true;
            localCacheAvailable = true;
            localDataProvisioned = offlineDatabase.hasOperationalData();
        } catch (SQLException ex) {
            offlineInitializationError = ex;
            localCacheAvailable = false;
            LOGGER.log(Level.WARNING, "Could not initialize the local SQLite database.", ex);
        }

        if (mode.equals("sqlite")) {
            if (!localCacheAvailable) {
                throw new SQLException("Could not initialize the local SQLite database.",
                        offlineInitializationError);
            }
            activeMode = DatabaseMode.SQLITE;
            localChangesNeedReconciliation = offlineDatabase.hasPendingChanges();
            localDataProvisioned = offlineDatabase.hasOperationalData();
            statusMessage = offlineStatus();
            initialized = true;
            return;
        }

        String url = setting("pos.db.url", "POS_DB_URL", DEFAULT_URL, localSettings);
        String user = setting("pos.db.user", "POS_DB_USER", "", localSettings);
        String password = setting("pos.db.password", "POS_DB_PASSWORD", "", localSettings);

        Connection postgres;
        try {
            postgres = openPostgresConnection(url, user, password);
        } catch (SQLException ex) {
            if (!mode.equals("auto") || !isConnectionFailure(ex)) {
                throw ex;
            }
            if (!localCacheAvailable) {
                SQLException unavailable = new SQLException("PostgreSQL is unavailable and the "
                        + "local SQLite database could not be initialized, so offline startup "
                        + "cannot continue.", ex);
                unavailable.addSuppressed(offlineInitializationError);
                throw unavailable;
            }
            activeMode = DatabaseMode.SQLITE;
            localChangesNeedReconciliation = offlineDatabase.hasPendingChanges();
            statusMessage = offlineStatus();
            initialized = true;
            LOGGER.log(Level.WARNING, statusMessage, ex);
            return;
        }

        try (postgres) {
            localChangesNeedReconciliation = localCacheAvailable
                    && offlineDatabase.hasPendingChanges();
            activeMode = DatabaseMode.POSTGRES;
            if (!localCacheAvailable) {
                statusMessage = "Connected to PostgreSQL, but the local SQLite database could "
                        + "not be initialized. Automatic offline fallback is disabled.";
            } else if (localChangesNeedReconciliation) {
                statusMessage = "PostgreSQL is connected. The local SQLite database contains "
                        + "unsynchronized changes and has been preserved. Reconcile those changes "
                        + "manually; automatic synchronization is disabled.";
            } else {
                try {
                    localCacheAvailable = offlineDatabase.refreshFromPostgres(postgres);
                    localDataProvisioned = localCacheAvailable
                            && offlineDatabase.hasOperationalData();
                    statusMessage = localCacheAvailable
                            ? "Connected to PostgreSQL. The local SQLite database is refreshed "
                                    + "for offline use. Offline changes are not synchronized automatically."
                            : "Connected to PostgreSQL. The local SQLite database contains "
                                    + "unsynchronized changes and has been preserved.";
                    if (!localCacheAvailable) {
                        localChangesNeedReconciliation = true;
                    }
                } catch (SQLException ex) {
                    localCacheAvailable = false;
                    statusMessage = "Connected to PostgreSQL, but could not prepare the local "
                            + "SQLite offline database. Automatic offline fallback is disabled: "
                            + ex.getMessage();
                    LOGGER.log(Level.WARNING, statusMessage, ex);
                }
            }
        }
        initialized = true;
    }

    public static boolean isOfflineMode() {
        return activeMode == DatabaseMode.SQLITE;
    }

    public static boolean isSqliteConnection(Connection connection) throws SQLException {
        return connection.getMetaData().getURL().startsWith("jdbc:sqlite:");
    }

    public static String getStatusMessage() {
        return statusMessage;
    }

    private static Connection openPostgresConnection(String url, String user, String password)
            throws SQLException {
        Properties properties = new Properties();
        properties.setProperty("connectTimeout", "3");
        if (!user.isBlank()) {
            properties.setProperty("user", user);
        }
        if (!password.isBlank()) {
            properties.setProperty("password", password);
        }
        return DriverManager.getConnection(url, properties);
    }

    private static Connection trackPostgresConnection(Connection delegate) {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class},
                (proxy, method, arguments) -> {
                    try {
                        Object result = method.invoke(delegate, arguments);
                        if (method.getName().equals("close") && !localChangesNeedReconciliation) {
                            refreshLocalDatabase();
                        }
                        return result;
                    } catch (InvocationTargetException ex) {
                        throw ex.getCause();
                    }
                });
    }

    private static synchronized void refreshLocalDatabase() {
        if (localChangesNeedReconciliation || !localDatabaseInitialized) {
            return;
        }
        try {
            Properties localSettings = loadLocalSettings();
            String url = setting("pos.db.url", "POS_DB_URL", DEFAULT_URL, localSettings);
            String user = setting("pos.db.user", "POS_DB_USER", "", localSettings);
            String password = setting("pos.db.password", "POS_DB_PASSWORD", "", localSettings);
            try (Connection postgres = openPostgresConnection(url, user, password)) {
                localCacheAvailable = offlineDatabase.refreshFromPostgres(postgres);
                if (!localCacheAvailable) {
                    localChangesNeedReconciliation = true;
                    statusMessage = "The local SQLite database contains unsynchronized changes "
                            + "and has been preserved. Reconcile them manually.";
                } else {
                    localDataProvisioned = offlineDatabase.hasOperationalData();
                    statusMessage = "Connected to PostgreSQL. The local SQLite database is "
                            + "refreshed for offline use. Offline changes are not synchronized automatically.";
                }
            }
        } catch (SQLException ex) {
            localCacheAvailable = false;
            LOGGER.log(Level.WARNING, "Could not refresh the offline SQLite database.", ex);
            statusMessage = "PostgreSQL is connected, but the local SQLite offline copy could "
                    + "not be refreshed. " + ex.getMessage();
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
        String pending = localChangesNeedReconciliation
                ? " The database already contains local, unsynchronized changes."
                : "";
        String setup = localDataProvisioned ? ""
                : " This local copy has no staff and menu setup; connect to PostgreSQL to seed it "
                        + "before taking sales.";
        return "Offline mode: using local SQLite at " + offlineDatabase.getDatabasePath()
                + ". Changes are stored only on this computer and require manual reconciliation "
                + "before they are copied to PostgreSQL." + pending + setup;
    }

    private static void notifyOfflineTransition() {
        if (!GraphicsEnvironment.isHeadless()) {
            EventQueue.invokeLater(() -> JOptionPane.showMessageDialog(null, statusMessage,
                    "Offline database", JOptionPane.WARNING_MESSAGE));
        }
    }

    private static Path resolveDatabasePath(String configuredPath) {
        if (!configuredPath.isBlank()) {
            return Path.of(configuredPath).toAbsolutePath().normalize();
        }

        Path current = Path.of("").toAbsolutePath().normalize();
        for (Path candidate = current; candidate != null; candidate = candidate.getParent()) {
            if (Files.isRegularFile(candidate.resolve("nbproject/project.properties"))) {
                return candidate.resolve("data/pos-offline.db");
            }
            Path project = candidate.resolve("restaurant_pos");
            if (Files.isRegularFile(project.resolve("nbproject/project.properties"))) {
                return project.resolve("data/pos-offline.db");
            }
        }
        return current.resolve("pos-offline.db");
    }

    private static Properties loadLocalSettings() throws SQLException {
        Properties settings = new Properties();
        String userHome = System.getProperty("user.home");
        if (userHome == null || userHome.isBlank()) {
            return settings;
        }

        Path settingsFile = Path.of(userHome, ".farmsms-pos.properties");
        if (!Files.exists(settingsFile)) {
            return settings;
        }

        try (InputStream input = Files.newInputStream(settingsFile)) {
            settings.load(input);
        } catch (IOException ex) {
            throw new SQLException("Could not read POS database settings from " + settingsFile, ex);
        }
        return settings;
    }

    private static String setting(String systemProperty, String environmentVariable,
            String defaultValue, Properties localSettings) {
        String value = System.getProperty(systemProperty);
        if (value == null || value.isBlank()) {
            value = System.getenv(environmentVariable);
        }
        if (value == null || value.isBlank()) {
            value = localSettings.getProperty(systemProperty);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private enum DatabaseMode {
        POSTGRES,
        SQLITE
    }
}
