/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package views;

import compliancetool.InvoiceDueDateManager;
import compliancetool.ComplianceTheme;
import compliancetool.BulkImportDialog;
import compliancetool.DatabaseConnections;
import compliancetool.DatabaseTableLoader;
import compliancetool.GradientPanel;
import compliancetool.RoundedBorder;
import compliancetool.RoundedPanel;
import compliancetool.UIAnimator;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.LayoutManager;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.BasicStroke;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import javax.swing.JFrame;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.category.CategoryDataset;
import org.jfree.chart.axis.NumberAxis;

/**
 *
 * @author louis
 */
public class MainDash extends javax.swing.JFrame {
    
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(MainDash.class.getName());
    private RoundedPanel cardFailed;
    private RoundedPanel cardSubmitted;
    private RoundedPanel cardThisMonth;
    private RoundedPanel cardVAT;
    private RoundedBorder borderFailed;
    /**
     * Creates new form MainDash
     */
    // ── Current logged in user ──────────────────────────
    private int currentUserId;
    private String currentFullName;
    private String currentRole;

    // ── Current selected customer ───────────────────────
    private int currentCustomerId = -1;

    // ── Invoice totals ──────────────────────────────────
    private java.math.BigDecimal currentSubtotal   = java.math.BigDecimal.ZERO;
    private java.math.BigDecimal currentVATTotal    = java.math.BigDecimal.ZERO;
    private java.math.BigDecimal currentGrandTotal  = java.math.BigDecimal.ZERO;

    // ── Line items table model ──────────────────────────
    private javax.swing.table.DefaultTableModel lineItemModel;
    
    // ── Parallel lists for customer combobox ────────────────
    private java.util.List<Integer> customerIds  = new java.util.ArrayList<>();
    private java.util.List<String>  customerTINs = new java.util.ArrayList<>();
    
    public MainDash(int userId, String fullName, String role) {
        setUndecorated(true);
        setLocation(120,80);
        initComponents();
        configureWorkflowButtons();
        
        this.currentUserId   = userId;
        this.currentFullName = fullName;
        this.currentRole     = role;
    
        // Tell Java this combobox holds CustomerItem objects not Strings
        customerIds  = new java.util.ArrayList<>();
        customerTINs = new java.util.ArrayList<>();
        
        DefaultTableModel tb = (DefaultTableModel) customerTable.getModel();
        loadTableData("customer",tb);
        customerTable.setDefaultEditor(Object.class, null);
        
        DefaultTableModel tr = (DefaultTableModel) productsTable.getModel();
        loadTableData("product",tr);
        productsTable.setDefaultEditor(Object.class, null);
        
        loadTableData("invoice", (DefaultTableModel) invoiceTable.getModel());
        invoiceTable.setDefaultEditor(Object.class, null);
        loadTableData("all_invoice", (DefaultTableModel) allInvoiceTable.getModel());
        loadTableData("vat_report", (DefaultTableModel) vatReportsTable.getModel());
        loadTableData("submission_queue", (DefaultTableModel) queueTable.getModel());
        queueTable.setDefaultEditor(Object.class, null);

        YearMonth currentMonth = YearMonth.now();
        String periodLabel = currentMonth.format(
                DateTimeFormatter.ofPattern("MMMM yyyy"));
        countLabel.setText("-");
        amountLabel.setText("-");
        amountLabel2.setText("-");
        amountLabel3.setText("-");
        outpVatValue.setText("-");
        jLabel4.setText("-");
        taxableSalesValue.setText("-");
        exemptValue.setText("-");
        monthLabel.setText("Fiscalised rate");
        timeLabel.setText(periodLabel);
        tableTitle.setText("All invoices");
        vatReturnSummaryheading.setText("VAT summary - " + periodLabel);
        VATstatusLabel.setText("Invoice-based VAT totals");
        submissionStatus.setText("Loading URA submissions...");
        loadVATStatCards(currentMonth.getMonthValue(), currentMonth.getYear());
        loadDashboardStats();
        loadCustomers();
        insertCurrencies();
        setTodayDate();
        setupPaymentOptions();
        setupPaymentTerms();
        
        togglePanel("dashboard");
        setupMonthlyInvoiceChart();
        moveWindow(MainDash.this);
        jPanel15.setOpaque(false);
        jPanel15.setBorder(new RoundedBorder(new Color(0x2E3A22), 12, 1));
        jPanel15.setBackground(new Color(0x1C2416));
        jPanel14.setOpaque(false);
        jPanel14.setBorder(new RoundedBorder(new Color(0x2E3A22), 12, 1));
        jPanel14.setBackground(new Color(0x1C2416));
        
        borderFailed = new RoundedBorder(
                     new Color(0x1C2416),   // fill
                     new Color(0x2E3A22),   // border
                     12, 1
                     );
            jPanel1.setOpaque(false);
            jPanel1.setBorder(borderFailed);
        ComplianceTheme.styleWindow(this);
    }

    public MainDash() {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }
    private String formatUGX(java.math.BigDecimal amount) {

        // safety check — if database returns null, show 0
        if (amount == null) return "00";

        // NumberFormat.getNumberInstance() adds commas every 3 digits
        // e.g. 4212000 becomes 4,212,000
        return java.text.NumberFormat
            .getNumberInstance()
            .format(amount);
    }
    public void loadVATStatCards(int month, int year) {
        YearMonth period = YearMonth.of(year, month);
        String query = """
            SELECT
                COALESCE(SUM(CASE WHEN vr.name = 'Standard'
                    THEN il.line_subtotal ELSE 0 END), 0) AS taxable_sales,
                COALESCE(SUM(CASE WHEN vr.name = 'Standard'
                    THEN il.line_vat ELSE 0 END), 0) AS output_vat,
                COALESCE(SUM(CASE WHEN vr.name = 'Zero-rated'
                    THEN il.line_subtotal ELSE 0 END), 0) AS zero_rated,
                COALESCE(SUM(CASE WHEN vr.name = 'Exempt'
                    THEN il.line_subtotal ELSE 0 END), 0) AS exempt
            FROM invoice i
            LEFT JOIN invoice_line il ON il.invoice_id = i.id
            LEFT JOIN vat_rate vr ON vr.id = il.vat_rate_id
            WHERE i.status = 'SUBMITTED'
              AND i.issue_date >= ? AND i.issue_date < ?
            """;

        new SwingWorker<BigDecimal[], Void>() {
            @Override
            protected BigDecimal[] doInBackground() throws Exception {
                try (Connection connection = DatabaseConnections.getConnection();
                     PreparedStatement statement = connection.prepareStatement(query)) {
                    statement.setDate(1, java.sql.Date.valueOf(period.atDay(1)));
                    statement.setDate(2,
                            java.sql.Date.valueOf(period.plusMonths(1).atDay(1)));
                    try (ResultSet results = statement.executeQuery()) {
                        if (!results.next()) {
                            throw new SQLException("The VAT summary query returned no result.");
                        }
                        return new BigDecimal[] {
                            results.getBigDecimal("output_vat"),
                            results.getBigDecimal("taxable_sales"),
                            results.getBigDecimal("zero_rated"),
                            results.getBigDecimal("exempt")
                        };
                    }
                }
            }

            @Override
            protected void done() {
                try {
                    BigDecimal[] values = get();
                    outpVatValue.setText(formatUGX(values[0]));
                    jLabel4.setText(formatUGX(values[1]));
                    taxableSalesValue.setText(formatUGX(values[2]));
                    exemptValue.setText(formatUGX(values[3]));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showDatabaseLoadError("Loading VAT summary", ex);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    showDatabaseLoadError("Loading VAT summary", cause);
                }
            }
        }.execute();
    }

    private static final class DashboardStats {
        private final int invoiceCount;
        private final int submittedInvoiceCount;
        private final int pendingSubmissions;
        private final int failedSubmissions;
        private final int productsMissingCodes;

        private DashboardStats(int invoiceCount, int submittedInvoiceCount,
                int pendingSubmissions, int failedSubmissions, int productsMissingCodes) {
            this.invoiceCount = invoiceCount;
            this.submittedInvoiceCount = submittedInvoiceCount;
            this.pendingSubmissions = pendingSubmissions;
            this.failedSubmissions = failedSubmissions;
            this.productsMissingCodes = productsMissingCodes;
        }
    }

    private void loadDashboardStats() {
        String invoiceQuery = """
            SELECT COUNT(*) AS invoice_count,
                   COUNT(*) FILTER (WHERE status = 'SUBMITTED') AS submitted_count
            FROM invoice
            """;
        String queueQuery = """
            SELECT COUNT(*) FILTER (WHERE status IN ('PENDING', 'RETRYING')) AS pending_count,
                   COUNT(*) FILTER (WHERE status = 'FAILED') AS failed_count
            FROM submission_queue
            """;
        String missingCodesQuery = """
            SELECT COUNT(*) FROM product
            WHERE code IS NULL OR BTRIM(code) = ''
            """;

        new SwingWorker<DashboardStats, Void>() {
            @Override
            protected DashboardStats doInBackground() throws Exception {
                try (Connection connection = DatabaseConnections.getConnection();
                     PreparedStatement invoiceStatement =
                             connection.prepareStatement(invoiceQuery);
                     PreparedStatement queueStatement = connection.prepareStatement(queueQuery);
                     PreparedStatement missingCodesStatement =
                             connection.prepareStatement(missingCodesQuery)) {
                    int invoiceCount;
                    int submittedInvoiceCount;
                    try (ResultSet results = invoiceStatement.executeQuery()) {
                        if (!results.next()) {
                            throw new SQLException("The dashboard invoice query returned no result.");
                        }
                        invoiceCount = results.getInt("invoice_count");
                        submittedInvoiceCount = results.getInt("submitted_count");
                    }

                    int pendingSubmissions;
                    int failedSubmissions;
                    try (ResultSet results = queueStatement.executeQuery()) {
                        if (!results.next()) {
                            throw new SQLException("The submission queue query returned no result.");
                        }
                        pendingSubmissions = results.getInt("pending_count");
                        failedSubmissions = results.getInt("failed_count");
                    }

                    int productsMissingCodes;
                    try (ResultSet results = missingCodesStatement.executeQuery()) {
                        if (!results.next()) {
                            throw new SQLException("The product code query returned no result.");
                        }
                        productsMissingCodes = results.getInt(1);
                    }
                    return new DashboardStats(invoiceCount, submittedInvoiceCount,
                            pendingSubmissions, failedSubmissions, productsMissingCodes);
                }
            }

            @Override
            protected void done() {
                try {
                    DashboardStats stats = get();
                    int fiscalisedRate = stats.invoiceCount == 0 ? 0
                            : (int) Math.round(stats.submittedInvoiceCount * 100.0
                                    / stats.invoiceCount);
                    countLabel.setText(fiscalisedRate + "%");
                    comparisonLabel.setText(stats.submittedInvoiceCount + " of "
                            + stats.invoiceCount + " invoices marked submitted");
                    amountLabel.setText(Integer.toString(stats.pendingSubmissions));
                    timeLabel.setText("Waiting to submit");
                    amountLabel2.setText(Integer.toString(stats.failedSubmissions));
                    rateLabel.setText("Requires attention");
                    amountLabel3.setText(Integer.toString(stats.productsMissingCodes));
                    rateLabel2.setText("Add product codes");
                    monthLabel.setText("Submitted / fiscalised");
                    VATlabel.setText("Pending submissions");
                    submittedLabel.setText("Failed submissions");
                    pendingLabel.setText("Items missing codes");
                    submissionStatus.setText(stats.pendingSubmissions + " pending, "
                            + stats.failedSubmissions + " failed submission(s); "
                            + stats.productsMissingCodes + " product(s) missing codes");
                    VATstatusLabel.setText("Submitted invoices / total invoices");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showDatabaseLoadError("Loading dashboard statistics", ex);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    showDatabaseLoadError("Loading dashboard statistics", cause);
                }
            }
        }.execute();
    }

    private void configureWorkflowButtons() {
        JButton importInvoices = new JButton("Import invoices");
        JButton recurringInvoices = new JButton("Recurring invoices");
        JButton importProducts = new JButton("Import products");

        JPanel invoiceActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        invoiceActions.setOpaque(false);
        invoiceActions.add(searchBar);
        invoiceActions.add(statusComboBox);
        invoiceActions.add(newInvoice);
        invoiceActions.add(importInvoices);
        invoiceActions.add(recurringInvoices);

        JPanel invoiceHeading = new JPanel(new BorderLayout(8, 0));
        invoiceHeading.setOpaque(false);
        invoiceHeading.add(tableTitle, BorderLayout.CENTER);
        invoiceHeading.add(exportButton, BorderLayout.EAST);

        JPanel invoiceTop = new JPanel();
        invoiceTop.setOpaque(false);
        invoiceTop.setLayout(new javax.swing.BoxLayout(invoiceTop, javax.swing.BoxLayout.Y_AXIS));
        invoiceTop.add(invoiceActions);
        invoiceTop.add(invoiceHeading);
        invoicePanel.removeAll();
        invoicePanel.setLayout(new BorderLayout(8, 8));
        invoicePanel.add(invoiceTop, BorderLayout.NORTH);
        invoicePanel.add(jScrollPane1, BorderLayout.CENTER);

        JPanel productActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        productActions.setOpaque(false);
        productActions.add(tableHeading3);
        productActions.add(addProductButton3);
        productActions.add(importProducts);
        productsPanel.removeAll();
        productsPanel.setLayout(new BorderLayout(8, 8));
        productsPanel.add(productActions, BorderLayout.NORTH);
        productsPanel.add(scrollPane4, BorderLayout.CENTER);

        importInvoices.setToolTipText(BulkImportDialog.templateDescription(
                BulkImportDialog.ImportType.INVOICES));
        importProducts.setToolTipText(BulkImportDialog.templateDescription(
                BulkImportDialog.ImportType.PRODUCTS));
        importInvoices.addActionListener(event -> BulkImportDialog.chooseFile(this,
                BulkImportDialog.ImportType.INVOICES, currentUserId, () -> {
                    loadTableData("invoice", (DefaultTableModel) invoiceTable.getModel());
                    loadTableData("all_invoice", (DefaultTableModel) allInvoiceTable.getModel());
                    loadDashboardStats();
                }));
        importProducts.addActionListener(event -> BulkImportDialog.chooseFile(this,
                BulkImportDialog.ImportType.PRODUCTS, currentUserId, () -> {
                    loadTableData("product", (DefaultTableModel) productsTable.getModel());
                    loadDashboardStats();
                }));
        recurringInvoices.addActionListener(event -> new RecurringInvoicesDialog(this,
                currentUserId, () -> {
                    loadTableData("invoice", (DefaultTableModel) invoiceTable.getModel());
                    loadTableData("all_invoice", (DefaultTableModel) allInvoiceTable.getModel());
                    loadDashboardStats();
                }).setVisible(true));
        invoicePanel.revalidate();
        productsPanel.revalidate();
        invoicePanel.repaint();
        productsPanel.repaint();
    }

