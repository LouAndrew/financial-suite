package simple_pos;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/pos_db";

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        String url = setting("pos.db.url", "POS_DB_URL", DEFAULT_URL);
        String user = setting("pos.db.user", "POS_DB_USER", "");
        String password = setting("pos.db.password", "POS_DB_PASSWORD", "");

        Properties properties = new Properties();
        if (!user.isBlank()) {
            properties.setProperty("user", user);
        }
        if (!password.isBlank()) {
            properties.setProperty("password", password);
        }
        return DriverManager.getConnection(url, properties);
    }

    private static String setting(String systemProperty, String environmentVariable, String defaultValue) {
        String value = System.getProperty(systemProperty);
        if (value == null || value.isBlank()) {
            value = System.getenv(environmentVariable);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }
}
