package compliancetool;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public final class RecurringInvoiceManager {

    private RecurringInvoiceManager() {
    }

    public static List<Schedule> listSchedules() throws SQLException {
        try (Connection connection = DatabaseConnections.getConnection()) {
            ensureSchema(connection);
            List<Schedule> schedules = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT r.id, c.name, r.frequency, r.next_run_date, r.active
                    FROM compliance_recurring_invoice r
                    JOIN customer c ON c.id = r.customer_id
                    ORDER BY r.active DESC, r.next_run_date, r.id
                    """);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    schedules.add(new Schedule(rows.getInt("id"), rows.getString("name"),
                            rows.getString("frequency"), rows.getDate("next_run_date").toLocalDate(),
                            rows.getBoolean("active")));
                }
            }
            return schedules;
        }
    }

    public static void createSchedule(String customerTin, int createdBy, String frequency,
            LocalDate nextRun, String currency, String paymentTerms, List<Line> lines)
            throws SQLException {
        if (!List.of("WEEKLY", "MONTHLY", "QUARTERLY", "YEARLY").contains(frequency)) {
            throw new IllegalArgumentException("Choose weekly, monthly, quarterly or yearly.");
        }
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("Add at least one recurring invoice line.");
        }
        try (Connection connection = DatabaseConnections.getConnection()) {
            ensureSchema(connection);
            connection.setAutoCommit(false);
            try {
                int customerId = findCustomerId(connection, customerTin);
                for (Line line : lines) {
                    if (line.quantity().signum() <= 0 || line.unitPrice().signum() < 0
                            || line.vatPercent().signum() < 0 || line.vatRateId() <= 0) {
                        throw new IllegalArgumentException("Recurring invoice line values are invalid.");
                    }
                    requireVatRate(connection, line.vatRateId());
                }
                int scheduleId;
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO compliance_recurring_invoice
                            (customer_id, created_by, frequency, next_run_date, currency, payment_terms)
                        VALUES (?, ?, ?, ?, ?, ?)
                        RETURNING id
                        """)) {
                    insert.setInt(1, customerId);
                    insert.setInt(2, createdBy);
                    insert.setString(3, frequency);
                    insert.setDate(4, Date.valueOf(nextRun));
                    insert.setString(5, currency);
                    insert.setString(6, paymentTerms);
                    try (ResultSet result = insert.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("Could not create the recurring invoice schedule.");
                        }
                        scheduleId = result.getInt(1);
                    }
                }
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO compliance_recurring_invoice_line
                            (recurring_invoice_id, description, quantity, unit_price,
                             vat_rate_id, vat_percent)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """)) {
                    for (Line line : lines) {
                        insert.setInt(1, scheduleId);
                        insert.setString(2, line.description());
                        insert.setBigDecimal(3, line.quantity());
                        insert.setBigDecimal(4, line.unitPrice());
                        insert.setInt(5, line.vatRateId());
                        insert.setBigDecimal(6, line.vatPercent());
                        insert.addBatch();
                    }
                    insert.executeBatch();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public static int generateDueDrafts() throws SQLException {
        try (Connection connection = DatabaseConnections.getConnection()) {
            ensureSchema(connection);
            connection.setAutoCommit(false);
            try {
                int generated = 0;
                List<DueSchedule> dueSchedules = new ArrayList<>();
                try (PreparedStatement schedules = connection.prepareStatement("""
                        SELECT id, customer_id, created_by, frequency, next_run_date,
                               currency, payment_terms
                        FROM compliance_recurring_invoice
                        WHERE active = TRUE AND next_run_date <= CURRENT_DATE
                        ORDER BY next_run_date, id
                        FOR UPDATE
                        """);
                     ResultSet rows = schedules.executeQuery()) {
                    while (rows.next()) {
                        dueSchedules.add(new DueSchedule(rows.getInt("id"),
                                rows.getInt("customer_id"), rows.getInt("created_by"),
                                rows.getString("frequency"),
                                rows.getDate("next_run_date").toLocalDate(),
                                rows.getString("currency"), rows.getString("payment_terms")));
                    }
                }
                for (DueSchedule schedule : dueSchedules) {
                    int scheduleId = schedule.id();
                    LocalDate nextRun = schedule.nextRun();
                    List<Line> lines = readLines(connection, scheduleId);
                    while (!nextRun.isAfter(LocalDate.now())) {
                        String invoiceNumber = "REC-" + scheduleId + "-"
                                + nextRun.toString().replace("-", "");
                        insertDraft(connection, invoiceNumber, schedule.customerId(),
                                schedule.createdBy(), nextRun, schedule.currency(),
                                schedule.paymentTerms(), lines);
                        nextRun = nextDate(nextRun, schedule.frequency());
                        generated++;
                        if (generated > 500) {
                            throw new SQLException("More than 500 recurring invoices are due. "
                                    + "Generate older periods in smaller batches.");
                        }
                    }
                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE compliance_recurring_invoice SET next_run_date = ? WHERE id = ?")) {
                        update.setDate(1, Date.valueOf(nextRun));
                        update.setInt(2, scheduleId);
                        update.executeUpdate();
                    }
                }
                connection.commit();
                return generated;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public static void setActive(int scheduleId, boolean active) throws SQLException {
        try (Connection connection = DatabaseConnections.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE compliance_recurring_invoice SET active = ? WHERE id = ?")) {
                statement.setBoolean(1, active);
                statement.setInt(2, scheduleId);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("The recurring invoice schedule no longer exists.");
                }
            }
        }
    }

    private static void ensureSchema(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS compliance_recurring_invoice (
                        id BIGSERIAL PRIMARY KEY,
                        customer_id INTEGER NOT NULL REFERENCES customer(id),
                        created_by INTEGER NOT NULL,
                        frequency VARCHAR(16) NOT NULL
                            CHECK (frequency IN ('WEEKLY', 'MONTHLY', 'QUARTERLY', 'YEARLY')),
                        next_run_date DATE NOT NULL,
                        currency VARCHAR(8) NOT NULL DEFAULT 'UGX',
                        payment_terms VARCHAR(50) NOT NULL DEFAULT 'Net 30',
                        active BOOLEAN NOT NULL DEFAULT TRUE,
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS compliance_recurring_invoice_line (
                        id BIGSERIAL PRIMARY KEY,
                        recurring_invoice_id BIGINT NOT NULL
                            REFERENCES compliance_recurring_invoice(id) ON DELETE CASCADE,
                        description TEXT NOT NULL,
                        quantity NUMERIC(18, 4) NOT NULL CHECK (quantity > 0),
                        unit_price NUMERIC(18, 2) NOT NULL CHECK (unit_price >= 0),
                        vat_rate_id INTEGER NOT NULL REFERENCES vat_rate(id),
                        vat_percent NUMERIC(7, 4) NOT NULL CHECK (vat_percent >= 0)
                    )
                    """);
            statement.execute("CREATE INDEX IF NOT EXISTS idx_compliance_recurring_due "
                    + "ON compliance_recurring_invoice(active, next_run_date)");
        }
    }

    private static int findCustomerId(Connection connection, String tin) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM customer WHERE tin = ? AND active = TRUE")) {
            statement.setString(1, tin.trim());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("No active customer was found for TIN " + tin + ".");
                }
                int customerId = result.getInt(1);
                if (result.next()) {
                    throw new SQLException("More than one active customer uses TIN " + tin + ".");
                }
                return customerId;
            }
        }
    }

    private static void requireVatRate(Connection connection, int vatRateId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM vat_rate WHERE id = ?")) {
            statement.setInt(1, vatRateId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("VAT rate ID " + vatRateId + " does not exist.");
                }
            }
        }
    }

    private static List<Line> readLines(Connection connection, int scheduleId)
            throws SQLException {
        List<Line> lines = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT description, quantity, unit_price, vat_rate_id, vat_percent
                FROM compliance_recurring_invoice_line
                WHERE recurring_invoice_id = ? ORDER BY id
                """)) {
            statement.setInt(1, scheduleId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    lines.add(new Line(result.getString("description"),
                            result.getBigDecimal("quantity"), result.getBigDecimal("unit_price"),
                            result.getInt("vat_rate_id"), result.getBigDecimal("vat_percent")));
                }
            }
        }
        if (lines.isEmpty()) {
            throw new SQLException("Recurring schedule " + scheduleId + " has no invoice lines.");
        }
        return lines;
    }

    private static void insertDraft(Connection connection, String invoiceNumber, int customerId,
            int createdBy, LocalDate issueDate, String currency, String paymentTerms,
            List<Line> lines) throws SQLException {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal vatTotal = BigDecimal.ZERO;
        for (Line line : lines) {
            BigDecimal amount = line.quantity().multiply(line.unitPrice())
                    .setScale(0, RoundingMode.HALF_UP);
            BigDecimal vat = amount.multiply(line.vatPercent())
                    .divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP);
            subtotal = subtotal.add(amount);
            vatTotal = vatTotal.add(vat);
        }
        BigDecimal total = subtotal.add(vatTotal);
        LocalDate dueDate = InvoiceDueDateManager.calculateDueDate(issueDate, paymentTerms);
        int invoiceId;
        try (PreparedStatement invoice = connection.prepareStatement("""
                INSERT INTO invoice (
                    invoice_number, customer_id, created_by, issue_date, due_date, currency,
                    payment_terms, subtotal, vat_total, grand_total, wht_amount,
                    amount_payable, status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, 'DRAFT')
                """, Statement.RETURN_GENERATED_KEYS)) {
            invoice.setString(1, invoiceNumber);
            invoice.setInt(2, customerId);
            invoice.setInt(3, createdBy);
            invoice.setDate(4, Date.valueOf(issueDate));
            invoice.setDate(5, Date.valueOf(dueDate));
            invoice.setString(6, currency);
            invoice.setString(7, paymentTerms);
            invoice.setBigDecimal(8, subtotal);
            invoice.setBigDecimal(9, vatTotal);
            invoice.setBigDecimal(10, total);
            invoice.setBigDecimal(11, total);
            invoice.executeUpdate();
            try (ResultSet keys = invoice.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Could not retrieve the generated invoice ID.");
                }
                invoiceId = keys.getInt(1);
            }
        }
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO invoice_line (
                    invoice_id, description, quantity, unit_price, vat_rate_id,
                    line_subtotal, line_vat, line_total, sort_order
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            for (int index = 0; index < lines.size(); index++) {
                Line line = lines.get(index);
                BigDecimal amount = line.quantity().multiply(line.unitPrice())
                        .setScale(0, RoundingMode.HALF_UP);
                BigDecimal vat = amount.multiply(line.vatPercent())
                        .divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP);
                insert.setInt(1, invoiceId);
                insert.setString(2, line.description());
                insert.setBigDecimal(3, line.quantity());
                insert.setBigDecimal(4, line.unitPrice());
                insert.setInt(5, line.vatRateId());
                insert.setBigDecimal(6, amount);
                insert.setBigDecimal(7, vat);
                insert.setBigDecimal(8, amount.add(vat));
                insert.setInt(9, index);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private static LocalDate nextDate(LocalDate date, String frequency) {
        return switch (frequency) {
            case "WEEKLY" -> date.plus(1, ChronoUnit.WEEKS);
            case "MONTHLY" -> date.plusMonths(1);
            case "QUARTERLY" -> date.plusMonths(3);
            case "YEARLY" -> date.plusYears(1);
            default -> throw new IllegalArgumentException("Unsupported recurrence: " + frequency);
        };
    }

    private static void rollback(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            original.addSuppressed(rollbackException);
        }
    }

    public record Schedule(int id, String customerName, String frequency,
            LocalDate nextRun, boolean active) {
    }

    public record Line(String description, BigDecimal quantity, BigDecimal unitPrice,
            int vatRateId, BigDecimal vatPercent) {
    }

    private record DueSchedule(int id, int customerId, int createdBy, String frequency,
            LocalDate nextRun, String currency, String paymentTerms) {
    }
}
