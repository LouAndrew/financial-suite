package simple_pos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class BusinessSettingsDAO {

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
}
