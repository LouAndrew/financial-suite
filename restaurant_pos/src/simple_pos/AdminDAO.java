package simple_pos;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class AdminDAO {

    public List<Object[]> findMenuItems() throws SQLException {
        String sql = "SELECT m.name, COALESCE(c.name, 'Uncategorized') AS category, "
                + "m.base_price, CASE WHEN m.is_available THEN 'Available' ELSE 'Unavailable' END AS status, "
                + "m.id FROM menu_item m "
                + "LEFT JOIN category c ON c.id = m.category_id ORDER BY m.name";
        return queryRows(sql);
    }

    public List<String> findCategoryNames() throws SQLException {
        List<String> categories = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT name FROM category ORDER BY name");
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                categories.add(results.getString("name"));
            }
        }
        return categories;
    }

    public List<Object[]> findCategories() throws SQLException {
        String sql = "SELECT c.name, COUNT(m.id) AS item_count, c.id FROM category c "
                + "LEFT JOIN menu_item m ON m.category_id = c.id "
                + "GROUP BY c.id ORDER BY c.name";
        return queryRows(sql);
    }

    public List<Object[]> findOrders() throws SQLException {
        String sql = "SELECT id, created_at, total, payment_method, order_type, status, efris_status "
                + "FROM customer_order ORDER BY created_at DESC LIMIT 500";
        return queryRows(sql);
    }

    public List<Object[]> findRegisters() throws SQLException {
        String sql = "SELECT rs.id, s.full_name, rs.terminal_id, rs.opened_at, rs.starting_cash, "
                + "rs.starting_cash + COALESCE(SUM(CASE WHEN o.payment_method = 'CASH' "
                + "AND o.status = 'COMPLETED' THEN o.total ELSE 0 END), 0) "
                + "+ COALESCE((SELECT SUM(cm.amount) FROM cash_movement cm "
                + "WHERE cm.register_session_id = rs.id), 0) AS expected_cash, "
                + "CASE WHEN rs.closed_at IS NULL THEN 'OPEN' ELSE 'CLOSED' END AS status, "
                + "rs.counted_cash FROM register_session rs "
                + "JOIN staff s ON s.id = rs.staff_id "
                + "LEFT JOIN customer_order o ON o.register_session_id = rs.id "
                + "GROUP BY rs.id, s.full_name ORDER BY rs.opened_at DESC LIMIT 500";
        return queryRows(sql);
    }

    public List<Object[]> findStaff() throws SQLException {
        String sql = "SELECT full_name, username, role, "
                + "CASE WHEN is_active THEN 'Active' ELSE 'Inactive' END AS status, "
                + "id FROM staff ORDER BY full_name";
        return queryRows(sql);
    }

    public List<Object[]> findEfrisQueue() throws SQLException {
        String sql = "SELECT id, total, efris_status, efris_fiscal_doc_no "
                + "FROM customer_order WHERE status = 'COMPLETED' "
                + "AND efris_status IN ('PENDING', 'FAILED') "
                + "ORDER BY created_at LIMIT 500";
        return queryRows(sql);
    }

    public Object[] findTodayMetrics() throws SQLException {
        String sql = "SELECT COALESCE(SUM(total), 0) AS sales, COUNT(*) AS order_count, "
                + "COALESCE(AVG(total), 0) AS average_order, "
                + "COALESCE(SUM(CASE WHEN efris_status IN ('PENDING', 'FAILED') "
                + "THEN 1 ELSE 0 END), 0) AS efris_pending "
                + "FROM customer_order WHERE status = 'COMPLETED' AND created_at >= CURRENT_DATE";
        return querySingleRow(sql);
    }

    public Object[] findReportMetrics(Timestamp from, Timestamp to) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(SUM(total), 0) AS sales, COUNT(*) AS order_count, "
                + "COALESCE(SUM(total - subtotal), 0) AS vat_total FROM customer_order "
                + "WHERE status = 'COMPLETED'");
        List<Timestamp> values = new ArrayList<>();
        if (from != null) {
            sql.append(" AND created_at >= ?");
            values.add(from);
        }
        if (to != null) {
            sql.append(" AND created_at < ?");
            values.add(to);
        }

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < values.size(); i++) {
                statement.setTimestamp(i + 1, values.get(i));
            }
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                return new Object[] {
                    results.getBigDecimal("sales"),
                    results.getLong("order_count"),
                    results.getBigDecimal("vat_total")
                };
            }
        }
    }

    public List<Object[]> findSalesTrend(Timestamp from, Timestamp to, String bucket) throws SQLException {
        if (!List.of("hour", "day", "month").contains(bucket)) {
            throw new IllegalArgumentException("Unsupported sales trend bucket: " + bucket);
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            boolean sqliteMode = DatabaseConnection.isSqliteConnection(connection);
            String periodExpression = sqliteMode
                    ? switch (bucket) {
                        case "hour" -> "strftime('%Y-%m-%d %H:00:00', created_at)";
                        case "day" -> "strftime('%Y-%m-%d 00:00:00', created_at)";
                        default -> "strftime('%Y-%m-01 00:00:00', created_at)";
                    }
                    : "date_trunc(?::text, created_at)";
            StringBuilder sql = new StringBuilder("SELECT ").append(periodExpression)
                    .append(" AS period, SUM(total) AS sales FROM customer_order ")
                    .append("WHERE status = 'COMPLETED'");
            if (from != null) {
                sql.append(" AND created_at >= ?");
            }
            if (to != null) {
                sql.append(" AND created_at < ?");
            }
            sql.append(" GROUP BY period ORDER BY period");
            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                int parameterIndex = 1;
                if (!sqliteMode) {
                    statement.setString(parameterIndex++, bucket);
                }
                if (from != null) {
                    statement.setTimestamp(parameterIndex++, from);
                }
                if (to != null) {
                    statement.setTimestamp(parameterIndex, to);
                }
                try (ResultSet results = statement.executeQuery()) {
                    List<Object[]> rows = new ArrayList<>();
                    while (results.next()) {
                        rows.add(new Object[] {
                            results.getTimestamp("period"),
                            results.getBigDecimal("sales")
                        });
                    }
                    return rows;
                }
            }
        }
    }

    public List<Object[]> findTopSellingItems(Timestamp from, Timestamp to) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(oi.item_name, m.name) AS item_name, SUM(oi.quantity) AS quantity "
                + "FROM order_item oi JOIN customer_order co ON co.id = oi.order_id "
                + "JOIN menu_item m ON m.id = oi.menu_item_id "
                + "WHERE co.status = 'COMPLETED'");
        if (from != null) {
            sql.append(" AND co.created_at >= ?");
        }
        if (to != null) {
            sql.append(" AND co.created_at < ?");
        }
        sql.append(" GROUP BY COALESCE(oi.item_name, m.name) ")
                .append("ORDER BY quantity DESC, item_name LIMIT 10");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int parameterIndex = 1;
            if (from != null) {
                statement.setTimestamp(parameterIndex++, from);
            }
            if (to != null) {
                statement.setTimestamp(parameterIndex, to);
            }
            try (ResultSet results = statement.executeQuery()) {
                List<Object[]> rows = new ArrayList<>();
                while (results.next()) {
                    rows.add(new Object[] {
                        results.getString("item_name"),
                        results.getLong("quantity")
                    });
                }
                return rows;
            }
        }
    }

    public void addCategory(String name) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO category (name) VALUES (?)")) {
            statement.setString(1, name);
            statement.executeUpdate();
        }
    }

    public boolean deleteCategoryIfEmpty(int categoryId) throws SQLException {
        String sql = "DELETE FROM category WHERE id = ? "
                + "AND NOT EXISTS (SELECT 1 FROM menu_item m WHERE m.category_id = category.id)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, categoryId);
            return statement.executeUpdate() == 1;
        }
    }

    public void setMenuItemAvailable(int menuItemId, boolean available) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE menu_item SET is_available = ? WHERE id = ?")) {
            statement.setBoolean(1, available);
            statement.setInt(2, menuItemId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("The selected menu item no longer exists.");
            }
        }
    }

    public void setStaffActive(int staffId, boolean active) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE staff SET is_active = ? WHERE id = ?")) {
            statement.setBoolean(1, active);
            statement.setInt(2, staffId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("The selected staff member no longer exists.");
            }
        }
    }

    public void addMenuItem(String name, String categoryName, BigDecimal price) throws SQLException {
        addMenuItem(name, categoryName, price, null);
    }

    public void addMenuItem(String name, String categoryName, BigDecimal price, String imagePath) throws SQLException {
        String sql = "INSERT INTO menu_item (name, category_id, base_price, image_path) "
                + "SELECT ?, id, ?, ? FROM category WHERE name = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setBigDecimal(2, price);
            statement.setString(3, imagePath);
            statement.setString(4, categoryName);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("The selected category no longer exists.");
            }
        }
    }

    private List<Object[]> queryRows(String sql) throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            int columns = results.getMetaData().getColumnCount();
            while (results.next()) {
                Object[] row = new Object[columns];
                for (int column = 1; column <= columns; column++) {
                    row[column - 1] = results.getObject(column);
                }
                rows.add(row);
            }
        }
        return rows;
    }

    private Object[] querySingleRow(String sql) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            results.next();
            return new Object[] {
                results.getBigDecimal("sales"),
                results.getLong("order_count"),
                results.getBigDecimal("average_order"),
                results.getLong("efris_pending")
            };
        }
    }
}
