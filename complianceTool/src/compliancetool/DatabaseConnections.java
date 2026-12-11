package compliancetool;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnections {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/postgres";
    private static final String DEFAULT_USER = "postgres";
    private static final Path SETTINGS_FILE = Path.of(
            System.getProperty("user.home", "."), ".farmsms-compliance.properties");

    private DatabaseConnections() {
    }

    public static Connection getConnection() throws SQLException {
        Properties settings = loadSettings();
        String url = setting("compliance.db.url", "COMPLIANCE_DB_URL", DEFAULT_URL, settings);
        String user = setting("compliance.db.user", "COMPLIANCE_DB_USER", DEFAULT_USER, settings);
        String password = passwordSetting(settings);

        Properties credentials = new Properties();
        credentials.setProperty("user", user);
        if (!password.isEmpty()) {
            credentials.setProperty("password", password);
        }
        return DriverManager.getConnection(url, credentials);
    }

    public static Path getSettingsFile() {
        return SETTINGS_FILE;
    }

    private static Properties loadSettings() throws SQLException {
        Properties settings = new Properties();
        if (!Files.exists(SETTINGS_FILE)) {
            return settings;
        }

        try (InputStream input = Files.newInputStream(SETTINGS_FILE)) {
            settings.load(input);
        } catch (IOException ex) {
            throw new SQLException("Could not read database settings from " + SETTINGS_FILE, ex);
        }
        return settings;
    }

    private static String setting(String propertyName, String environmentName,
            String defaultValue, Properties settings) {
        String value = System.getProperty(propertyName);
        if (value == null || value.isBlank()) {
            value = System.getenv(environmentName);
        }
        if (value == null || value.isBlank()) {
            value = settings.getProperty(propertyName);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static String passwordSetting(Properties settings) {
        String value = System.getProperty("compliance.db.password");
        if (value == null) {
            value = System.getenv("COMPLIANCE_DB_PASSWORD");
        }
        if (value == null) {
            value = settings.getProperty("compliance.db.password", "");
        }
        return value;
    }
}
