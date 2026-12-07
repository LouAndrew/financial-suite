package simple_pos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.math.BigDecimal;

public class BusinessSettingsDAO {

    public Settings find() throws SQLException {
        String sql = "SELECT name, tin, vat_rate, logo_path FROM business_settings ORDER BY id LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            if (!results.next()) {
                return null;
            }
            return new Settings(
                    results.getString("name"),
                    results.getString("tin"),
                    results.getBigDecimal("vat_rate"),
                    results.getString("logo_path"));
        }
    }

    public void saveAdminSettings(String name, String tin, BigDecimal vatRate) throws SQLException {
        saveAdminSettings(name, tin, vatRate, null, false);
    }

    public void saveAdminSettings(String name, String tin, BigDecimal vatRate, String logoPath,
            boolean updateLogoPath) throws SQLException {
        String updateSql = "UPDATE business_settings SET name = ?, tin = ?, vat_rate = ? "
                + (updateLogoPath ? ", logo_path = ? " : "")
                + "WHERE id = (SELECT id FROM business_settings ORDER BY id LIMIT 1)";
        String insertSql = updateLogoPath
                ? "INSERT INTO business_settings (name, tin, vat_rate, logo_path) VALUES (?, ?, ?, ?)"
                : "INSERT INTO business_settings (name, tin, vat_rate) VALUES (?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    setAdminValues(statement, name, tin, vatRate, logoPath, updateLogoPath);
                    updated = statement.executeUpdate();
                }
                if (updated == 0) {
                    try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                        setAdminValues(statement, name, tin, vatRate, logoPath, updateLogoPath);
                        statement.executeUpdate();
                    }
                }

                connection.commit();
            } catch (SQLException ex) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    ex.addSuppressed(rollbackException);
                }
                throw ex;
            }
        }
    }

    public void saveLogoPath(String logoPath) throws SQLException {
        String sql = "UPDATE business_settings SET logo_path = ? "
                + "WHERE id = (SELECT id FROM business_settings ORDER BY id LIMIT 1)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, logoPath);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("Business settings have not been registered yet.");
            }
        }
    }

    public void save(String name, String address, String phone, String tin) throws SQLException {
        String updateSql = "UPDATE business_settings SET name = ?, address = ?, phone = ?, tin = ? "
                + "WHERE id = (SELECT id FROM business_settings ORDER BY id LIMIT 1)";
        String insertSql = "INSERT INTO business_settings (name, address, phone, tin) VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    setValues(statement, name, address, phone, tin);
                    updated = statement.executeUpdate();
                }

                if (updated == 0) {
                    try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                        setValues(statement, name, address, phone, tin);
                        statement.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException ex) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    ex.addSuppressed(rollbackException);
                }
                throw ex;
            }
        }
    }

    private void setValues(PreparedStatement statement, String name, String address, String phone, String tin)
            throws SQLException {
        statement.setString(1, name);
        statement.setString(2, address);
        statement.setString(3, phone);
        statement.setString(4, tin);
    }

    private void setAdminValues(PreparedStatement statement, String name, String tin, BigDecimal vatRate,
            String logoPath, boolean updateLogoPath) throws SQLException {
        statement.setString(1, name);
        statement.setString(2, tin);
        statement.setBigDecimal(3, vatRate);
        if (updateLogoPath) {
            statement.setString(4, logoPath);
        }
    }

    public static final class Settings {
        private final String name;
        private final String tin;
        private final BigDecimal vatRate;
        private final String logoPath;

        private Settings(String name, String tin, BigDecimal vatRate, String logoPath) {
            this.name = name;
            this.tin = tin;
            this.vatRate = vatRate;
            this.logoPath = logoPath;
        }

        public String getName() {
            return name;
        }

        public String getTin() {
            return tin;
        }

        public BigDecimal getVatRate() {
            return vatRate;
        }

        public String getLogoPath() {
            return logoPath;
        }
    }
}
