package compliancetool;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A reusable SwingWorker for loading database data into a JTable
 */
public class DatabaseTableLoader extends SwingWorker<Void, Void> {
    
    // Database configuration
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    
    // Table configuration
    private final String tableName;
    private final DefaultTableModel tableModel;
    
    // Results and error handling
    private List<Object[]> dataRows = new ArrayList<>();
    private Exception error = null;
    private String statusMessage = "";
    
    /**
     * Constructor with parameters
     * 
     * @param dbUrl       Database connection URL
     * @param dbUser      Database username
     * @param dbPassword  Database password
     * @param tableName   Name of the table to query
     * @param tableModel  Table model to update with data
     */
    public DatabaseTableLoader(String dbUrl, String dbUser, String dbPassword, 
                               String tableName, DefaultTableModel tableModel) {
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.tableName = tableName;
        this.tableModel = tableModel;
    }
    
    @Override
    protected Void doInBackground() {
        String fields[] = {};
        if ("customer".equals(tableName)){
            fields = new String[]{"name","tin","phone","email","address"};
        }
        if ("product".equals(tableName)){
            fields = new String[]{"code","name","unit_price","vat_rate_id"};
        }
        if ("invoice".equals(tableName)){
            loadRecentInvoices();
        }
        if ("invoice_line".equals(tableName)){
            loadVATReportTable();
        }
            
        // Validate table name (security - prevent SQL injection)
        if (!tableName.matches("^[a-zA-Z_][a-zA-Z0-9_]*$")) {
            error = new SQLException("Invalid table name: " + tableName);
            return null;
        }
        
        // Create parameterized query (table name can't be parameterized, but we validated it)
        String columnList = String.join(", ", fields);
        String query = "SELECT " + columnList + " FROM " + tableName;
        
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            // Get column count from existing table model
            int columnCount = tableModel.getColumnCount();
            
            // Get total row count for progress
            String countQuery = "SELECT COUNT(*) FROM " + tableName;
            try (Statement countStmt = conn.createStatement();
                 ResultSet countRs = countStmt.executeQuery(countQuery)) {
                if (countRs.next()) {
                    int totalRows = countRs.getInt(1);
                    setProgress(0);
                }
            }
            
            int processedRows = 0;
            
            // Fetch data
            while (rs.next()) {
                Object[] row = new Object[columnCount];
                for (int i = 0; i < columnCount; i++) {
                    row[i] = rs.getObject(i + 1);
                }
                dataRows.add(row);
                
                // Update progress
                processedRows++;
                int progress = (dataRows.size() > 0) ? 
                    (processedRows * 100) / (processedRows + 1) : 0;
                setProgress(Math.min(progress, 99));
            }
            
            setProgress(100);
            statusMessage = "Loaded " + dataRows.size() + " rows from " + tableName;
            
        } catch (SQLException e) {
            error = e;
            statusMessage = "Error loading data: " + e.getMessage();
        }
        
        return null;
    }
    
    @Override
    protected void done() {
        // This runs on the EDT - safe to update GUI
        
        if (error != null) {
            // Show error dialog
            JOptionPane.showMessageDialog(null,
                "Database Error:\n" + error.getMessage(),
                "Error Loading Data",
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Clear and update table model
        tableModel.setRowCount(0);
        for (Object[] row : dataRows) {
            tableModel.addRow(row);
        }
        
        // Update status if a status label exists
        updateStatus(statusMessage);
    }
    
    /**
     * Optional: Update a status label
     */
    private void updateStatus(String message) {
        // Look for a status label in the parent component
        // You can customize this or pass a JLabel reference
    }
    
    // Getters for results (useful for testing)
    public List<Object[]> getDataRows() {
        return dataRows;
    }
    
    public Exception getError() {
        return error;
    }
    
    public String getStatusMessage() {
        return statusMessage;
    }
    public void loadRecentInvoices() {

        tableModel.setRowCount(0);
        tableModel.setColumnCount(0);

        // Match your exact column headers
        String[] headers = {
            "Invoice#", "Customer", "Date", "Amount", "Status"
        };
        for (String h : headers) {
            tableModel.addColumn(h);
        }

        String query = """
            SELECT
                i.invoice_number,
                c.name,
                i.issue_date,
                i.grand_total,
                i.status
            FROM invoice i
            JOIN customer c ON i.customer_id = c.id
            ORDER BY i.issue_date DESC
            LIMIT 10
        """;

        try (Connection conn  = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
            Statement stmt   = conn.createStatement();
            ResultSet rs     = stmt.executeQuery(query)) {

            while (rs.next()) {
                Object[] row = {
                rs.getString("invoice_number"),
                rs.getString("name"),
                rs.getDate("issue_date"),
                rs.getBigDecimal("grand_total"),
                rs.getString("status")
                };
                tableModel.addRow(row);
            }

            } catch (Exception e) {
            /*e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                "Failed to load invoices:\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
            );*/
            }
    }
    public void loadVATReportTable() {

        tableModel.setRowCount(0);
        tableModel.setColumnCount(0);

        String[] headers = {
            "Period", "Taxable sales", "Output VAT", "Status"
        };
        for (String h : headers) {
            tableModel.addColumn(h);
        }

        String query = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', i.issue_date), 'Month YYYY') AS period,
                DATE_TRUNC('month', i.issue_date) AS period_date,
                COALESCE(SUM(
                    CASE WHEN vr.name = 'Standard'
                    THEN il.line_subtotal ELSE 0 END
                ), 0) AS taxable_sales,
                COALESCE(SUM(
                    CASE WHEN vr.name = 'Standard'
                    THEN il.line_vat ELSE 0 END
                ), 0) AS output_vat
            FROM invoice i
            JOIN invoice_line il ON il.invoice_id  = i.id
            JOIN vat_rate     vr ON il.vat_rate_id = vr.id
            WHERE i.status = 'SUBMITTED'
            GROUP BY DATE_TRUNC('month', i.issue_date)
            ORDER BY DATE_TRUNC('month', i.issue_date) DESC
            """;

        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
            Statement stmt  = conn.createStatement();
            ResultSet rs    = stmt.executeQuery(query)) {

            LocalDate today = LocalDate.now();

            while (rs.next()) {
                // Determine if this period is filed or still due
                // Current month = Due, past months = Filed
                java.sql.Date periodDate = rs.getDate("period_date");
                LocalDate period = periodDate.toLocalDate();

                String status;
                if (period.getYear()  == today.getYear()
                   && period.getMonthValue() == today.getMonthValue()) {
                   status = "Due";      // current month not filed yet
                } else {
                   status = "Filed";    // past months assumed filed
                }

                Object[] row = {
                    rs.getString("period").trim(),
                    rs.getBigDecimal("taxable_sales"),
                    rs.getBigDecimal("output_vat"),
                    status
                };
                tableModel.addRow(row);
            }

        } catch (Exception e) {
            /* e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                "Failed to load VAT report:\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
            );*/
        }
    }
    

    // Format numbers as UGX with thousands separator
    private String formatUGX(java.math.BigDecimal amount) {
        if (amount == null) return "0";
        return java.text.NumberFormat
            .getNumberInstance()
            .format(amount);
    }
}