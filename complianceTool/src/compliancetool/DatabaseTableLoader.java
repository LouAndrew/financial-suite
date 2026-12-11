package compliancetool;

import java.awt.Component;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Loads a supported database view into a Swing table model.
 */
public class DatabaseTableLoader extends SwingWorker<List<Object[]>, Void> {

    private static final Logger logger =
            Logger.getLogger(DatabaseTableLoader.class.getName());

    private final String tableName;
    private final DefaultTableModel tableModel;
    private final Component parent;
    private final int expectedColumnCount;

    public DatabaseTableLoader(String tableName, DefaultTableModel tableModel,
            Component parent) {
        this.tableName = tableName;
        this.tableModel = tableModel;
        this.parent = parent;
        this.expectedColumnCount = tableModel.getColumnCount();
    }

    @Override
    protected List<Object[]> doInBackground() throws SQLException {
        String query = queryForTable(tableName);
        List<Object[]> rows = new ArrayList<>();

        try (Connection connection = DatabaseConnections.getConnection();
             PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            ResultSetMetaData metadata = results.getMetaData();
            int columnCount = metadata.getColumnCount();
            if (columnCount != expectedColumnCount) {
                throw new SQLException("The " + tableName + " query returned "
                        + columnCount + " columns; the table expects "
                        + expectedColumnCount + ".");
            }

            while (results.next()) {
                Object[] row = new Object[columnCount];
                for (int column = 0; column < columnCount; column++) {
                    row[column] = results.getString(column + 1);
                }
                rows.add(row);
            }
        }
        return rows;
    }

    @Override
    protected void done() {
        try {
            List<Object[]> rows = get();
            tableModel.setRowCount(0);
            for (Object[] row : rows) {
                tableModel.addRow(row);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            showLoadError("Loading " + tableName, ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            showLoadError("Loading " + tableName, cause);
        }
    }

    private void showLoadError(String operation, Throwable error) {
        logger.log(Level.WARNING, operation + " from the database failed.", error);
        JOptionPane.showMessageDialog(parent,
                operation + " from the database failed:\n" + error.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
    }

    private static String queryForTable(String tableName) throws SQLException {
        return switch (tableName) {
            case "customer" -> """
                SELECT c.name, c.tin, c.phone, c.email,
                       (SELECT i.invoice_number
                        FROM invoice i
                        WHERE i.customer_id = c.id
                        ORDER BY i.issue_date DESC NULLS LAST, i.id DESC
                        LIMIT 1) AS invoice_number
                FROM customer c
                ORDER BY c.name
                """;
            case "product" -> """
                SELECT p.code, p.name, p.unit_price, vr.name AS vat_category
                FROM product p
                LEFT JOIN vat_rate vr ON vr.id = p.vat_rate_id
                ORDER BY p.name
                """;
            case "invoice" -> """
                SELECT i.invoice_number, c.name, i.issue_date,
                       i.grand_total, i.status
                FROM invoice i
                LEFT JOIN customer c ON c.id = i.customer_id
                ORDER BY i.issue_date DESC NULLS LAST, i.id DESC
                LIMIT 10
                """;
            case "all_invoice" -> """
                SELECT i.invoice_number, c.name, c.tin, i.issue_date,
                       i.grand_total, i.vat_total
                FROM invoice i
                LEFT JOIN customer c ON c.id = i.customer_id
                ORDER BY i.issue_date DESC NULLS LAST, i.id DESC
                """;
            case "vat_report" -> """
                SELECT TO_CHAR(DATE_TRUNC('month', i.issue_date), 'FMMonth YYYY')
                           AS period,
                       COALESCE(SUM(CASE WHEN vr.name = 'Standard'
                           THEN il.line_subtotal ELSE 0 END), 0) AS taxable_sales,
                       COALESCE(SUM(CASE WHEN vr.name = 'Standard'
                           THEN il.line_vat ELSE 0 END), 0) AS output_vat,
                       'Calculated' AS status
                FROM invoice i
                LEFT JOIN invoice_line il ON il.invoice_id = i.id
                LEFT JOIN vat_rate vr ON vr.id = il.vat_rate_id
                WHERE i.status = 'SUBMITTED'
                GROUP BY DATE_TRUNC('month', i.issue_date)
                ORDER BY DATE_TRUNC('month', i.issue_date) DESC
                """;
            case "submission_queue" -> """
                SELECT i.invoice_number, c.name, sq.last_attempt,
                       sq.retry_count, sq.error_message, sq.status
                FROM submission_queue sq
                JOIN invoice i ON i.id = sq.invoice_id
                LEFT JOIN customer c ON c.id = i.customer_id
                ORDER BY sq.last_attempt DESC NULLS LAST, sq.created_at DESC
                """;
            default -> throw new SQLException(
                    "Unsupported database table view: " + tableName);
        };
    }
}
