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
                throw new SQLException("PostgreSQL did not return the new register session ID.");
            }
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