    private void showDatabaseLoadError(String operation, Throwable error) {
        logger.log(Level.WARNING, operation + " failed.", error);
        JOptionPane.showMessageDialog(this,
                operation + " failed:\n" + error.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
    }

    private static final class CustomerOption {
        private final int id;
        private final String name;
        private final String tin;

        private CustomerOption(int id, String name, String tin) {
            this.id = id;
            this.name = name;
            this.tin = tin;
        }
    }

    private void loadCustomers() {
        customerBox.removeAllItems();
        customerBox.addItem("-- Select customer --");
        customerIds.clear();
        customerTINs.clear();
        customerIds.add(-1);   // placeholder for blank first item
        customerTINs.add("");

        new SwingWorker<java.util.List<CustomerOption>, Void>() {
            @Override
            protected java.util.List<CustomerOption> doInBackground() throws Exception {
                String query = "SELECT id, name, tin FROM customer "
                        + "WHERE active = true ORDER BY name";
                java.util.List<CustomerOption> customers = new java.util.ArrayList<>();
                try (Connection connection = DatabaseConnections.getConnection();
                     PreparedStatement statement = connection.prepareStatement(query);
                     ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        customers.add(new CustomerOption(results.getInt("id"),
                                results.getString("name"), results.getString("tin")));
                    }
                }
                return customers;
            }

            @Override
            protected void done() {
                try {
                    for (CustomerOption customer : get()) {
                        customerBox.addItem(customer.name);
                        customerIds.add(customer.id);
                        customerTINs.add(customer.tin);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showDatabaseLoadError("Loading customers", ex);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    showDatabaseLoadError("Loading customers", cause);
                }
            }
        }.execute();
    }

    private void loadTableData(String tableName, DefaultTableModel tableModel) {
        tableModel.setRowCount(0);
        new DatabaseTableLoader(tableName, tableModel, this).execute();
    }
    private boolean validateInvoice() {

        // 1. Customer must be selected
        if (customerBox.getSelectedIndex() <= 0) {
            UIAnimator.shake(customerBox);
            JOptionPane.showMessageDialog(this,
                "Please select a customer.",
                "Validation Error",
                JOptionPane.WARNING_MESSAGE);
            return false;
        }

        // 2. Must have at least one line item
        if (lineItemModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "Add at least one line item.",
                "Validation Error",
                JOptionPane.WARNING_MESSAGE);
            return false;
        }

        // 3. Every line item must have a product selected
        for (int row = 0; row < lineItemModel.getRowCount(); row++) {
            Object product = lineItemModel.getValueAt(row, 0);
            if (product == null
             || product.toString().isBlank()
             || product.toString().contains("Select")) {
                JOptionPane.showMessageDialog(this,
                    "Row " + (row + 1) + " is missing a product.",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE);
                return false;
            }
        }

        // 4. Grand total must be greater than zero
        if (currentGrandTotal.compareTo(java.math.BigDecimal.ZERO) <= 0) {
            JOptionPane.showMessageDialog(this,
                "Grand total must be greater than zero.",
                "Validation Error",
                JOptionPane.WARNING_MESSAGE);
            return false;
        }

        // All checks passed
        return true;
    }
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new GradientPanel(
            new java.awt.Color(10, 20, 14),
            new java.awt.Color(26, 58, 36)
        );
        jPanel2 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x0A140E),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        layeredPane = new javax.swing.JLayeredPane();
        dashboardPanel =  new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        scrollPane = new javax.swing.JScrollPane();
        dashBoard = new javax.swing.JPanel();
        view6 = new javax.swing.JPanel();
        graphView = new javax.swing.JPanel();
        jLabel18 = new javax.swing.JLabel();
        jLabel19 = new javax.swing.JLabel();
        month1 = new javax.swing.JLabel();
        month2 = new javax.swing.JLabel();
        month3 = new javax.swing.JLabel();
        month4 = new javax.swing.JLabel();
        month5 = new javax.swing.JLabel();
        month6 = new javax.swing.JLabel();
        jSeparator5 = new javax.swing.JSeparator();
        jScrollPane4 = new javax.swing.JScrollPane();
        invoiceTable = new javax.swing.JTable();
        jPanel9 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        monthLabel = new javax.swing.JLabel();
        countLabel = new javax.swing.JLabel();
        comparisonLabel = new javax.swing.JLabel();
        jPanel10 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        VATlabel = new javax.swing.JLabel();
        amountLabel = new javax.swing.JLabel();
        timeLabel = new javax.swing.JLabel();
        jPanel11 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        submittedLabel = new javax.swing.JLabel();
        amountLabel2 = new javax.swing.JLabel();
        rateLabel = new javax.swing.JLabel();
        jPanel12 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        pendingLabel = new javax.swing.JLabel();
        amountLabel3 = new javax.swing.JLabel();
        rateLabel2 = new javax.swing.JLabel();
        jPanel14 = new javax.swing.JPanel();
        VATstatusLabel = new javax.swing.JLabel();
        jPanel15 = new javax.swing.JPanel();
        submissionStatus = new javax.swing.JLabel();
        barChartPanel = new javax.swing.JPanel();
        invoicePanel = new javax.swing.JPanel();
        newInvoice = new javax.swing.JButton();
        searchBar = new javax.swing.JTextField();
        statusComboBox = new javax.swing.JComboBox<>();
        jScrollPane1 = new javax.swing.JScrollPane();
        allInvoiceTable = new javax.swing.JTable();
        tableTitle = new javax.swing.JLabel();
        exportButton = new javax.swing.JButton();
        newInvoicePanel = new javax.swing.JPanel();
        customerLabel = new javax.swing.JLabel();
        TINfield = new javax.swing.JTextField();
        customerBox = new javax.swing.JComboBox<>();
        customerTINlabel = new javax.swing.JLabel();
        invoiceDateLabel = new javax.swing.JLabel();
        dueDateLabel = new javax.swing.JLabel();
        invoiceDateBox = new javax.swing.JComboBox<>();
        dueDateBox = new javax.swing.JComboBox<>();
        currencyLabel = new javax.swing.JLabel();
        paymentTermsLabel = new javax.swing.JLabel();
        currencyBox = new javax.swing.JComboBox<>();
        paymentTermsBox = new javax.swing.JComboBox<>();
        separator = new javax.swing.JSeparator();
        tableHeadingLabel = new javax.swing.JLabel();
        scrollPane2 = new javax.swing.JScrollPane();
        invoiceTable2 = new javax.swing.JTable();
        addLineButton = new javax.swing.JButton();
        submitButton2 = new javax.swing.JButton();
        draftButton = new javax.swing.JButton();
        warningLabel = new javax.swing.JLabel();
        jPanel16 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        VATLabel = new javax.swing.JLabel();
        VATvalue = new javax.swing.JLabel();
        jPanel17 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        grandTotalLabel = new javax.swing.JLabel();
        grandTotalValue = new javax.swing.JLabel();
        jPanel18 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        subtotalLabel = new javax.swing.JLabel();
        subtotalValue = new javax.swing.JLabel();
        customersPanel = new javax.swing.JPanel();
        addCustomerButton2 = new javax.swing.JButton();
        scrollPane3 = new javax.swing.JScrollPane();
        customerTable = new javax.swing.JTable();
        tableHeading2 = new javax.swing.JLabel();
        productsPanel = new javax.swing.JPanel();
        addProductButton3 = new javax.swing.JButton();
        scrollPane4 = new javax.swing.JScrollPane();
        productsTable = new javax.swing.JTable();
        tableHeading3 = new javax.swing.JLabel();
        VATreportsPanel = new javax.swing.JPanel();
        vatPanelCard1 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        outpVatLabel = new javax.swing.JLabel();
        outpVatValue = new javax.swing.JLabel();
        vatPanelCard2 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        taxableSalesLabel = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        vatPanelCard3 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        jLabel5 = new javax.swing.JLabel();
        taxableSalesValue = new javax.swing.JLabel();
        vatPanelCard4 = new compliancetool.RoundedPanel(
            new java.awt.Color(0x1A2420),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        exemptLabel = new javax.swing.JLabel();
        exemptValue = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        vatReportsTable = new javax.swing.JTable();
        exportPDFButton = new javax.swing.JButton();
        vatReturnSummaryheading = new javax.swing.JLabel();
        submitQueuePanel = new javax.swing.JPanel();
        tableTitle3 = new javax.swing.JLabel();
        jScrollPane3 = new javax.swing.JScrollPane();
        queueTable = new javax.swing.JTable();
        retryButton = new javax.swing.JButton();
        settingsPanel = new javax.swing.JPanel();
        configurationTitle = new javax.swing.JLabel();
        clientIDLabel = new javax.swing.JLabel();
        APIEndpointLabel = new javax.swing.JLabel();
        certificateLabel = new javax.swing.JLabel();
        invoicePrefixLabel = new javax.swing.JLabel();
        IDField = new javax.swing.JTextField();
        APIEndpointField = new javax.swing.JTextField();
        certificateField = new javax.swing.JTextField();
        invoicePrefixField = new javax.swing.JTextField();
        saveButton = new javax.swing.JButton();
        mainButtonPanel = new compliancetool.RoundedPanel(
            new java.awt.Color(0x0A140E),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        mainLabel = new javax.swing.JLabel();
        dashBoardButton = new javax.swing.JButton();
        invoiceButton = new javax.swing.JButton();
        newInvoiceButton = new javax.swing.JButton();
        dataButtonPanel = new compliancetool.RoundedPanel(
            new java.awt.Color(0x0A140E),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        customersButton = new javax.swing.JButton();
        productsButton = new javax.swing.JButton();
        dataLabel = new javax.swing.JLabel();
        reportsButtonPanel = new compliancetool.RoundedPanel(
            new java.awt.Color(0x0A140E),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        VATbutton = new javax.swing.JButton();
        submitButton = new javax.swing.JButton();
        reportsLabel = new javax.swing.JLabel();
        settingsButton = new javax.swing.JButton();
        logoutButton = new javax.swing.JButton();
        closeButton = new javax.swing.JButton();
        hideButton = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setSize(new java.awt.Dimension(1300, 700));

        layeredPane.setForeground(new java.awt.Color(0, 0, 0));

        dashboardPanel.setBackground(new java.awt.Color(0, 0, 0));
        dashboardPanel.setForeground(new java.awt.Color(0, 0, 0));
        dashboardPanel.setPreferredSize(new java.awt.Dimension(572, 572));

        scrollPane.setBorder(null);

        javax.swing.GroupLayout view6Layout = new javax.swing.GroupLayout(view6);
        view6.setLayout(view6Layout);
        view6Layout.setHorizontalGroup(
            view6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 401, Short.MAX_VALUE)
        );
        view6Layout.setVerticalGroup(
            view6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 29, Short.MAX_VALUE)
        );

        jLabel18.setFont(jLabel18.getFont().deriveFont(jLabel18.getFont().getStyle() | java.awt.Font.BOLD, jLabel18.getFont().getSize()+1));
        jLabel18.setText("Monthly invoice volume");

        jLabel19.setFont(jLabel19.getFont().deriveFont(jLabel19.getFont().getStyle() | java.awt.Font.BOLD, jLabel19.getFont().getSize()+1));
        jLabel19.setText("Last 6 months");

        month1.setFont(new java.awt.Font("URW Bookman", 1, 13)); // NOI18N
        month1.setText("Oct");

        month2.setFont(new java.awt.Font("URW Bookman", 1, 13)); // NOI18N
        month2.setText("Nov");

        month3.setFont(new java.awt.Font("URW Bookman", 1, 13)); // NOI18N
        month3.setText("Dec");

        month4.setFont(new java.awt.Font("URW Bookman", 1, 13)); // NOI18N
        month4.setText("Jan");

        month5.setFont(new java.awt.Font("URW Bookman", 1, 13)); // NOI18N
        month5.setText("Feb");

        month6.setFont(new java.awt.Font("URW Bookman", 1, 13)); // NOI18N
        month6.setText("Mar");

        javax.swing.GroupLayout graphViewLayout = new javax.swing.GroupLayout(graphView);
        graphView.setLayout(graphViewLayout);
        graphViewLayout.setHorizontalGroup(
            graphViewLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(graphViewLayout.createSequentialGroup()
                .addGroup(graphViewLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(graphViewLayout.createSequentialGroup()
                        .addGap(16, 16, 16)
                        .addGroup(graphViewLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(graphViewLayout.createSequentialGroup()
                                .addComponent(month1)
                                .addGap(92, 92, 92)
                                .addComponent(month2)
                                .addGap(98, 98, 98)
                                .addComponent(month3)
                                .addGap(101, 101, 101)
                                .addComponent(month4)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(month5)
                                .addGap(46, 46, 46))
                            .addGroup(graphViewLayout.createSequentialGroup()
                                .addComponent(jLabel18)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jLabel19)
                                .addGap(72, 72, 72))))
                    .addGroup(graphViewLayout.createSequentialGroup()
                        .addGap(26, 26, 26)
                        .addComponent(jSeparator5)))
                .addGap(25, 25, 25)
                .addComponent(month6)
                .addContainerGap())
        );
        graphViewLayout.setVerticalGroup(
            graphViewLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(graphViewLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(graphViewLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel18)
                    .addComponent(jLabel19))
                .addGap(0, 0, 0)
                .addComponent(jSeparator5, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(graphViewLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(month1)
                    .addComponent(month2)
                    .addComponent(month3)
                    .addComponent(month4)
                    .addComponent(month5)
                    .addComponent(month6))
                .addContainerGap())
        );

        invoiceTable.setFont(invoiceTable.getFont());
        invoiceTable.setForeground(new java.awt.Color(51, 51, 51));
        invoiceTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Invoice#", "Customer", "Date", "Amount", "Status"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        invoiceTable.setCellSelectionEnabled(true);
        invoiceTable.setShowGrid(false);
        jScrollPane4.setViewportView(invoiceTable);

        monthLabel.setFont(monthLabel.getFont().deriveFont(monthLabel.getFont().getStyle() | java.awt.Font.BOLD, monthLabel.getFont().getSize()+3));
        monthLabel.setText("This month");

        countLabel.setFont(countLabel.getFont().deriveFont(countLabel.getFont().getStyle() | java.awt.Font.BOLD, countLabel.getFont().getSize()+27));
        countLabel.setText("00");

        comparisonLabel.setFont(comparisonLabel.getFont().deriveFont(comparisonLabel.getFont().getStyle() | java.awt.Font.BOLD));
        comparisonLabel.setText("-");

        javax.swing.GroupLayout jPanel9Layout = new javax.swing.GroupLayout(jPanel9);
        jPanel9.setLayout(jPanel9Layout);
        jPanel9Layout.setHorizontalGroup(
            jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel9Layout.createSequentialGroup()
                        .addGap(27, 27, 27)
                        .addComponent(comparisonLabel))
                    .addGroup(jPanel9Layout.createSequentialGroup()
                        .addGap(61, 61, 61)
                        .addComponent(countLabel))
                    .addGroup(jPanel9Layout.createSequentialGroup()
                        .addGap(51, 51, 51)
                        .addComponent(monthLabel)))
                .addContainerGap(55, Short.MAX_VALUE))
        );
        jPanel9Layout.setVerticalGroup(
            jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(monthLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 17, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(countLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(comparisonLabel)
                .addGap(12, 12, 12))
        );

        VATlabel.setFont(VATlabel.getFont().deriveFont(VATlabel.getFont().getStyle() | java.awt.Font.BOLD, VATlabel.getFont().getSize()+3));
        VATlabel.setText("Pending submissions");

        amountLabel.setFont(amountLabel.getFont().deriveFont(amountLabel.getFont().getStyle() | java.awt.Font.BOLD, amountLabel.getFont().getSize()+27));
        amountLabel.setText("00");

        timeLabel.setFont(timeLabel.getFont().deriveFont(timeLabel.getFont().getStyle() | java.awt.Font.BOLD));
        timeLabel.setText("-");

        javax.swing.GroupLayout jPanel10Layout = new javax.swing.GroupLayout(jPanel10);
        jPanel10.setLayout(jPanel10Layout);
        jPanel10Layout.setHorizontalGroup(
            jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel10Layout.createSequentialGroup()
                .addGap(59, 59, 59)
                .addGroup(jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(timeLabel)
                    .addGroup(jPanel10Layout.createSequentialGroup()
                        .addGap(13, 13, 13)
                        .addComponent(amountLabel)))
                .addContainerGap(53, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel10Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(VATlabel)
                .addGap(44, 44, 44))
        );
        jPanel10Layout.setVerticalGroup(
            jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel10Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(VATlabel, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(amountLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(timeLabel)
                .addContainerGap(25, Short.MAX_VALUE))
        );

        submittedLabel.setFont(submittedLabel.getFont().deriveFont(submittedLabel.getFont().getStyle() | java.awt.Font.BOLD, submittedLabel.getFont().getSize()+3));
        submittedLabel.setText("Failed submissions");

        amountLabel2.setFont(amountLabel2.getFont().deriveFont(amountLabel2.getFont().getStyle() | java.awt.Font.BOLD, amountLabel2.getFont().getSize()+27));
        amountLabel2.setText("00");

        rateLabel.setFont(rateLabel.getFont().deriveFont(rateLabel.getFont().getStyle() | java.awt.Font.BOLD));
        rateLabel.setText("-");

        javax.swing.GroupLayout jPanel11Layout = new javax.swing.GroupLayout(jPanel11);
        jPanel11.setLayout(jPanel11Layout);
        jPanel11Layout.setHorizontalGroup(
            jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel11Layout.createSequentialGroup()
                .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel11Layout.createSequentialGroup()
                        .addGap(61, 61, 61)
                        .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(rateLabel)
                            .addComponent(amountLabel2)))
                    .addGroup(jPanel11Layout.createSequentialGroup()
                        .addGap(45, 45, 45)
                        .addComponent(submittedLabel)))
                .addContainerGap(65, Short.MAX_VALUE))
        );
        jPanel11Layout.setVerticalGroup(
            jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel11Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(submittedLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(amountLabel2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(rateLabel)
                .addContainerGap(19, Short.MAX_VALUE))
        );

        pendingLabel.setFont(pendingLabel.getFont().deriveFont(pendingLabel.getFont().getStyle() | java.awt.Font.BOLD, pendingLabel.getFont().getSize()+3));
        pendingLabel.setText("Items missing codes");

        amountLabel3.setFont(amountLabel3.getFont().deriveFont(amountLabel3.getFont().getStyle() | java.awt.Font.BOLD, amountLabel3.getFont().getSize()+27));
        amountLabel3.setText("00");

        rateLabel2.setFont(rateLabel2.getFont().deriveFont(rateLabel2.getFont().getStyle() | java.awt.Font.BOLD));
        rateLabel2.setText("Needs attention");

        javax.swing.GroupLayout jPanel12Layout = new javax.swing.GroupLayout(jPanel12);
        jPanel12.setLayout(jPanel12Layout);
        jPanel12Layout.setHorizontalGroup(
            jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel12Layout.createSequentialGroup()
                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel12Layout.createSequentialGroup()
                        .addGap(15, 15, 15)
                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(rateLabel2)
                            .addComponent(pendingLabel)))
                    .addGroup(jPanel12Layout.createSequentialGroup()
                        .addGap(53, 53, 53)
                        .addComponent(amountLabel3)))
                .addGap(0, 35, Short.MAX_VALUE))
        );
        jPanel12Layout.setVerticalGroup(
            jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel12Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(pendingLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(amountLabel3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(rateLabel2)
                .addGap(12, 12, 12))
        );

        VATstatusLabel.setFont(VATstatusLabel.getFont());
        VATstatusLabel.setText("Invoice-based VAT totals");

        javax.swing.GroupLayout jPanel14Layout = new javax.swing.GroupLayout(jPanel14);
        jPanel14.setLayout(jPanel14Layout);
        jPanel14Layout.setHorizontalGroup(
            jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel14Layout.createSequentialGroup()
                .addContainerGap(16, Short.MAX_VALUE)
                .addComponent(VATstatusLabel)
                .addContainerGap())
        );
        jPanel14Layout.setVerticalGroup(
            jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(VATstatusLabel)
        );

        submissionStatus.setFont(submissionStatus.getFont().deriveFont(submissionStatus.getFont().getStyle() | java.awt.Font.BOLD, submissionStatus.getFont().getSize()-3));
        submissionStatus.setText("Loading URA submissions...");

        javax.swing.GroupLayout jPanel15Layout = new javax.swing.GroupLayout(jPanel15);
        jPanel15.setLayout(jPanel15Layout);
        jPanel15Layout.setHorizontalGroup(
            jPanel15Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel15Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(submissionStatus)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel15Layout.setVerticalGroup(
            jPanel15Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(submissionStatus, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout barChartPanelLayout = new javax.swing.GroupLayout(barChartPanel);
        barChartPanel.setLayout(barChartPanelLayout);
        barChartPanelLayout.setHorizontalGroup(
            barChartPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 0, Short.MAX_VALUE)
        );
        barChartPanelLayout.setVerticalGroup(
            barChartPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 269, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout dashBoardLayout = new javax.swing.GroupLayout(dashBoard);
        dashBoard.setLayout(dashBoardLayout);
        dashBoardLayout.setHorizontalGroup(
            dashBoardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, dashBoardLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(dashBoardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(dashBoardLayout.createSequentialGroup()
                        .addComponent(graphView, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGap(9, 9, 9))
                    .addGroup(dashBoardLayout.createSequentialGroup()
                        .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, 1005, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(19, Short.MAX_VALUE))
                    .addGroup(dashBoardLayout.createSequentialGroup()
                        .addGap(33, 33, 33)
                        .addGroup(dashBoardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(barChartPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(dashBoardLayout.createSequentialGroup()
                                .addGroup(dashBoardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(dashBoardLayout.createSequentialGroup()
                                        .addComponent(jPanel15, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(view6, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED))
                                    .addGroup(dashBoardLayout.createSequentialGroup()
                                        .addComponent(jPanel9, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(71, 71, 71)
                                        .addComponent(jPanel10, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(jPanel11, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(68, 68, 68)))
                                .addGroup(dashBoardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jPanel12, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jPanel14, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                        .addGap(25, 25, 25))))
        );
        dashBoardLayout.setVerticalGroup(
            dashBoardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(dashBoardLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addGroup(dashBoardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel10, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel9, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel11, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel12, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGroup(dashBoardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(dashBoardLayout.createSequentialGroup()
                        .addGap(55, 55, 55)
                        .addComponent(jPanel15, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(dashBoardLayout.createSequentialGroup()
                        .addGap(41, 41, 41)
                        .addGroup(dashBoardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jPanel14, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(view6, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(barChartPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(graphView, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        scrollPane.setViewportView(dashBoard);

        javax.swing.GroupLayout dashboardPanelLayout = new javax.swing.GroupLayout(dashboardPanel);
        dashboardPanel.setLayout(dashboardPanelLayout);
        dashboardPanelLayout.setHorizontalGroup(
            dashboardPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(scrollPane, javax.swing.GroupLayout.PREFERRED_SIZE, 1039, javax.swing.GroupLayout.PREFERRED_SIZE)
        );
        dashboardPanelLayout.setVerticalGroup(
            dashboardPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(scrollPane, javax.swing.GroupLayout.DEFAULT_SIZE, 572, Short.MAX_VALUE)
        );

        invoicePanel.setForeground(new java.awt.Color(255, 255, 255));

        newInvoice.setFont(newInvoice.getFont());
        newInvoice.setForeground(new java.awt.Color(255, 255, 255));
        newInvoice.setText("+ New invoice");
        newInvoice.addActionListener(this::newInvoiceActionPerformed);

        searchBar.setFont(searchBar.getFont());
        searchBar.setForeground(new java.awt.Color(255, 255, 255));
        searchBar.setText("Search invoice...");
        searchBar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mousePressed(java.awt.event.MouseEvent evt) {
                searchBarMousePressed(evt);
            }
        });

        statusComboBox.setFont(statusComboBox.getFont());
        statusComboBox.setForeground(new java.awt.Color(255, 255, 255));
        statusComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All statuses", "Confirmed", "Pending" }));

        allInvoiceTable.setFont(allInvoiceTable.getFont().deriveFont(allInvoiceTable.getFont().getStyle() | java.awt.Font.BOLD, allInvoiceTable.getFont().getSize()+1));
        allInvoiceTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Invoice#", "Customer", "TIN", "Date", "Total(UGX)", "VAT(UGX)"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        allInvoiceTable.setColumnSelectionAllowed(true);
        allInvoiceTable.setShowGrid(false);
        jScrollPane1.setViewportView(allInvoiceTable);

        tableTitle.setFont(tableTitle.getFont().deriveFont(tableTitle.getFont().getStyle() | java.awt.Font.BOLD));
        tableTitle.setText("All invoices");

        exportButton.setFont(exportButton.getFont());
        exportButton.setForeground(new java.awt.Color(255, 255, 255));
        exportButton.setText("Export");

        javax.swing.GroupLayout invoicePanelLayout = new javax.swing.GroupLayout(invoicePanel);
        invoicePanel.setLayout(invoicePanelLayout);
        invoicePanelLayout.setHorizontalGroup(
            invoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(invoicePanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(invoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(invoicePanelLayout.createSequentialGroup()
                        .addGroup(invoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jScrollPane1)
                            .addGroup(invoicePanelLayout.createSequentialGroup()
                                .addGap(10, 10, 10)
                                .addComponent(tableTitle)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 726, Short.MAX_VALUE)
                                .addComponent(exportButton, javax.swing.GroupLayout.PREFERRED_SIZE, 121, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(15, 15, 15))
                    .addGroup(invoicePanelLayout.createSequentialGroup()
                        .addComponent(searchBar, javax.swing.GroupLayout.PREFERRED_SIZE, 281, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(statusComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 172, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(newInvoice)
                        .addGap(1, 1, 1))))
        );
        invoicePanelLayout.setVerticalGroup(
            invoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(invoicePanelLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(invoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(searchBar)
                    .addGroup(invoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(newInvoice, javax.swing.GroupLayout.PREFERRED_SIZE, 47, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(statusComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 47, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGroup(invoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(invoicePanelLayout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(exportButton, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, invoicePanelLayout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(tableTitle)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)))
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 403, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        customerLabel.setFont(customerLabel.getFont().deriveFont(customerLabel.getFont().getStyle() | java.awt.Font.BOLD));
        customerLabel.setText("Customer");

        TINfield.setFont(TINfield.getFont());

        customerBox.setFont(customerBox.getFont());
        customerBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));
        customerBox.addActionListener(this::customerBoxActionPerformed);

        customerTINlabel.setFont(customerTINlabel.getFont().deriveFont(customerTINlabel.getFont().getStyle() | java.awt.Font.BOLD));
        customerTINlabel.setText("Customer TIN");

        invoiceDateLabel.setFont(invoiceDateLabel.getFont().deriveFont(invoiceDateLabel.getFont().getStyle() | java.awt.Font.BOLD));
        invoiceDateLabel.setText("Invoice date");

        dueDateLabel.setFont(dueDateLabel.getFont().deriveFont(dueDateLabel.getFont().getStyle() | java.awt.Font.BOLD));
        dueDateLabel.setText("Due date");

        invoiceDateBox.setFont(invoiceDateBox.getFont());
        invoiceDateBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        dueDateBox.setFont(dueDateBox.getFont());
        dueDateBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        currencyLabel.setFont(currencyLabel.getFont().deriveFont(currencyLabel.getFont().getStyle() | java.awt.Font.BOLD));
        currencyLabel.setText("Currency");

        paymentTermsLabel.setFont(paymentTermsLabel.getFont().deriveFont(paymentTermsLabel.getFont().getStyle() | java.awt.Font.BOLD));
        paymentTermsLabel.setText("Payment terms");

        currencyBox.setFont(currencyBox.getFont());
        currencyBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        paymentTermsBox.setFont(paymentTermsBox.getFont());
        paymentTermsBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        tableHeadingLabel.setFont(tableHeadingLabel.getFont().deriveFont(tableHeadingLabel.getFont().getStyle() | java.awt.Font.BOLD));
        tableHeadingLabel.setText("Line items");

        invoiceTable2.setFont(invoiceTable2.getFont().deriveFont(invoiceTable2.getFont().getStyle() | java.awt.Font.BOLD, invoiceTable2.getFont().getSize()+1));
        invoiceTable2.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Product", "Quantity", "Unit price", "VAT %", "VAT amount"
            }
        ));
        scrollPane2.setViewportView(invoiceTable2);

        addLineButton.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        addLineButton.setText("+ Add line item");
        addLineButton.addActionListener(this::addLineButtonActionPerformed);

        submitButton2.setFont(submitButton2.getFont().deriveFont(submitButton2.getFont().getStyle() | java.awt.Font.BOLD));
        submitButton2.setText("Save & submit to URA");
        submitButton2.addActionListener(this::submitButton2ActionPerformed);

        draftButton.setFont(draftButton.getFont().deriveFont(draftButton.getFont().getStyle() | java.awt.Font.BOLD));
        draftButton.setText("Save as draft");
        draftButton.addActionListener(this::draftButtonActionPerformed);

        warningLabel.setFont(warningLabel.getFont().deriveFont(warningLabel.getFont().getStyle() | java.awt.Font.BOLD));
        warningLabel.setText("All required fields validated -ready to submit to URA");

        VATLabel.setFont(VATLabel.getFont().deriveFont(VATLabel.getFont().getStyle() | java.awt.Font.BOLD, VATLabel.getFont().getSize()+5));
        VATLabel.setText("VAT(18%)");

        VATvalue.setFont(VATvalue.getFont().deriveFont(VATvalue.getFont().getStyle() | java.awt.Font.BOLD, VATvalue.getFont().getSize()+17));
        VATvalue.setText("00");

        javax.swing.GroupLayout jPanel16Layout = new javax.swing.GroupLayout(jPanel16);
        jPanel16.setLayout(jPanel16Layout);
        jPanel16Layout.setHorizontalGroup(
            jPanel16Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel16Layout.createSequentialGroup()
                .addContainerGap(32, Short.MAX_VALUE)
                .addComponent(VATLabel)
                .addGap(25, 25, 25))
            .addGroup(jPanel16Layout.createSequentialGroup()
                .addGap(49, 49, 49)
                .addComponent(VATvalue)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel16Layout.setVerticalGroup(
            jPanel16Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel16Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(VATLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(VATvalue))
        );

        grandTotalLabel.setFont(grandTotalLabel.getFont().deriveFont(grandTotalLabel.getFont().getStyle() | java.awt.Font.BOLD, grandTotalLabel.getFont().getSize()+5));
        grandTotalLabel.setText("Grand total");

        grandTotalValue.setFont(grandTotalValue.getFont().deriveFont(grandTotalValue.getFont().getStyle() | java.awt.Font.BOLD, grandTotalValue.getFont().getSize()+17));
        grandTotalValue.setText("00");

        javax.swing.GroupLayout jPanel17Layout = new javax.swing.GroupLayout(jPanel17);
        jPanel17.setLayout(jPanel17Layout);
        jPanel17Layout.setHorizontalGroup(
            jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel17Layout.createSequentialGroup()
                .addContainerGap(20, Short.MAX_VALUE)
                .addComponent(grandTotalLabel)
                .addGap(17, 17, 17))
            .addGroup(jPanel17Layout.createSequentialGroup()
                .addGap(39, 39, 39)
                .addComponent(grandTotalValue)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel17Layout.setVerticalGroup(
            jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel17Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(grandTotalLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(grandTotalValue)
                .addContainerGap())
        );

        subtotalLabel.setFont(subtotalLabel.getFont().deriveFont(subtotalLabel.getFont().getStyle() | java.awt.Font.BOLD, subtotalLabel.getFont().getSize()+5));
        subtotalLabel.setText("Sub total");

        subtotalValue.setFont(subtotalValue.getFont().deriveFont(subtotalValue.getFont().getStyle() | java.awt.Font.BOLD, subtotalValue.getFont().getSize()+17));
        subtotalValue.setText("00");

        javax.swing.GroupLayout jPanel18Layout = new javax.swing.GroupLayout(jPanel18);
        jPanel18.setLayout(jPanel18Layout);
        jPanel18Layout.setHorizontalGroup(
            jPanel18Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel18Layout.createSequentialGroup()
                .addGroup(jPanel18Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel18Layout.createSequentialGroup()
                        .addGap(20, 20, 20)
                        .addComponent(subtotalLabel))
                    .addGroup(jPanel18Layout.createSequentialGroup()
                        .addGap(38, 38, 38)
                        .addComponent(subtotalValue)))
                .addContainerGap(26, Short.MAX_VALUE))
        );
        jPanel18Layout.setVerticalGroup(
            jPanel18Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel18Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(subtotalLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(subtotalValue)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout newInvoicePanelLayout = new javax.swing.GroupLayout(newInvoicePanel);
        newInvoicePanel.setLayout(newInvoicePanelLayout);
        newInvoicePanelLayout.setHorizontalGroup(
            newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(newInvoicePanelLayout.createSequentialGroup()
                .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(newInvoicePanelLayout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(scrollPane2)
                            .addGroup(newInvoicePanelLayout.createSequentialGroup()
                                .addComponent(tableHeadingLabel)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(addLineButton, javax.swing.GroupLayout.PREFERRED_SIZE, 173, javax.swing.GroupLayout.PREFERRED_SIZE))))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, newInvoicePanelLayout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(customerLabel)
                            .addComponent(customerBox, 0, 180, Short.MAX_VALUE)
                            .addComponent(invoiceDateLabel)
                            .addComponent(invoiceDateBox, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(currencyLabel)
                            .addComponent(currencyBox, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(paymentTermsLabel)
                                    .addComponent(paymentTermsBox, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(dueDateLabel)
                                    .addComponent(dueDateBox, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addComponent(customerTINlabel))
                            .addComponent(TINfield, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(newInvoicePanelLayout.createSequentialGroup()
                        .addGap(22, 22, 22)
                        .addComponent(separator))
                    .addGroup(newInvoicePanelLayout.createSequentialGroup()
                        .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(newInvoicePanelLayout.createSequentialGroup()
                                .addGap(44, 44, 44)
                                .addComponent(jPanel18, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 323, Short.MAX_VALUE)
                                .addComponent(jPanel16, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(214, 214, 214))
                            .addGroup(newInvoicePanelLayout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(draftButton, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                        .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, newInvoicePanelLayout.createSequentialGroup()
                                .addComponent(submitButton2)
                                .addGap(38, 38, 38))
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, newInvoicePanelLayout.createSequentialGroup()
                                .addComponent(jPanel17, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(20, 20, 20)))))
                .addContainerGap())
            .addGroup(newInvoicePanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(warningLabel)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        newInvoicePanelLayout.setVerticalGroup(
            newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(newInvoicePanelLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(customerLabel)
                    .addComponent(customerTINlabel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(customerBox, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(TINfield, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(invoiceDateLabel)
                    .addComponent(dueDateLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 16, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(invoiceDateBox, javax.swing.GroupLayout.DEFAULT_SIZE, 40, Short.MAX_VALUE)
                    .addComponent(dueDateBox))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(currencyLabel)
                    .addComponent(paymentTermsLabel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(currencyBox, javax.swing.GroupLayout.DEFAULT_SIZE, 40, Short.MAX_VALUE)
                    .addComponent(paymentTermsBox))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(separator, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(tableHeadingLabel)
                    .addComponent(addLineButton, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(8, 8, 8)
                .addComponent(scrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 171, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addComponent(jPanel18, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jPanel16, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addComponent(jPanel17, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(55, 55, 55)
                .addComponent(warningLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(newInvoicePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(submitButton2, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 51, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(draftButton, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 51, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );

        addCustomerButton2.setFont(addCustomerButton2.getFont());
        addCustomerButton2.setForeground(new java.awt.Color(255, 255, 255));
        addCustomerButton2.setText("+ Add Customer");
        addCustomerButton2.addActionListener(this::addCustomerButton2ActionPerformed);

        customerTable.setFont(customerTable.getFont());
        customerTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Name", "TIN", "Phone", "Email", "Invoice#"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        scrollPane3.setViewportView(customerTable);

        tableHeading2.setFont(tableHeading2.getFont().deriveFont(tableHeading2.getFont().getStyle() | java.awt.Font.BOLD, tableHeading2.getFont().getSize()+17));
        tableHeading2.setText("Customers");

        javax.swing.GroupLayout customersPanelLayout = new javax.swing.GroupLayout(customersPanel);
        customersPanel.setLayout(customersPanelLayout);
        customersPanelLayout.setHorizontalGroup(
            customersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(customersPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(scrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 1028, Short.MAX_VALUE)
                .addContainerGap())
            .addGroup(customersPanelLayout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addComponent(tableHeading2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(addCustomerButton2)
                .addGap(14, 14, 14))
        );
        customersPanelLayout.setVerticalGroup(
            customersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(customersPanelLayout.createSequentialGroup()
                .addGap(11, 11, 11)
                .addGroup(customersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(addCustomerButton2, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(tableHeading2))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(scrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 535, Short.MAX_VALUE))
        );

        addProductButton3.setFont(addProductButton3.getFont());
        addProductButton3.setForeground(new java.awt.Color(255, 255, 255));
        addProductButton3.setText("+ Add Product");
        addProductButton3.addActionListener(this::addProductButton3ActionPerformed);

        productsTable.setFont(productsTable.getFont().deriveFont(productsTable.getFont().getStyle() & ~java.awt.Font.BOLD, productsTable.getFont().getSize()-3));
        productsTable.setForeground(new java.awt.Color(51, 51, 51));
        productsTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Code", "Name", "Unit price(UGX)", "VAT category"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        scrollPane4.setViewportView(productsTable);

        tableHeading3.setFont(tableHeading3.getFont().deriveFont(tableHeading3.getFont().getStyle() | java.awt.Font.BOLD, tableHeading3.getFont().getSize()+17));
        tableHeading3.setText("Products & Services");

        javax.swing.GroupLayout productsPanelLayout = new javax.swing.GroupLayout(productsPanel);
        productsPanel.setLayout(productsPanelLayout);
        productsPanelLayout.setHorizontalGroup(
            productsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(productsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(scrollPane4, javax.swing.GroupLayout.DEFAULT_SIZE, 1034, Short.MAX_VALUE)
                .addContainerGap())
            .addGroup(productsPanelLayout.createSequentialGroup()
                .addGap(31, 31, 31)
                .addComponent(tableHeading3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(addProductButton3)
                .addGap(31, 31, 31))
        );
        productsPanelLayout.setVerticalGroup(
            productsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(productsPanelLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(productsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(addProductButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(tableHeading3, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(13, 13, 13)
                .addComponent(scrollPane4, javax.swing.GroupLayout.DEFAULT_SIZE, 539, Short.MAX_VALUE))
        );

        outpVatLabel.setFont(outpVatLabel.getFont().deriveFont(outpVatLabel.getFont().getStyle() | java.awt.Font.BOLD, outpVatLabel.getFont().getSize()+7));
        outpVatLabel.setText("Output VAT");

        outpVatValue.setFont(outpVatValue.getFont().deriveFont(outpVatValue.getFont().getStyle() | java.awt.Font.BOLD, outpVatValue.getFont().getSize()+27));
        outpVatValue.setText("00");

        javax.swing.GroupLayout vatPanelCard1Layout = new javax.swing.GroupLayout(vatPanelCard1);
        vatPanelCard1.setLayout(vatPanelCard1Layout);
        vatPanelCard1Layout.setHorizontalGroup(
            vatPanelCard1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(vatPanelCard1Layout.createSequentialGroup()
                .addContainerGap(29, Short.MAX_VALUE)
                .addGroup(vatPanelCard1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, vatPanelCard1Layout.createSequentialGroup()
                        .addComponent(outpVatLabel)
                        .addGap(27, 27, 27))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, vatPanelCard1Layout.createSequentialGroup()
                        .addComponent(outpVatValue)
                        .addGap(59, 59, 59))))
        );
        vatPanelCard1Layout.setVerticalGroup(
            vatPanelCard1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(vatPanelCard1Layout.createSequentialGroup()
                .addContainerGap(20, Short.MAX_VALUE)
                .addComponent(outpVatLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(outpVatValue, javax.swing.GroupLayout.PREFERRED_SIZE, 54, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(35, 35, 35))
        );

        taxableSalesLabel.setFont(taxableSalesLabel.getFont().deriveFont(taxableSalesLabel.getFont().getStyle() | java.awt.Font.BOLD, taxableSalesLabel.getFont().getSize()+7));
        taxableSalesLabel.setText("Taxable sales");

        jLabel4.setFont(jLabel4.getFont().deriveFont(jLabel4.getFont().getStyle() | java.awt.Font.BOLD, jLabel4.getFont().getSize()+27));
        jLabel4.setText("00");

        javax.swing.GroupLayout vatPanelCard2Layout = new javax.swing.GroupLayout(vatPanelCard2);
        vatPanelCard2.setLayout(vatPanelCard2Layout);
        vatPanelCard2Layout.setHorizontalGroup(
            vatPanelCard2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(vatPanelCard2Layout.createSequentialGroup()
                .addGroup(vatPanelCard2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(vatPanelCard2Layout.createSequentialGroup()
                        .addGap(59, 59, 59)
                        .addComponent(jLabel4))
                    .addGroup(vatPanelCard2Layout.createSequentialGroup()
                        .addGap(22, 22, 22)
                        .addComponent(taxableSalesLabel)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        vatPanelCard2Layout.setVerticalGroup(
            vatPanelCard2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(vatPanelCard2Layout.createSequentialGroup()
                .addContainerGap(17, Short.MAX_VALUE)
                .addComponent(taxableSalesLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(37, 37, 37))
        );

        jLabel5.setFont(jLabel5.getFont().deriveFont(jLabel5.getFont().getStyle() | java.awt.Font.BOLD, jLabel5.getFont().getSize()+7));
        jLabel5.setText("Zero-rated");

        taxableSalesValue.setFont(taxableSalesValue.getFont().deriveFont(taxableSalesValue.getFont().getStyle() | java.awt.Font.BOLD, taxableSalesValue.getFont().getSize()+27));
        taxableSalesValue.setText("00");

        javax.swing.GroupLayout vatPanelCard3Layout = new javax.swing.GroupLayout(vatPanelCard3);
        vatPanelCard3.setLayout(vatPanelCard3Layout);
        vatPanelCard3Layout.setHorizontalGroup(
            vatPanelCard3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(vatPanelCard3Layout.createSequentialGroup()
                .addGroup(vatPanelCard3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(vatPanelCard3Layout.createSequentialGroup()
                        .addGap(28, 28, 28)
                        .addComponent(jLabel5))
                    .addGroup(vatPanelCard3Layout.createSequentialGroup()
                        .addGap(53, 53, 53)
                        .addComponent(taxableSalesValue)))
                .addContainerGap(36, Short.MAX_VALUE))
        );
        vatPanelCard3Layout.setVerticalGroup(
            vatPanelCard3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, vatPanelCard3Layout.createSequentialGroup()
                .addContainerGap(18, Short.MAX_VALUE)
                .addComponent(jLabel5)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(taxableSalesValue, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(36, 36, 36))
        );

        exemptLabel.setFont(exemptLabel.getFont().deriveFont(exemptLabel.getFont().getStyle() | java.awt.Font.BOLD, exemptLabel.getFont().getSize()+7));
        exemptLabel.setText("Exempt");

        exemptValue.setFont(exemptValue.getFont().deriveFont(exemptValue.getFont().getStyle() | java.awt.Font.BOLD, exemptValue.getFont().getSize()+27));
        exemptValue.setText("00");

        javax.swing.GroupLayout vatPanelCard4Layout = new javax.swing.GroupLayout(vatPanelCard4);
        vatPanelCard4.setLayout(vatPanelCard4Layout);
        vatPanelCard4Layout.setHorizontalGroup(
            vatPanelCard4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(vatPanelCard4Layout.createSequentialGroup()
                .addGap(44, 44, 44)
                .addGroup(vatPanelCard4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(exemptLabel)
                    .addComponent(exemptValue))
                .addContainerGap(52, Short.MAX_VALUE))
        );
        vatPanelCard4Layout.setVerticalGroup(
            vatPanelCard4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(vatPanelCard4Layout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(exemptLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(exemptValue, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(36, Short.MAX_VALUE))
        );

        vatReportsTable.setFont(vatReportsTable.getFont());
        vatReportsTable.setForeground(new java.awt.Color(51, 51, 51));
        vatReportsTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Period", "Taxable sales", "Output VAT", "Status"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane2.setViewportView(vatReportsTable);

        exportPDFButton.setFont(exportPDFButton.getFont());
        exportPDFButton.setForeground(new java.awt.Color(255, 255, 255));
        exportPDFButton.setText("Export as PDF");

        vatReturnSummaryheading.setFont(vatReturnSummaryheading.getFont().deriveFont(vatReturnSummaryheading.getFont().getStyle() | java.awt.Font.BOLD, vatReturnSummaryheading.getFont().getSize()+5));
        vatReturnSummaryheading.setText("VAT summary");

        javax.swing.GroupLayout VATreportsPanelLayout = new javax.swing.GroupLayout(VATreportsPanel);
        VATreportsPanel.setLayout(VATreportsPanelLayout);
        VATreportsPanelLayout.setHorizontalGroup(
            VATreportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(VATreportsPanelLayout.createSequentialGroup()
                .addGap(59, 59, 59)
                .addComponent(vatPanelCard1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 102, Short.MAX_VALUE)
                .addComponent(vatPanelCard2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(108, 108, 108)
                .addComponent(vatPanelCard3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(85, 85, 85)
                .addComponent(vatPanelCard4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(43, 43, 43))
            .addGroup(VATreportsPanelLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(jScrollPane2)
                .addContainerGap())
            .addGroup(VATreportsPanelLayout.createSequentialGroup()
                .addGap(45, 45, 45)
                .addComponent(vatReturnSummaryheading)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(exportPDFButton)
                .addGap(15, 15, 15))
        );
        VATreportsPanelLayout.setVerticalGroup(
            VATreportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(VATreportsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(VATreportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(vatPanelCard4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(vatPanelCard1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(vatPanelCard3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(vatPanelCard2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(VATreportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(exportPDFButton, javax.swing.GroupLayout.DEFAULT_SIZE, 42, Short.MAX_VALUE)
                    .addComponent(vatReturnSummaryheading))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 466, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        tableTitle3.setFont(new java.awt.Font("URW Bookman", 1, 25)); // NOI18N
        tableTitle3.setText("URA submission queue");

        queueTable.setFont(queueTable.getFont());
        queueTable.setForeground(new java.awt.Color(51, 51, 51));
        queueTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "Invoice#", "Customer", "Last attempt", "Retries", "Error", "Status"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane3.setViewportView(queueTable);

        retryButton.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        retryButton.setForeground(new java.awt.Color(255, 255, 255));
        retryButton.setText("Retry all failed");

        javax.swing.GroupLayout submitQueuePanelLayout = new javax.swing.GroupLayout(submitQueuePanel);
        submitQueuePanel.setLayout(submitQueuePanelLayout);
        submitQueuePanelLayout.setHorizontalGroup(
            submitQueuePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(submitQueuePanelLayout.createSequentialGroup()
                .addGroup(submitQueuePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, submitQueuePanelLayout.createSequentialGroup()
                        .addGap(41, 41, 41)
                        .addComponent(tableTitle3)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(retryButton))
                    .addGroup(submitQueuePanelLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(jScrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 1028, Short.MAX_VALUE)))
                .addContainerGap())
        );
        submitQueuePanelLayout.setVerticalGroup(
            submitQueuePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(submitQueuePanelLayout.createSequentialGroup()
                .addGap(25, 25, 25)
                .addGroup(submitQueuePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(tableTitle3)
                    .addComponent(retryButton, javax.swing.GroupLayout.PREFERRED_SIZE, 53, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 89, Short.MAX_VALUE)
                .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 431, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        configurationTitle.setFont(configurationTitle.getFont().deriveFont(configurationTitle.getFont().getStyle() | java.awt.Font.BOLD, configurationTitle.getFont().getSize()+17));
        configurationTitle.setText("URA API Configuration");

        clientIDLabel.setFont(clientIDLabel.getFont().deriveFont(clientIDLabel.getFont().getStyle() | java.awt.Font.BOLD, clientIDLabel.getFont().getSize()+7));
        clientIDLabel.setText("Client ID");

        APIEndpointLabel.setFont(APIEndpointLabel.getFont().deriveFont(APIEndpointLabel.getFont().getStyle() | java.awt.Font.BOLD, APIEndpointLabel.getFont().getSize()+7));
        APIEndpointLabel.setText("API Endpoint");

        certificateLabel.setFont(certificateLabel.getFont().deriveFont(certificateLabel.getFont().getStyle() | java.awt.Font.BOLD, certificateLabel.getFont().getSize()+7));
        certificateLabel.setText("Certificate (.p12)");

        invoicePrefixLabel.setFont(invoicePrefixLabel.getFont().deriveFont(invoicePrefixLabel.getFont().getStyle() | java.awt.Font.BOLD, invoicePrefixLabel.getFont().getSize()+7));
        invoicePrefixLabel.setText("Invoice prefix");

        IDField.setFont(IDField.getFont());
        IDField.setForeground(new java.awt.Color(51, 51, 51));
        IDField.addActionListener(this::IDFieldActionPerformed);

        APIEndpointField.setFont(APIEndpointField.getFont());
        APIEndpointField.setForeground(new java.awt.Color(51, 51, 51));

        certificateField.setFont(certificateField.getFont());
        certificateField.setForeground(new java.awt.Color(51, 51, 51));
        certificateField.addActionListener(this::certificateFieldActionPerformed);

        invoicePrefixField.setFont(invoicePrefixField.getFont());
        invoicePrefixField.setForeground(new java.awt.Color(51, 51, 51));
        invoicePrefixField.addActionListener(this::invoicePrefixFieldActionPerformed);

        saveButton.setFont(saveButton.getFont().deriveFont(saveButton.getFont().getStyle() | java.awt.Font.BOLD, saveButton.getFont().getSize()+12));
        saveButton.setText("Save");

        javax.swing.GroupLayout settingsPanelLayout = new javax.swing.GroupLayout(settingsPanel);
        settingsPanel.setLayout(settingsPanelLayout);
        settingsPanelLayout.setHorizontalGroup(
            settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(settingsPanelLayout.createSequentialGroup()
                .addGap(25, 25, 25)
                .addGroup(settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(IDField, javax.swing.GroupLayout.PREFERRED_SIZE, 325, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(clientIDLabel)
                    .addComponent(certificateLabel)
                    .addComponent(certificateField, javax.swing.GroupLayout.PREFERRED_SIZE, 325, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(configurationTitle))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 425, Short.MAX_VALUE)
                .addGroup(settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(invoicePrefixField, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(invoicePrefixLabel)
                    .addComponent(APIEndpointField, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(APIEndpointLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(116, 116, 116))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, settingsPanelLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(saveButton, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(388, 388, 388))
        );
        settingsPanelLayout.setVerticalGroup(
            settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(settingsPanelLayout.createSequentialGroup()
                .addGap(50, 50, 50)
                .addComponent(configurationTitle)
                .addGap(52, 52, 52)
                .addGroup(settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(clientIDLabel)
                    .addComponent(APIEndpointLabel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(IDField, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(APIEndpointField, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(57, 57, 57)
                .addGroup(settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(certificateLabel)
                    .addComponent(invoicePrefixLabel))
                .addGap(10, 10, 10)
                .addGroup(settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(certificateField, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(invoicePrefixField, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 172, Short.MAX_VALUE)
                .addComponent(saveButton, javax.swing.GroupLayout.PREFERRED_SIZE, 58, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(37, 37, 37))
        );

        layeredPane.setLayer(dashboardPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPane.setLayer(invoicePanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPane.setLayer(newInvoicePanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPane.setLayer(customersPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPane.setLayer(productsPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPane.setLayer(VATreportsPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPane.setLayer(submitQueuePanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPane.setLayer(settingsPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);

        javax.swing.GroupLayout layeredPaneLayout = new javax.swing.GroupLayout(layeredPane);
        layeredPane.setLayout(layeredPaneLayout);
        layeredPaneLayout.setHorizontalGroup(
            layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layeredPaneLayout.createSequentialGroup()
                .addGap(21, 21, 21)
                .addComponent(dashboardPanel, javax.swing.GroupLayout.PREFERRED_SIZE, 1024, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(37, Short.MAX_VALUE))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(invoicePanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(newInvoicePanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(customersPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(productsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(VATreportsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(submitQueuePanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(settingsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
        );
        layeredPaneLayout.setVerticalGroup(
            layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layeredPaneLayout.createSequentialGroup()
                .addComponent(dashboardPanel, javax.swing.GroupLayout.DEFAULT_SIZE, 683, Short.MAX_VALUE)
                .addContainerGap())
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(invoicePanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(newInvoicePanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(customersPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layeredPaneLayout.createSequentialGroup()
                    .addComponent(productsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(VATreportsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layeredPaneLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(submitQueuePanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
            .addGroup(layeredPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(settingsPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        mainLabel.setFont(mainLabel.getFont().deriveFont(mainLabel.getFont().getStyle() | java.awt.Font.BOLD, mainLabel.getFont().getSize()+2));
        mainLabel.setText("Main");

        dashBoardButton.setFont(dashBoardButton.getFont().deriveFont(dashBoardButton.getFont().getStyle() | java.awt.Font.BOLD, dashBoardButton.getFont().getSize()+2));
        dashBoardButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/dashboard.png"))); // NOI18N
        dashBoardButton.setText("Dashboard");
        dashBoardButton.addActionListener(this::dashBoardButtonActionPerformed);

        invoiceButton.setFont(invoiceButton.getFont().deriveFont(invoiceButton.getFont().getStyle() | java.awt.Font.BOLD, invoiceButton.getFont().getSize()+2));
        invoiceButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/invoices.png"))); // NOI18N
        invoiceButton.setText("Invoices");
        invoiceButton.addActionListener(this::invoiceButtonActionPerformed);

        newInvoiceButton.setFont(newInvoiceButton.getFont().deriveFont(newInvoiceButton.getFont().getStyle() | java.awt.Font.BOLD, newInvoiceButton.getFont().getSize()+2));
        newInvoiceButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/newInvoice.png"))); // NOI18N
        newInvoiceButton.setText("New invoice");
        newInvoiceButton.addActionListener(this::newInvoiceButtonActionPerformed);

        javax.swing.GroupLayout mainButtonPanelLayout = new javax.swing.GroupLayout(mainButtonPanel);
        mainButtonPanel.setLayout(mainButtonPanelLayout);
        mainButtonPanelLayout.setHorizontalGroup(
            mainButtonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(mainButtonPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(mainButtonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(newInvoiceButton, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, 182, Short.MAX_VALUE)
                    .addComponent(dashBoardButton, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(invoiceButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
            .addGroup(mainButtonPanelLayout.createSequentialGroup()
                .addGap(77, 77, 77)
                .addComponent(mainLabel)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        mainButtonPanelLayout.setVerticalGroup(
            mainButtonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(mainButtonPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(mainLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(dashBoardButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(invoiceButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(newInvoiceButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(18, Short.MAX_VALUE))
        );

        customersButton.setFont(customersButton.getFont().deriveFont(customersButton.getFont().getStyle() | java.awt.Font.BOLD, customersButton.getFont().getSize()+2));
        customersButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/customer.png"))); // NOI18N
        customersButton.setText("Customers");
        customersButton.addActionListener(this::customersButtonActionPerformed);

        productsButton.setFont(productsButton.getFont().deriveFont(productsButton.getFont().getStyle() | java.awt.Font.BOLD, productsButton.getFont().getSize()+2));
        productsButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/products.png"))); // NOI18N
        productsButton.setText("Products");
        productsButton.addActionListener(this::productsButtonActionPerformed);

        dataLabel.setFont(dataLabel.getFont().deriveFont(dataLabel.getFont().getStyle() | java.awt.Font.BOLD, dataLabel.getFont().getSize()+2));
        dataLabel.setText("Data");

        javax.swing.GroupLayout dataButtonPanelLayout = new javax.swing.GroupLayout(dataButtonPanel);
        dataButtonPanel.setLayout(dataButtonPanelLayout);
        dataButtonPanelLayout.setHorizontalGroup(
            dataButtonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(dataButtonPanelLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(dataButtonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(customersButton, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 182, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(productsButton, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 182, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
            .addGroup(dataButtonPanelLayout.createSequentialGroup()
                .addGap(76, 76, 76)
                .addComponent(dataLabel)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        dataButtonPanelLayout.setVerticalGroup(
            dataButtonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(dataButtonPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(dataLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 17, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(customersButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(productsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(8, Short.MAX_VALUE))
        );

        VATbutton.setFont(VATbutton.getFont().deriveFont(VATbutton.getFont().getStyle() | java.awt.Font.BOLD, VATbutton.getFont().getSize()+2));
        VATbutton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/VATreport.png"))); // NOI18N
        VATbutton.setText("VAT reports");
        VATbutton.addActionListener(this::VATbuttonActionPerformed);

        submitButton.setFont(submitButton.getFont().deriveFont(submitButton.getFont().getStyle() | java.awt.Font.BOLD, submitButton.getFont().getSize()+2));
        submitButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/queue.png"))); // NOI18N
        submitButton.setText("Submit queue");
        submitButton.addActionListener(this::submitButtonActionPerformed);

        reportsLabel.setFont(reportsLabel.getFont().deriveFont(reportsLabel.getFont().getStyle() | java.awt.Font.BOLD, reportsLabel.getFont().getSize()+2));
        reportsLabel.setText("Reports");

        javax.swing.GroupLayout reportsButtonPanelLayout = new javax.swing.GroupLayout(reportsButtonPanel);
        reportsButtonPanel.setLayout(reportsButtonPanelLayout);
        reportsButtonPanelLayout.setHorizontalGroup(
            reportsButtonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(reportsButtonPanelLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(reportsButtonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, reportsButtonPanelLayout.createSequentialGroup()
                        .addGroup(reportsButtonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(VATbutton, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 182, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(submitButton, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 182, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, reportsButtonPanelLayout.createSequentialGroup()
                        .addComponent(reportsLabel)
                        .addGap(71, 71, 71))))
        );
        reportsButtonPanelLayout.setVerticalGroup(
            reportsButtonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(reportsButtonPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(reportsLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(VATbutton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(submitButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(12, Short.MAX_VALUE))
        );

        settingsButton.setFont(settingsButton.getFont().deriveFont(settingsButton.getFont().getStyle() | java.awt.Font.BOLD, settingsButton.getFont().getSize()+2));
        settingsButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/settings.png"))); // NOI18N
        settingsButton.setText("Settings");
        settingsButton.addActionListener(this::settingsButtonActionPerformed);

        logoutButton.setFont(logoutButton.getFont().deriveFont(logoutButton.getFont().getStyle() | java.awt.Font.BOLD, logoutButton.getFont().getSize()+2));
        logoutButton.setText("Log out");
        logoutButton.addActionListener(this::logoutButtonActionPerformed);

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(reportsButtonPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(dataButtonPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(mainButtonPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(settingsButton, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(logoutButton, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(1076, Short.MAX_VALUE))
            .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                    .addContainerGap(188, Short.MAX_VALUE)
                    .addComponent(layeredPane, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addContainerGap()))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                .addGap(0, 87, Short.MAX_VALUE)
                .addComponent(mainButtonPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(dataButtonPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(reportsButtonPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(settingsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(logoutButton, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(17, 17, 17))
            .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(jPanel2Layout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(layeredPane)
                    .addContainerGap()))
        );

        closeButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/close.png"))); // NOI18N
        closeButton.addActionListener(this::closeButtonActionPerformed);

        hideButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/hide.png"))); // NOI18N
        hideButton.addActionListener(this::hideButtonActionPerformed);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addComponent(hideButton)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(closeButton)
                        .addGap(13, 13, 13))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(37, 37, 37))))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(hideButton)
                    .addComponent(closeButton))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(34, 34, 34))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void closeButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_closeButtonActionPerformed
        this.dispose();
    }//GEN-LAST:event_closeButtonActionPerformed

    private void hideButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_hideButtonActionPerformed
        this.setExtendedState(JFrame.ICONIFIED);
    }//GEN-LAST:event_hideButtonActionPerformed

    private void newInvoiceActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_newInvoiceActionPerformed
        insertBlankRow(allInvoiceTable);
    }//GEN-LAST:event_newInvoiceActionPerformed

    private void searchBarMousePressed(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_searchBarMousePressed
        searchBar.setText(" ");
    }//GEN-LAST:event_searchBarMousePressed

    private void addLineButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_addLineButtonActionPerformed
        insertBlankRow(invoiceTable2);
        lineItemModel.addRow(new Object[]{
            "",      // Product — user selects from dropdown
            1,       // Quantity default
            0,       // Unit price — fills from product
            "18%",   // VAT % default
            0        // VAT amount — calculated automatically
        });
        recalculateTotals();
    }//GEN-LAST:event_addLineButtonActionPerformed

    private void addCustomerButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_addCustomerButton2ActionPerformed
        insertBlankRow(customerTable);
    }//GEN-LAST:event_addCustomerButton2ActionPerformed

    private void addProductButton3ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_addProductButton3ActionPerformed
        insertBlankRow(productsTable);
    }//GEN-LAST:event_addProductButton3ActionPerformed

    private void IDFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_IDFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_IDFieldActionPerformed

    private void certificateFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_certificateFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_certificateFieldActionPerformed

    private void invoicePrefixFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_invoicePrefixFieldActionPerformed
        //togglePanel();
    }//GEN-LAST:event_invoicePrefixFieldActionPerformed

    private void dashBoardButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_dashBoardButtonActionPerformed
        togglePanel("dashboard");
    }//GEN-LAST:event_dashBoardButtonActionPerformed

    private void invoiceButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_invoiceButtonActionPerformed
        togglePanel("invoice");
    }//GEN-LAST:event_invoiceButtonActionPerformed

    private void newInvoiceButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_newInvoiceButtonActionPerformed
        togglePanel("newinvoice");
    }//GEN-LAST:event_newInvoiceButtonActionPerformed

    private void customersButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_customersButtonActionPerformed
        togglePanel("customers");
    }//GEN-LAST:event_customersButtonActionPerformed

    private void productsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_productsButtonActionPerformed
        togglePanel("products");
    }//GEN-LAST:event_productsButtonActionPerformed

    private void VATbuttonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_VATbuttonActionPerformed
        togglePanel("vatreports");
    }//GEN-LAST:event_VATbuttonActionPerformed

    private void submitButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_submitButtonActionPerformed
        togglePanel("submitqueue");
    }//GEN-LAST:event_submitButtonActionPerformed

    private void settingsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_settingsButtonActionPerformed
        togglePanel("settings");
    }//GEN-LAST:event_settingsButtonActionPerformed

    private void logoutButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logoutButtonActionPerformed
        Login lg = new Login();
        lg.setVisible(true);
        this.dispose();
    }//GEN-LAST:event_logoutButtonActionPerformed

    private void customerBoxActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_customerBoxActionPerformed
        int index = customerBox.getSelectedIndex();

        // Guard — lists not loaded yet or blank item selected
        if (index <= 0
         || customerIds.isEmpty()
         || index >= customerIds.size()) {
            TINfield.setText("");
            currentCustomerId = -1;
            return;
        }

        TINfield.setText(customerTINs.get(index));
        currentCustomerId = customerIds.get(index);
    }//GEN-LAST:event_customerBoxActionPerformed

    
    private void draftButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_draftButtonActionPerformed
        if (!validateInvoice()) return;
           saveInvoice("DRAFT");
    }//GEN-LAST:event_draftButtonActionPerformed

    private void submitButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_submitButton2ActionPerformed
        if (!validateInvoice()) return;
           saveInvoice("SUBMITTED");
    }//GEN-LAST:event_submitButton2ActionPerformed

    // Class-level flag
    private boolean recalculating = false;

    private void recalculateTotals() {
        if (recalculating) return; // prevent re-entry
        recalculating = true;

        BigDecimal subtotal  = BigDecimal.ZERO;
        BigDecimal vatTotal  = BigDecimal.ZERO;

        for (int row = 0; row < lineItemModel.getRowCount(); row++) {

            Object qtyObj   = lineItemModel.getValueAt(row, 1);
            Object priceObj = lineItemModel.getValueAt(row, 2);
            Object vatObj   = lineItemModel.getValueAt(row, 3);

            if (qtyObj == null || priceObj == null
             || qtyObj.toString().isBlank()
             || priceObj.toString().isBlank()) {
                continue;
            }

            try {
                BigDecimal qty   = new BigDecimal(qtyObj.toString().trim());
                BigDecimal price = new BigDecimal(priceObj.toString().trim());

                String vatStr = vatObj != null
                    ? vatObj.toString().replace("%", "").trim() : "18";
                if (vatStr.isBlank()) vatStr = "18";

                BigDecimal vatRate = new BigDecimal(vatStr)
                    .divide(new BigDecimal("100"));

                BigDecimal lineSub = qty.multiply(price)
                    .setScale(0, RoundingMode.HALF_UP);
                BigDecimal lineVAT = lineSub.multiply(vatRate)
                    .setScale(0, RoundingMode.HALF_UP);

                // Safe to write back — recalculating flag stops re-entry
                lineItemModel.setValueAt(lineVAT, row, 4);

                subtotal = subtotal.add(lineSub);
                vatTotal = vatTotal.add(lineVAT);

            } catch (NumberFormatException ignored) {}
        }

        BigDecimal grandTotal = subtotal.add(vatTotal);

        currentSubtotal   = subtotal;
        currentVATTotal   = vatTotal;
        currentGrandTotal = grandTotal;

        // Update the three cards
        subtotalValue.setText(formatUGX(subtotal));
        VATvalue.setText(formatUGX(vatTotal));
        grandTotalValue.setText(formatUGX(grandTotal));

        recalculating = false;
    }
    private void saveInvoice(String status) {

        String insertInvoice = """
            INSERT INTO invoice (
                invoice_number, customer_id, created_by,
                issue_date, due_date, currency, payment_terms,
                subtotal, vat_total, grand_total,
                wht_amount, amount_payable, status
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?)
        """;

        String insertLine = """
            INSERT INTO invoice_line (
                invoice_id, description,
                quantity, unit_price, vat_rate_id,
                line_subtotal, line_vat, line_total, sort_order
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = DatabaseConnections.getConnection()) {
            conn.setAutoCommit(false); // transaction — all or nothing

            // ── Insert invoice header ───────────────────
            PreparedStatement psInvoice = conn.prepareStatement(
                insertInvoice,
                Statement.RETURN_GENERATED_KEYS
            );

            String invoiceNumber = generateInvoiceNumber(conn);

            psInvoice.setString(1, invoiceNumber);
            psInvoice.setInt(2,    currentCustomerId);
            psInvoice.setInt(3,    currentUserId);        // logged in user
            psInvoice.setDate(4,   java.sql.Date.valueOf(LocalDate.now()));
            psInvoice.setDate(5,   null);                 // due date if you have it
            psInvoice.setString(6, "UGX");
            psInvoice.setString(7, "Net 30");
            psInvoice.setBigDecimal(8,  currentSubtotal);
            psInvoice.setBigDecimal(9,  currentVATTotal);
            psInvoice.setBigDecimal(10, currentGrandTotal);
            psInvoice.setBigDecimal(11, currentGrandTotal); // amount payable
            psInvoice.setString(12, status);

            psInvoice.executeUpdate();

            // Get the generated invoice ID
            ResultSet keys = psInvoice.getGeneratedKeys();
            int invoiceId = 0;
            if (keys.next()) invoiceId = keys.getInt(1);

            // ── Insert each line item ───────────────────
            PreparedStatement psLine = conn.prepareStatement(insertLine);

            for (int row = 0; row < lineItemModel.getRowCount(); row++) {
                BigDecimal qty   = new BigDecimal(
                    lineItemModel.getValueAt(row, 1).toString());
                BigDecimal price = new BigDecimal(
                    lineItemModel.getValueAt(row, 2).toString());
                BigDecimal vatAmt = new BigDecimal(
                    lineItemModel.getValueAt(row, 4).toString());
                BigDecimal lineSub = qty.multiply(price)
                    .setScale(0, RoundingMode.HALF_UP);
                BigDecimal lineTotal = lineSub.add(vatAmt);

                psLine.setInt(1,        invoiceId);
                psLine.setString(2,     lineItemModel.getValueAt(row, 0).toString());
                psLine.setBigDecimal(3, qty);
                psLine.setBigDecimal(4, price);
                psLine.setInt(5,        1);  // vat_rate_id — get from product
                psLine.setBigDecimal(6, lineSub);
                psLine.setBigDecimal(7, vatAmt);
                psLine.setBigDecimal(8, lineTotal);
                psLine.setInt(9,        row);

                psLine.addBatch();
            }

            psLine.executeBatch();
            conn.commit(); // save everything

            JOptionPane.showMessageDialog(this,
                "Invoice " + invoiceNumber + " saved successfully.",
                "Success",
                JOptionPane.INFORMATION_MESSAGE
            );

            // Clear the form for next invoice
            clearForm();

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                "Failed to save invoice:\n" + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // Generate next invoice number from DB
    private String generateInvoiceNumber(Connection conn) throws Exception {
        String query = "SELECT COUNT(*) + 1 AS next FROM invoice";
        ResultSet rs = conn.createStatement().executeQuery(query);
        rs.next();
        int next = rs.getInt("next");
        return String.format("INV-%d-%04d",
            LocalDate.now().getYear(), next);
    }

    // Reset form after save
    private void clearForm() {
        customerBox.setSelectedIndex(0);
        TINfield.setText("");
        lineItemModel.setRowCount(0);
        subtotalValue.setText("00");
        VATvalue.setText("00");
        grandTotalValue.setText("00");
        currentCustomerId  = -1;
        currentSubtotal    = BigDecimal.ZERO;
        currentVATTotal    = BigDecimal.ZERO;
        currentGrandTotal  = BigDecimal.ZERO;
    }
    private void togglePanel(String board){
        Map<String, JPanel> panel = new HashMap<> (){{
            put("dashboard",dashboardPanel);
            put("invoice",invoicePanel);
            put("newinvoice",newInvoicePanel);
            put("customers",customersPanel);
            put("products",productsPanel);
            put("vatreports",VATreportsPanel);
            put("submitqueue",submitQueuePanel);
            put("settings",settingsPanel);
        }};
        for (String key : panel.keySet()){
            if(!key.equals(board)){
                panel.get(key).setVisible(false);
            }else{
                panel.get(key).setVisible(true);
            }
        }
    }
    private void updateLabel(JLabel label,int value){
        if ((value>=1000) && (value < 1000000)){
            value /= 1000;
            label.setText(value+"K");
        }else if (value >= 1000000){
            value /= 1000000;
            label.setText(value+"M");
        }else if (value<10){
            label.setText("0"+value);
        }else{
            label.setText(""+value);
        }
    }

    private void insertRow(JTable table, Object... values) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        int columnCount = model.getColumnCount();
        if (values.length != columnCount) {
            throw new IllegalArgumentException(
            "Expected " + columnCount + " value(s) for columns "
            + getColumnNames(table) + " but got " + values.length + ".");
        }
        model.addRow(values);
        highlightRow(table, model.getRowCount() - 1);
    }
 
    /** Inserts a blank row so the user can type values directly into the table cells. */
    private void insertBlankRow(JTable table) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.addRow(new Object[model.getColumnCount()]);
        int modelRow = model.getRowCount() - 1;
        highlightRow(table, modelRow);
        beginEditingFirstCell(table, modelRow);
    }
 
    /** Updates an existing row in place (e.g. after editing a customer or product). */
    private void updateRow(JTable table, int rowIndex, Object... values) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        if (rowIndex < 0 || rowIndex >= model.getRowCount()) {
           throw new IndexOutOfBoundsException("Row " + rowIndex + " does not exist.");
        }
        for (int col = 0; col < values.length && col < model.getColumnCount(); col++) {
           model.setValueAt(values[col], rowIndex, col);
        }
    }
 
    /** Removes whichever row is currently selected in the given table, if any. */
    private void removeSelectedRow(JTable table) {
        int selected = table.getSelectedRow();
        if (selected >= 0) {
           ((DefaultTableModel) table.getModel()).removeRow(selected);
        }
    }
 
    private String getColumnNames(JTable table) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < model.getColumnCount(); i++) {
            sb.append(model.getColumnName(i));
            if (i < model.getColumnCount() - 1) sb.append(", ");
        }
        return sb.append("]").toString();
    }
 
    // ---- Typed, one-per-table convenience wrappers ----
 //these functions will be used with the database to display data retrieved from it
    /** invoiceTable (dashboard) columns: Invoice#, Customer, Date, Amount, Status */
    private void addDashboardInvoiceRow(String invoiceNumber, String customer, String date, String amount, String status) {
       insertRow(invoiceTable, invoiceNumber, customer, date, amount, status);
    }
 
    /** allInvoiceTable (Invoices panel) columns: Invoice#, Customer, TIN, Date, Total(UGX), VAT(UGX) */
    private void addInvoiceRow(String invoiceNumber, String customer, String tin, String date, String totalUGX, String vatUGX) {
       insertRow(allInvoiceTable, invoiceNumber, customer, tin, date, totalUGX, vatUGX);
    }
 
    /** invoiceTable2 (New invoice line items) columns: Product, Quantity, Unit price, VAT %, VAT amount */
    private void addLineItemRow(String product, String quantity, String unitPrice, String vatPercent, String vatAmount) {
       insertRow(invoiceTable2, product, quantity, unitPrice, vatPercent, vatAmount);
    }
 
    /** customerTable columns: Name, TIN, Phone, Email, Invoice# */
    private void addCustomerRow(String name, String tin, String phone, String email, String invoiceNumber) {
       insertRow(customerTable, name, tin, phone, email, invoiceNumber);
    }
 
    /** productsTable columns: Code, Name, Unit price(UGX), VAT category */
    private void addProductRow(String code, String name, String unitPriceUGX, String vatCategory) {
       insertRow(productsTable, code, name, unitPriceUGX, vatCategory);
    }
 
    /** jTable1 (VAT return summary) columns: Period, Taxable sales, Output VAT, Status */
    private void addVATReportRow(String period, String taxableSales, String outputVAT, String status) {
       insertRow(vatReportsTable, period, taxableSales, outputVAT, status);
    }
 
    /** queueTable columns: Invoice#, Customer, Last attempt, Retries, Error, Status */
    private void addQueueRow(String invoiceNumber, String customer, String lastAttempt,
            String retries, String error, String status) {
        insertRow(queueTable, invoiceNumber, customer, lastAttempt, retries, error, status);
    }

    private void setupMonthlyInvoiceChart() {
        jLabel18.setText("Invoices sent per month");
        jLabel19.setText("Last 6 months");
        graphView.removeAll();
        graphView.setOpaque(false);
        graphView.setLayout(new BorderLayout(8, 0));
        graphView.add(jLabel18, BorderLayout.WEST);
        graphView.add(jLabel19, BorderLayout.EAST);
        graphView.setMinimumSize(new Dimension(0, 28));
        graphView.setPreferredSize(new Dimension(0, 28));
        graphView.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        barChartPanel.setLayout(new BorderLayout());
        barChartPanel.setMinimumSize(new Dimension(0, 269));
        barChartPanel.setPreferredSize(new Dimension(0, 269));
        barChartPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 269));
        barChartPanel.setBackground(new Color(0x19231D));

        new SwingWorker<DefaultCategoryDataset, Void>() {
            @Override
            protected DefaultCategoryDataset doInBackground() throws Exception {
                return loadMonthlyInvoiceData();
            }

            @Override
            protected void done() {
                try {
                    showMonthlyInvoiceChart(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showMonthlyChartError("Loading monthly invoice data was interrupted.");
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    logger.log(Level.WARNING, "Could not load monthly invoice totals.", cause);
                    showMonthlyChartError("Could not load monthly invoice totals: "
                            + cause.getMessage());
                }
            }
        }.execute();
    }

    private DefaultCategoryDataset loadMonthlyInvoiceData() throws java.sql.SQLException {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        YearMonth currentMonth = YearMonth.now();
        DateTimeFormatter monthLabelFormat = DateTimeFormatter.ofPattern("MMM");
        for (int offset = 5; offset >= 0; offset--) {
            dataset.addValue(0, "Invoices sent",
                    currentMonth.minusMonths(offset).format(monthLabelFormat));
        }

        LocalDate startDate = currentMonth.minusMonths(5).atDay(1);
        LocalDate endDate = currentMonth.plusMonths(1).atDay(1);
        String query = "SELECT DATE_TRUNC('month', issue_date)::date AS month_start, "
                + "COUNT(*) AS invoice_count FROM invoice "
                + "WHERE status = 'SUBMITTED' AND issue_date >= ? AND issue_date < ? "
                + "GROUP BY DATE_TRUNC('month', issue_date) "
                + "ORDER BY DATE_TRUNC('month', issue_date)";

        try (Connection connection = DatabaseConnections.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setDate(1, java.sql.Date.valueOf(startDate));
            statement.setDate(2, java.sql.Date.valueOf(endDate));
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    YearMonth month = YearMonth.from(
                            results.getDate("month_start").toLocalDate());
                    dataset.addValue(results.getLong("invoice_count"), "Invoices sent",
                            month.format(monthLabelFormat));
                }
            }
        }
        return dataset;
    }

    private void showMonthlyInvoiceChart(CategoryDataset dataset) {
        JFreeChart chart = ChartFactory.createBarChart(
                null, "Month", "Invoices sent", dataset,
                PlotOrientation.VERTICAL, false, true, false);
        Color background = new Color(0x19231D);
        Color foreground = new Color(0xA3B1A8);
        chart.setBackgroundPaint(background);
        chart.setBorderVisible(false);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(background);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(new Color(0x2B3931));
        plot.setRangeGridlineStroke(new BasicStroke(0.7f));
        plot.getDomainAxis().setTickLabelPaint(foreground);
        plot.getDomainAxis().setLabelPaint(foreground);
        plot.getDomainAxis().setAxisLineVisible(false);
        plot.getRangeAxis().setTickLabelPaint(foreground);
        plot.getRangeAxis().setLabelPaint(foreground);
        plot.getRangeAxis().setAxisLineVisible(false);
        ((NumberAxis) plot.getRangeAxis())
                .setStandardTickUnits(NumberAxis.createIntegerTickUnits());

        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, new Color(0x53D69A));
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(0.18);

        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setBackground(background);
        chartPanel.setBorder(null);
        chartPanel.setMouseWheelEnabled(false);
        chartPanel.setPreferredSize(new Dimension(0, 269));
        barChartPanel.removeAll();
        barChartPanel.add(chartPanel, BorderLayout.CENTER);
        barChartPanel.revalidate();
        barChartPanel.repaint();
    }

    private void showMonthlyChartError(String message) {
        JLabel errorLabel = new JLabel(message);
        errorLabel.setForeground(new Color(0xE98B8B));
        errorLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12));
        barChartPanel.removeAll();
        barChartPanel.add(errorLabel, BorderLayout.CENTER);
        barChartPanel.revalidate();
        barChartPanel.repaint();
    }
    /**
     * @param args the command line arguments
     */
    private void highlightRow(JTable table, int modelRow) {
        if (modelRow < 0 || modelRow >= table.getModel().getRowCount()) {
          return;
        }
        int viewRow = table.convertRowIndexToView(modelRow);
        table.setRowSelectionInterval(viewRow, viewRow);
        table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
        flashRow(table, viewRow);
    }
 
/**
 * Briefly flashes a row's background (a couple of pulses) so a newly
 * inserted row catches the eye even before/after selection highlighting
 * fades. Pure Swing, no external libraries.
 */
    private void flashRow(JTable table, int viewRow) {
        if (viewRow < 0) {
           return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        ensureFlashRendererInstalled(table);
        getFlashingRows(table).add(modelRow);
        table.repaint();
 
        javax.swing.Timer timer = new javax.swing.Timer(900, e -> {
           getFlashingRows(table).remove(modelRow);
           table.repaint();
        });
        timer.setRepeats(false);
        timer.start();
    }
    /** Lazily creates and returns the per-table set of currently-flashing model row indices. */
    @SuppressWarnings("unchecked")
    private java.util.Set<Integer> getFlashingRows(JTable table) {
        Object existing = table.getClientProperty("flashingRows");
        if (existing instanceof java.util.Set) {
           return (java.util.Set<Integer>) existing;
        }
        java.util.Set<Integer> flashingRows = new java.util.HashSet<>();
        table.putClientProperty("flashingRows", flashingRows);
        return flashingRows;
    }
 
/**
 * Installs a renderer (once per table) that paints a soft highlight color
 * over any row currently marked as flashing, and otherwise defers to the
 * table's normal rendering (including normal selection highlighting).
 */
    private void ensureFlashRendererInstalled(JTable table) {
        if (Boolean.TRUE.equals(table.getClientProperty("flashRendererInstalled"))) {
          return;
        }
    final Color flashColor = new Color(255, 244, 179); // soft highlight yellow
    javax.swing.table.DefaultTableCellRenderer renderer = new javax.swing.table.DefaultTableCellRenderer() {
    @Override
    public java.awt.Component getTableCellRendererComponent(JTable tbl, Object value,
        boolean isSelected, boolean hasFocus, int row, int column) {
            java.awt.Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
            int modelRow = tbl.convertRowIndexToModel(row);
            if (!isSelected && getFlashingRows(tbl).contains(modelRow)) {
                c.setBackground(flashColor);
            }
            return c;
        }
    };
    table.setDefaultRenderer(Object.class, renderer);
    table.putClientProperty("flashRendererInstalled", Boolean.TRUE);
    }
/**
 * Puts the table into edit mode on the first column of the given row and
 * hands keyboard focus to the editor, so the user can start typing right
 * away instead of having to click into the cell first.
 */
    private void beginEditingFirstCell(JTable table, int modelRow) {
       int viewRow = table.convertRowIndexToView(modelRow);
       javax.swing.SwingUtilities.invokeLater(() -> {
       if (table.editCellAt(viewRow, 0)) {
            java.awt.Component editor = table.getEditorComponent();
            if (editor != null) {
             editor.requestFocusInWindow();
            }
        }
    });
    }
    private int x = 0;
    private int y = 0;
    private void moveWindow(JFrame fram){

        addMouseListener(new MouseAdapter(){
            @Override
            public void mousePressed(MouseEvent me){
                x = me.getX();
                y = me.getY();
            }
        });
        addMouseMotionListener(new MouseMotionAdapter (){
            @Override
            public void mouseDragged(MouseEvent me){
                fram.setLocation(me.getXOnScreen()-x,me.getYOnScreen()-y);
            }
        });
        /*new compliancetool.RoundedPanel(
    new java.awt.Color(0x1A2420),
    new java.awt.Color(0x2A3A32),
    50, 1
)*/
    }
    // Replaces a NetBeans-generated JPanel with a RoundedPanel
    // keeping all its children and layout position intact
    private RoundedPanel swapPanel(JPanel original, Color bg, Color border) {

       // 1. get the parent container and its layout
       Container parent = original.getParent();
       LayoutManager layout = parent.getLayout();

       // 2. create the replacement
       RoundedPanel replacement = new RoundedPanel(bg, border, 12, 1);
       replacement.setLayout(original.getLayout());
       replacement.setPreferredSize(original.getPreferredSize());
       replacement.setMinimumSize(original.getMinimumSize());
       replacement.setMaximumSize(original.getMaximumSize());
       replacement.setBounds(original.getBounds());

        // 3. move all children across
        for (Component child : original.getComponents()) {
           replacement.add(child);
        }

        // 4. figure out the constraint (works for BorderLayout and GridBagLayout)
        Object constraint = null;
        if (layout instanceof BorderLayout bl) {
           constraint = bl.getConstraints(original);
        } else if (layout instanceof GridBagLayout gbl) {
           constraint = gbl.getConstraints(original);
        }

        // 5. swap in the parent
        int index = getComponentIndex(parent, original);
        parent.remove(original);

        if (constraint != null) {
           parent.add(replacement, constraint, index);
        } else {
           parent.add(replacement, index);
        }

        parent.revalidate();
        parent.repaint();

        return replacement;
    }

    // Helper — finds position of a component in its parent
    private int getComponentIndex(Container parent, Component comp) {
        for (int i = 0; i < parent.getComponentCount(); i++) {
            if (parent.getComponent(i) == comp) return i;
        }
        return -1;
    }
    
    // Change state anywhere later
    private void updateCard(int failedCount) {
        if (failedCount == 0) {
           borderFailed.setFillColor(new Color(0x1A2E1C));
           borderFailed.setBorderColor(new Color(0x3A8A42));
           //lblFailed.setForeground(new Color(0x9AB84E));

        } else if (failedCount <= 3) {
           borderFailed.setFillColor(new Color(0x2E2010));
           borderFailed.setBorderColor(new Color(0xC4883A));
           //lblFailed.setForeground(new Color(0xC4883A));

        } else {
           borderFailed.setFillColor(new Color(0x2E1010));
           borderFailed.setBorderColor(new Color(0xAA3A3A));
           //lblFailed.setForeground(new Color(0xCC6666));
        }

        jPanel1.repaint();   // force redraw with new colours
        UIAnimator.pulse(jPanel1);
    }
    /**
     * Get invoice date with optional override
     * @param useToday If true, returns today's date regardless of UI
     */
    private LocalDate getInvoiceDate() {
        return LocalDate.now();
    }
    private void setTodayDate() {
        invoiceDateBox.removeAllItems();
        //invoiceDateBox.addItem("-- Select customer --");
        // Get today's date
        LocalDate today = LocalDate.now();

        // Format it as you want
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM d, yyyy");
        String todayString = today.format(formatter);

        // Set it as the selected item in combo box
        invoiceDateBox.setSelectedItem(todayString);

        // OR if combo box doesn't contain today's date yet:
        if (invoiceDateBox.getSelectedIndex() == -1) {
            invoiceDateBox.addItem(todayString);
            invoiceDateBox.setSelectedItem(todayString);
        }
    }
    private void insertCurrencies() {
        currencyBox.removeAllItems();
        currencyBox.addItem("UGX - Ugandan Shilling");
        currencyBox.addItem("KES - Kenyan Shilling");
        currencyBox.addItem("USD - US Dollar");
        currencyBox.addItem("EUR - Euro");
        currencyBox.addItem("GBP - British Pound");
        currencyBox.addItem("TZS - Tanzanian Shilling");
        currencyBox.addItem("RWF - Rwandan Franc");
        currencyBox.setSelectedIndex(0); // Select first item
    }
    /**
     * Payment options for tax invoicing system
     */
    private void setupPaymentOptions() {
        // === BASIC PAYMENT OPTIONS ===
        String[] paymentOptions = {
            "Cash",
            "Bank Transfer",
            "Mobile Money",
            "Cheque",
            "Credit Card",
            "Debit Card",
            "POS Payment",
            "Online Payment"
        };

        paymentTermsBox.removeAllItems();
        for (String option : paymentOptions) {
            paymentTermsBox.addItem(option);
        }
        paymentTermsBox.setSelectedIndex(0);
    }
    /**
     * Setup payment terms combo box for invoice system
     */
    private void setupPaymentTerms() {
        // Payment terms with descriptions
        String[][] terms = {
            {"Due on Receipt", "Payment expected immediately"},
            {"Net 7", "Payment within 7 days"},
            {"Net 15", "Payment within 15 days"},
            {"Net 30", "Payment within 30 days (Most Common)"},
            {"Net 45", "Payment within 45 days"},
            {"Net 60", "Payment within 60 days"},
            {"Net 90", "Payment within 90 days"},
            {"End of Month (EOM)", "Payment by end of current month"},
            {"EOM + 15", "Payment by 15th of next month"}
        };

        dueDateBox.removeAllItems();
        for (String[] term : terms) {
            dueDateBox.addItem(term[0]); // Display name only
            // Store description as client property
            dueDateBox.putClientProperty("desc_" + term[0], term[1]);
        }

        // Set default to Net 30 (most common)
        dueDateBox.setSelectedItem("Net 30");

        // Add listener
        dueDateBox.addActionListener(e -> onPaymentTermChange());

        // Initial update
        onPaymentTermChange();
    }

    /**
     * Handle payment term change
     */
    private void onPaymentTermChange() {
        String selectedTerm = (String) dueDateBox.getSelectedItem();
        if (selectedTerm == null) return;

        // Get description
        String description = (String) dueDateBox.getClientProperty("desc_" + selectedTerm);
        //termDescriptionLabel.setText(description);

        // Calculate due date
        LocalDate invoiceDate = getInvoiceDate(); // Get from date picker
        LocalDate dueDate = InvoiceDueDateManager.calculateDueDate(invoiceDate, selectedTerm);

        // Update due date display
        dueDateLabel.setText("Due Date: " + dueDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

        // Show status
        String status = InvoiceDueDateManager.getDueDateStatus(dueDate);
        //statusLabel.setText(status);

        // Update status color
        if (InvoiceDueDateManager.isOverdue(dueDate)) {
           // statusLabel.setForeground(Color.RED);
        } else {
            //statusLabel.setForeground(Color.BLACK);
        }

        // Update payment terms display
        //paymentSummaryLabel.setText("Payment Terms: " + selectedTerm);
    }
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTextField APIEndpointField;
    private javax.swing.JLabel APIEndpointLabel;
    private javax.swing.JTextField IDField;
    private javax.swing.JTextField TINfield;
    private javax.swing.JLabel VATLabel;
    private javax.swing.JButton VATbutton;
    private javax.swing.JLabel VATlabel;
    private javax.swing.JPanel VATreportsPanel;
    private javax.swing.JLabel VATstatusLabel;
    private javax.swing.JLabel VATvalue;
    private javax.swing.JButton addCustomerButton2;
    private javax.swing.JButton addLineButton;
    private javax.swing.JButton addProductButton3;
    private javax.swing.JTable allInvoiceTable;
    private javax.swing.JLabel amountLabel;
    private javax.swing.JLabel amountLabel2;
    private javax.swing.JLabel amountLabel3;
    private javax.swing.JPanel barChartPanel;
    private javax.swing.JTextField certificateField;
    private javax.swing.JLabel certificateLabel;
    private javax.swing.JLabel clientIDLabel;
    private javax.swing.JButton closeButton;
    private javax.swing.JLabel comparisonLabel;
    private javax.swing.JLabel configurationTitle;
    private javax.swing.JLabel countLabel;
    private javax.swing.JComboBox<String> currencyBox;
    private javax.swing.JLabel currencyLabel;
    private javax.swing.JComboBox<String> customerBox;
    private javax.swing.JLabel customerLabel;
    private javax.swing.JLabel customerTINlabel;
    private javax.swing.JTable customerTable;
    private javax.swing.JButton customersButton;
    private javax.swing.JPanel customersPanel;
    private javax.swing.JPanel dashBoard;
    private javax.swing.JButton dashBoardButton;
    private javax.swing.JPanel dashboardPanel;
    private javax.swing.JPanel dataButtonPanel;
    private javax.swing.JLabel dataLabel;
    private javax.swing.JButton draftButton;
    private javax.swing.JComboBox<String> dueDateBox;
    private javax.swing.JLabel dueDateLabel;
    private javax.swing.JLabel exemptLabel;
    private javax.swing.JLabel exemptValue;
    private javax.swing.JButton exportButton;
    private javax.swing.JButton exportPDFButton;
    private javax.swing.JLabel grandTotalLabel;
    private javax.swing.JLabel grandTotalValue;
    private javax.swing.JPanel graphView;
    private javax.swing.JButton hideButton;
    private javax.swing.JButton invoiceButton;
    private javax.swing.JComboBox<String> invoiceDateBox;
    private javax.swing.JLabel invoiceDateLabel;
    private javax.swing.JPanel invoicePanel;
    private javax.swing.JTextField invoicePrefixField;
    private javax.swing.JLabel invoicePrefixLabel;
    private javax.swing.JTable invoiceTable;
    private javax.swing.JTable invoiceTable2;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel19;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel10;
    private javax.swing.JPanel jPanel11;
    private javax.swing.JPanel jPanel12;
    private javax.swing.JPanel jPanel14;
    private javax.swing.JPanel jPanel15;
    private javax.swing.JPanel jPanel16;
    private javax.swing.JPanel jPanel17;
    private javax.swing.JPanel jPanel18;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JScrollPane jScrollPane4;
    private javax.swing.JSeparator jSeparator5;
    private javax.swing.JLayeredPane layeredPane;
    private javax.swing.JButton logoutButton;
    private javax.swing.JPanel mainButtonPanel;
    private javax.swing.JLabel mainLabel;
    private javax.swing.JLabel month1;
    private javax.swing.JLabel month2;
    private javax.swing.JLabel month3;
    private javax.swing.JLabel month4;
    private javax.swing.JLabel month5;
    private javax.swing.JLabel month6;
    private javax.swing.JLabel monthLabel;
    private javax.swing.JButton newInvoice;
    private javax.swing.JButton newInvoiceButton;
    private javax.swing.JPanel newInvoicePanel;
    private javax.swing.JLabel outpVatLabel;
    private javax.swing.JLabel outpVatValue;
    private javax.swing.JComboBox<String> paymentTermsBox;
    private javax.swing.JLabel paymentTermsLabel;
    private javax.swing.JLabel pendingLabel;
    private javax.swing.JButton productsButton;
    private javax.swing.JPanel productsPanel;
    private javax.swing.JTable productsTable;
    private javax.swing.JTable queueTable;
    private javax.swing.JLabel rateLabel;
    private javax.swing.JLabel rateLabel2;
    private javax.swing.JPanel reportsButtonPanel;
    private javax.swing.JLabel reportsLabel;
    private javax.swing.JButton retryButton;
    private javax.swing.JButton saveButton;
    private javax.swing.JScrollPane scrollPane;
    private javax.swing.JScrollPane scrollPane2;
    private javax.swing.JScrollPane scrollPane3;
    private javax.swing.JScrollPane scrollPane4;
    private javax.swing.JTextField searchBar;
    private javax.swing.JSeparator separator;
    private javax.swing.JButton settingsButton;
    private javax.swing.JPanel settingsPanel;
    private javax.swing.JComboBox<String> statusComboBox;
    private javax.swing.JLabel submissionStatus;
    private javax.swing.JButton submitButton;
    private javax.swing.JButton submitButton2;
    private javax.swing.JPanel submitQueuePanel;
    private javax.swing.JLabel submittedLabel;
    private javax.swing.JLabel subtotalLabel;
    private javax.swing.JLabel subtotalValue;
    private javax.swing.JLabel tableHeading2;
    private javax.swing.JLabel tableHeading3;
    private javax.swing.JLabel tableHeadingLabel;
    private javax.swing.JLabel tableTitle;
    private javax.swing.JLabel tableTitle3;
    private javax.swing.JLabel taxableSalesLabel;
    private javax.swing.JLabel taxableSalesValue;
    private javax.swing.JLabel timeLabel;
    private javax.swing.JPanel vatPanelCard1;
    private javax.swing.JPanel vatPanelCard2;
    private javax.swing.JPanel vatPanelCard3;
    private javax.swing.JPanel vatPanelCard4;
    private javax.swing.JTable vatReportsTable;
    private javax.swing.JLabel vatReturnSummaryheading;
    private javax.swing.JPanel view6;
    private javax.swing.JLabel warningLabel;
    // End of variables declaration//GEN-END:variables
}
