package simple_pos;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RegisterSessionDAO {

    public List<StaffChoice> findActiveStaff() throws SQLException {
        String sql = "SELECT id, full_name FROM staff WHERE is_active ORDER BY full_name";
        List<StaffChoice> staff = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                staff.add(new StaffChoice(results.getInt("id"), results.getString("full_name")));
            }
        }
        return staff;
    }

    public List<Integer> findOpenSessionIds() throws SQLException {
        String sql = "SELECT id FROM register_session WHERE closed_at IS NULL ORDER BY opened_at";
        List<Integer> sessionIds = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                sessionIds.add(results.getInt("id"));
            }
        }
        return sessionIds;
    }

    public int open(int staffId, String terminalId, BigDecimal startingCash, String notes) throws SQLException {
        String sql = "INSERT INTO register_session (staff_id, terminal_id, starting_cash, notes) "
                + "VALUES (?, ?, ?, ?) RETURNING id";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, staffId);
            statement.setString(2, terminalId);
            statement.setBigDecimal(3, startingCash);
            statement.setString(4, notes);

            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return results.getInt("id");
                }
                throw new SQLException("The database did not return the new register session ID.");
            }
        }
    }

    public CloseSummary findOpenSummary(int sessionId) throws SQLException {
        String sql = "SELECT rs.starting_cash, "
                + "COALESCE(SUM(CASE WHEN o.payment_method = 'CASH' AND o.status = 'COMPLETED' "
                + "THEN o.total ELSE 0 END), 0) AS cash_sales, "
                + "COALESCE(SUM(CASE WHEN o.payment_method IN ('CARD', 'MOBILE_MONEY') "
                + "AND o.status = 'COMPLETED' THEN o.total ELSE 0 END), 0) AS non_cash_sales, "
                + "COALESCE((SELECT SUM(cm.amount) FROM cash_movement cm "
                + "WHERE cm.register_session_id = rs.id), 0) AS cash_movements, "
                + "COALESCE((SELECT SUM(-cm.amount) FROM cash_movement cm "
                + "WHERE cm.register_session_id = rs.id AND cm.amount < 0), 0) AS cash_payouts "
                + "FROM register_session rs "
                + "LEFT JOIN customer_order o ON o.register_session_id = rs.id "
                + "WHERE rs.id = ? AND rs.closed_at IS NULL "
                + "GROUP BY rs.id";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, sessionId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("The register session is not open or does not exist.");
                }
                return new CloseSummary(
                        results.getBigDecimal("starting_cash"),
                        results.getBigDecimal("cash_sales"),
                        results.getBigDecimal("non_cash_sales"),
                        results.getBigDecimal("cash_movements"),
                        results.getBigDecimal("cash_payouts"));
            }
        }
    }

    public void addCashMovement(int sessionId, BigDecimal amount, String reason) throws SQLException {
        String insertSql = "INSERT INTO cash_movement (register_session_id, staff_id, amount, reason) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int staffId;
                String staffSql = "SELECT staff_id FROM register_session "
                        + "WHERE id = ? AND closed_at IS NULL"
                        + (DatabaseConnection.isSqliteConnection(connection) ? "" : " FOR UPDATE");
                try (PreparedStatement statement = connection.prepareStatement(staffSql)) {
                    statement.setInt(1, sessionId);
                    try (ResultSet results = statement.executeQuery()) {
                        if (!results.next()) {
                            throw new SQLException("The register session is closed or does not exist.");
                        }
                        staffId = results.getInt("staff_id");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                    statement.setInt(1, sessionId);
                    statement.setInt(2, staffId);
                    statement.setBigDecimal(3, amount);
                    statement.setString(4, reason);
                    statement.executeUpdate();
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

    public boolean close(int sessionId, BigDecimal countedCash) throws SQLException {
        String sql = "UPDATE register_session SET closed_at = CURRENT_TIMESTAMP, counted_cash = ? "
                + "WHERE id = ? AND closed_at IS NULL";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, countedCash);
            statement.setInt(2, sessionId);
            return statement.executeUpdate() == 1;
        }
    }

    public static final class CloseSummary {
        private final BigDecimal startingCash;
        private final BigDecimal cashSales;
        private final BigDecimal nonCashSales;
        private final BigDecimal cashMovements;
        private final BigDecimal cashPayouts;

        private CloseSummary(BigDecimal startingCash, BigDecimal cashSales, BigDecimal nonCashSales,
                BigDecimal cashMovements, BigDecimal cashPayouts) {
            this.startingCash = startingCash;
            this.cashSales = cashSales;
            this.nonCashSales = nonCashSales;
            this.cashMovements = cashMovements;
            this.cashPayouts = cashPayouts;
        }

        public BigDecimal getStartingCash() {
            return startingCash;
        }

        public BigDecimal getCashSales() {
            return cashSales;
        }

        public BigDecimal getNonCashSales() {
            return nonCashSales;
        }

        public BigDecimal getCashMovements() {
            return cashMovements;
        }

        public BigDecimal getCashPayouts() {
            return cashPayouts;
        }

        public BigDecimal getExpectedCash() {
            return startingCash.add(cashSales).add(cashMovements);
        }
    }

    public static final class StaffChoice {
        private final int id;
        private final String fullName;

        public StaffChoice(int id, String fullName) {
            this.id = id;
            this.fullName = fullName;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return fullName;
        }
    }
}
