package simple_pos;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class DatabaseConnection {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/pos_db";

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        Properties localSettings = loadLocalSettings();
        String url = setting("pos.db.url", "POS_DB_URL", DEFAULT_URL, localSettings);
        String user = setting("pos.db.user", "POS_DB_USER", "", localSettings);
        String password = setting("pos.db.password", "POS_DB_PASSWORD", "", localSettings);

        Properties properties = new Properties();
        if (!user.isBlank()) {
            properties.setProperty("user", user);
        }
        if (!password.isBlank()) {
            properties.setProperty("password", password);
        }
        return DriverManager.getConnection(url, properties);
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
}
