package simple_pos;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class SaleDAO {

    public int create(int registerSessionId, String orderType, String paymentMethod,
            BigDecimal subtotal, BigDecimal total, BigDecimal cashReceived, BigDecimal balance,
            List<OrderLine> lines) throws SQLException {
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("An order must contain at least one item.");
        }

        String orderSql = "INSERT INTO customer_order "
                + "(register_session_id, staff_id, order_type, status, subtotal, total, "
                + "payment_method, cash_received, balance) "
                + "VALUES (?, ?, ?, 'COMPLETED', ?, ?, ?, ?, ?) RETURNING id";
        String itemSql = "INSERT INTO order_item "
                + "(order_id, menu_item_id, item_name, quantity, unit_price, line_total, vat_rate) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int staffId;
                String staffSql = "SELECT staff_id FROM register_session "
                        + "WHERE id = ? AND closed_at IS NULL"
                        + (DatabaseConnection.isSqliteConnection(connection) ? "" : " FOR UPDATE");
                try (PreparedStatement statement = connection.prepareStatement(staffSql)) {
                    statement.setInt(1, registerSessionId);
                    try (ResultSet results = statement.executeQuery()) {
                        if (!results.next()) {
                            throw new SQLException("The register session is closed or does not exist.");
                        }
                        staffId = results.getInt("staff_id");
                    }
                }

                int orderId;
                try (PreparedStatement statement = connection.prepareStatement(orderSql)) {
                    statement.setInt(1, registerSessionId);
                    statement.setInt(2, staffId);
                    statement.setString(3, orderType);
                    statement.setBigDecimal(4, subtotal);
                    statement.setBigDecimal(5, total);
                    statement.setString(6, paymentMethod);
                    statement.setBigDecimal(7, cashReceived);
                    statement.setBigDecimal(8, balance);
                    try (ResultSet results = statement.executeQuery()) {
                        if (!results.next()) {
                            throw new SQLException("The register session is closed or does not exist.");
                        }
                        orderId = results.getInt("id");
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(itemSql)) {
                    for (OrderLine line : lines) {
                        statement.setInt(1, orderId);
                        statement.setInt(2, line.getMenuItemId());
                        statement.setString(3, line.getItemName());
                        statement.setInt(4, line.getQuantity());
                        statement.setBigDecimal(5, line.getUnitPrice());
                        statement.setBigDecimal(6, line.getLineTotal());
                        statement.setBigDecimal(7, line.getVatRate());
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
                return orderId;
            } catch (SQLException | RuntimeException ex) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    ex.addSuppressed(rollbackException);
                }
                throw ex;
            }
        }
    }
}
