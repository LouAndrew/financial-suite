package compliancetool;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.*;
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
        // Validate table name (security - prevent SQL injection)
        if (!tableName.matches("^[a-zA-Z_][a-zA-Z0-9_]*$")) {
            error = new SQLException("Invalid table name: " + tableName);
            return null;
        }
        
        // Create parameterized query (table name can't be parameterized, but we validated it)
        String query = "SELECT * FROM " + tableName;
        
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
}