/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package views;

import java.awt.Image;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.io.File;
import javax.swing.JFrame;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.ImageIcon;
import javax.swing.JPanel;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import simple_pos.AdminDAO;
import simple_pos.AppTheme;
import simple_pos.BusinessSettingsDAO;
import simple_pos.BusinessSettingsDAO.Settings;
import simple_pos.RegisterSessionDAO;
/**
 *
 * @author louis
 */
public class AdminWindow extends javax.swing.JFrame {
    private final AdminDAO adminDAO = new AdminDAO();
    private TableRowSorter<DefaultTableModel> menuItemsSorter;
    private String businessLogoPath;
    private boolean businessLogoChanged;
    private String menuItemImagePath;


    /**
     * Creates new form adminWindow
     */
    public AdminWindow() {
        this.setUndecorated(true);
        setLocation(400,50);
        
        moveWindow(this);
        initComponents();
        AppTheme.styleWindow(this);
        dashPanelGraph.setLayout(new BorderLayout());
        reportsGraph.setLayout(new GridLayout(1, 2, 12, 0));
        wireAdminActions();
        togglePanel("dashboard");
    }

    private void wireAdminActions() {
        addItemButton.addActionListener(evt -> addMenuItem());
        clearItemButton.addActionListener(evt -> {
            newItemNameField.setText("");
            priceField.setText("");
            menuItemImagePath = null;
            menuItemImageLabel.setText("No image selected");
            menuItemImageButton.setIcon(new ImageIcon(getClass().getResource("/pic/up_loadFile.png")));
            newItemNameField.requestFocusInWindow();
        });
        menuItemImageButton.addActionListener(evt -> selectMenuItemImage());
        newItemNameField.setText("");
        priceField.setText("");
        newItemNameField.putClientProperty("JTextField.placeholderText", "Menu item name");
        priceField.putClientProperty("JTextField.placeholderText", "Price");
        menuItemImageLabel.setText("No image selected");
        searchItemsField.putClientProperty("JTextField.placeholderText", "Search menu items");
        newCategoryField.setText("");
        newCategoryField.putClientProperty("JTextField.placeholderText", "Category name");
        businessNameLabel.putClientProperty("JTextField.placeholderText", "Business name");
        tinField.putClientProperty("JTextField.placeholderText", "Tax identification number (optional)");
        vatRareField.putClientProperty("JTextField.placeholderText", "VAT rate (%)");
        cashInDrawerField.setText("");
        cashInDrawerField.putClientProperty("JTextField.placeholderText", "Counted cash");
        removeMenuItemButton.addActionListener(evt -> toggleSelectedMenuItemAvailability());
        deleteCategoryButton.addActionListener(evt -> deleteSelectedCategory());
        toggleStaffButton.addActionListener(evt -> toggleSelectedStaffStatus());
        saveSettingsButton.addActionListener(evt -> saveSettings());
        closeRegisterButton.addActionListener(evt -> closeSelectedRegister());
        exportCSVButton.addActionListener(evt -> exportOrders());
        reviewQueueButton.addActionListener(evt -> togglePanel("EFRISQueue"));
        retryEfrisButton.setEnabled(false);
        retryEfrisButton.setText("Retry unavailable");
        retryEfrisButton.setToolTipText("EFRIS submission retry is not implemented yet.");
        closeRegisterButton.setEnabled(false);
        registerTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        registerTable.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                updateSelectedRegister();
            }
        });
        jComboBox2.setModel(new javax.swing.DefaultComboBoxModel<>(
                new String[] {"Today", "This week", "This month", "All time"}));
        jComboBox2.addActionListener(evt -> loadReports());
        searchItemsField.setText("");
        searchItemsField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                filterMenuItems();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                filterMenuItems();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                filterMenuItems();
            }
        });
        menuItemsTable.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                updateSelectedMenuItem();
            }
        });
        categoryTable.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                updateSelectedCategory();
            }
        });
        staffTable.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                updateSelectedStaff();
            }
        });
        removeMenuItemButton.setEnabled(false);
        deleteCategoryButton.setEnabled(false);
        toggleStaffButton.setEnabled(false);
    }

    private void refreshData(String panelName) {
        try {
            switch (panelName) {
                case "dashboard" -> loadDashboard();
                case "menuitems" -> loadMenuItems();
                case "categories" -> loadCategories();
                case "orders" -> loadOrders();
                case "registers" -> loadRegisters();
                case "staff" -> loadStaff();
                case "EFRISQueue" -> loadEfrisQueue();
                case "reports" -> loadReports();
                case "settings" -> loadSettings();
                default -> {
                    return;
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load admin data from the database:\n"
                    + ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadDashboard() throws SQLException {
        Object[] metrics = adminDAO.findTodayMetrics();
        salesValueLabel.setText(formatAmount((BigDecimal) metrics[0]));
        ordersValueLabel.setText(String.valueOf(metrics[1]));
        avgOrderValueLabel.setText(formatAmount((BigDecimal) metrics[2]));
        efrisValueLabel.setText(String.valueOf(metrics[3]));
        ordersWaitingLabel.setText(metrics[3] + " orders waiting on URA");
        LocalDate today = LocalDate.now();
        Timestamp from = Timestamp.valueOf(today.minusDays(6).atStartOfDay());
        Timestamp to = Timestamp.valueOf(today.plusDays(1).atStartOfDay());
        List<Object[]> trend = adminDAO.findSalesTrend(from, to, "day");
        showDashboardSalesChart(trend, today);
    }

    private void showDashboardSalesChart(List<Object[]> rows, LocalDate today) {
        Map<LocalDate, BigDecimal> salesByDay = new HashMap<>();
        for (Object[] row : rows) {
            LocalDate day = ((Timestamp) row[0]).toLocalDateTime().toLocalDate();
            salesByDay.put(day, (BigDecimal) row[1]);
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        DateTimeFormatter labelFormat = DateTimeFormatter.ofPattern("EEE d");
        for (int daysAgo = 6; daysAgo >= 0; daysAgo--) {
            LocalDate day = today.minusDays(daysAgo);
            dataset.addValue(salesByDay.getOrDefault(day, BigDecimal.ZERO),
                    "Sales", day.format(labelFormat));
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "Sales - last 7 days", "Date", "Sales (UGX)",
                dataset, PlotOrientation.VERTICAL, false, true, false);
        configureAnalyticsChart(chart);
        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(800, 320));
        chartPanel.setBorder(null);
        chartPanel.setBackground(new Color(0x122018));
        dashPanelGraph.removeAll();
        dashPanelGraph.add(chartPanel, BorderLayout.CENTER);
        dashPanelGraph.revalidate();
        dashPanelGraph.repaint();
    }

    private void showReportCharts(List<Object[]> trendRows, List<Object[]> topItems, String bucket) {
        DefaultCategoryDataset trendDataset = new DefaultCategoryDataset();
        DateTimeFormatter labelFormat = switch (bucket) {
            case "hour" -> DateTimeFormatter.ofPattern("h a");
            case "day" -> DateTimeFormatter.ofPattern("MMM d");
            case "month" -> DateTimeFormatter.ofPattern("MMM yyyy");
            default -> throw new IllegalArgumentException("Unsupported report bucket: " + bucket);
        };
        for (Object[] row : trendRows) {
            LocalDateTime period = ((Timestamp) row[0]).toLocalDateTime();
            trendDataset.addValue((BigDecimal) row[1], "Sales", period.format(labelFormat));
        }

        DefaultCategoryDataset itemDataset = new DefaultCategoryDataset();
        for (Object[] row : topItems) {
            itemDataset.addValue((Long) row[1], "Quantity sold", (String) row[0]);
        }

        JFreeChart trendChart = ChartFactory.createBarChart(
                "Sales over time", "Period", "Sales (UGX)",
                trendDataset, PlotOrientation.VERTICAL, false, true, false);
        JFreeChart itemsChart = ChartFactory.createBarChart(
                "Top 10 items", "Quantity sold", "Menu item",
                itemDataset, PlotOrientation.HORIZONTAL, false, true, false);
        configureAnalyticsChart(trendChart);
        configureAnalyticsChart(itemsChart);

        reportsGraph.removeAll();
        reportsGraph.add(createAnalyticsChartPanel(trendChart));
        reportsGraph.add(createAnalyticsChartPanel(itemsChart));
        reportsGraph.revalidate();
        reportsGraph.repaint();
    }

    private ChartPanel createAnalyticsChartPanel(JFreeChart chart) {
        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(390, 270));
        chartPanel.setBorder(null);
        chartPanel.setBackground(new Color(0x122018));
        chartPanel.setMouseWheelEnabled(true);
        return chartPanel;
    }

    private void configureAnalyticsChart(JFreeChart chart) {
        Color panelColor = new Color(0x122018);
        Color plotColor = new Color(0x1B2A22);
        chart.setBackgroundPaint(panelColor);
        if (chart.getTitle() != null) {
            chart.getTitle().setPaint(Color.WHITE);
        }
        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(plotColor);
        plot.setOutlinePaint(new Color(0x2A3A32));
        plot.setRangeGridlinePaint(new Color(0x425349));
        plot.getDomainAxis().setLabelPaint(Color.WHITE);
        plot.getDomainAxis().setTickLabelPaint(Color.WHITE);
        plot.getRangeAxis().setLabelPaint(Color.WHITE);
        plot.getRangeAxis().setTickLabelPaint(Color.WHITE);
        if (plot.getRangeAxis() instanceof NumberAxis numberAxis) {
            numberAxis.setNumberFormatOverride(new DecimalFormat("#,##0.##"));
        }
        if (plot.getRenderer() instanceof BarRenderer renderer) {
            renderer.setSeriesPaint(0, new Color(0x4DC98A));
        }
    }

    private void loadMenuItems() throws SQLException {
        setTableData(menuItemsTable, new String[] {"Item", "Category", "Price", "Status", "ID"},
                adminDAO.findMenuItems());
        hideModelColumn(menuItemsTable, 4);
        @SuppressWarnings("unchecked")
        DefaultTableModel model = (DefaultTableModel) menuItemsTable.getModel();
        menuItemsSorter = new TableRowSorter<>(model);
        menuItemsTable.setRowSorter(menuItemsSorter);
        menuItemsTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        filterMenuItems();
        updateSelectedMenuItem();
        List<String> categories = adminDAO.findCategoryNames();
        categoryComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(categories.toArray(String[]::new)));
    }

    private void loadCategories() throws SQLException {
        setTableData(categoryTable, new String[] {"Category", "Items", "ID"}, adminDAO.findCategories());
        hideModelColumn(categoryTable, 2);
        categoryTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        updateSelectedCategory();
        List<String> categories = adminDAO.findCategoryNames();
        categoryComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(categories.toArray(String[]::new)));
    }

    private void loadOrders() throws SQLException {
        setTableData(ordersTable, new String[] {"#", "Time", "Total", "Payment", "Type", "Status", "EFRIS"},
                adminDAO.findOrders());
    }

    private void loadRegisters() throws SQLException {
        setTableData(registerTable,
                new String[] {"ID", "Cashier", "Terminal", "Opened", "Starting cash",
                    "Expected cash", "Status", "Counted cash"},
                adminDAO.findRegisters());
        updateSelectedRegister();
    }

    private void loadStaff() throws SQLException {
        setTableData(staffTable, new String[] {"Name", "Username", "Role", "Status", "ID"},
                adminDAO.findStaff());
        hideModelColumn(staffTable, 4);
        staffTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        updateSelectedStaff();
    }

    private void loadEfrisQueue() throws SQLException {
        setTableData(efrisQueueTable, new String[] {"Order", "Total", "Status", "FDN"},
                adminDAO.findEfrisQueue());
    }

    private void loadReports() {
        try {
            Timestamp from = null;
            Timestamp to = Timestamp.valueOf(LocalDateTime.now());
            LocalDate today = LocalDate.now();
            String period = String.valueOf(jComboBox2.getSelectedItem());
            switch (period) {
                case "Today" -> from = Timestamp.valueOf(today.atStartOfDay());
                case "This week" -> from = Timestamp.valueOf(today.with(
                        TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay());
                case "This month" -> from = Timestamp.valueOf(today.withDayOfMonth(1).atStartOfDay());
                case "All time" -> {
                    from = null;
                    to = null;
                }
                default -> throw new IllegalStateException("Unknown report period: " + period);
            }
            Object[] metrics = adminDAO.findReportMetrics(from, to);
            salesrValue.setText(formatAmount((BigDecimal) metrics[0]));
            ordersrValue.setText(String.valueOf(metrics[1]));
            vatrValue.setText(formatAmount((BigDecimal) metrics[2]));
            String bucket = switch (period) {
                case "Today" -> "hour";
                case "This week", "This month" -> "day";
                case "All time" -> "month";
                default -> throw new IllegalStateException("Unknown report period: " + period);
            };
            showReportCharts(adminDAO.findSalesTrend(from, to, bucket),
                    adminDAO.findTopSellingItems(from, to), bucket);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load report data from the database:\n"
                    + ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadSettings() throws SQLException {
        Settings settings = new BusinessSettingsDAO().find();
        if (settings == null) {
            businessNameLabel.setText("");
            tinField.setText("");
            vatRareField.setText("18.00");
            businessLogoPath = null;
            businessLogoChanged = false;
            businessLogoLabel.setText("Business logo");
            openFIleSystemButton.setIcon(new ImageIcon(getClass().getResource("/pic/up_loadFile.png")));
            return;
        }
        businessNameLabel.setText(settings.getName());
        tinField.setText(settings.getTin() == null ? "" : settings.getTin());
        vatRareField.setText(settings.getVatRate().toPlainString());
        businessLogoPath = settings.getLogoPath();
        businessLogoChanged = false;
        if (businessLogoPath != null && !businessLogoPath.isBlank() && new File(businessLogoPath).isFile()) {
            ImageIcon icon = new ImageIcon(businessLogoPath);
            openFIleSystemButton.setIcon(new ImageIcon(icon.getImage()
                    .getScaledInstance(150, 150, Image.SCALE_SMOOTH)));
            businessLogoLabel.setText(new File(businessLogoPath).getName());
        } else {
            businessLogoLabel.setText("Business logo");
            openFIleSystemButton.setIcon(new ImageIcon(getClass().getResource("/pic/up_loadFile.png")));
        }
    }

    private void addMenuItem() {
        String name = newItemNameField.getText().trim();
        String category = (String) categoryComboBox.getSelectedItem();
        if (name.isEmpty() || category == null) {
            JOptionPane.showMessageDialog(this, "Enter an item name and create/select a category.",
                    "Menu item required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (menuItemImagePath == null || menuItemImagePath.isBlank()) {
            JOptionPane.showMessageDialog(this, "Select an image for the menu item before adding it.",
                    "Menu item image required", JOptionPane.WARNING_MESSAGE);
            menuItemImageButton.requestFocusInWindow();
            return;
        }

        BigDecimal price;
        try {
            price = new BigDecimal(priceField.getText().trim());
            if (price.signum() < 0) {
                throw new NumberFormatException("Price cannot be negative.");
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid non-negative item price.",
                    "Invalid price", JOptionPane.WARNING_MESSAGE);
            priceField.requestFocusInWindow();
            return;
        }

        try {
            adminDAO.addMenuItem(name, category, price, menuItemImagePath);
            newItemNameField.setText("");
            priceField.setText("");
            menuItemImagePath = null;
            menuItemImageLabel.setText("No image selected");
            menuItemImageButton.setIcon(new ImageIcon(getClass().getResource("/pic/up_loadFile.png")));
            loadMenuItems();
        } catch (SQLException ex) {
            showDatabaseError("Could not add the menu item", ex);
        }
    }

    private void selectMenuItemImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select menu item image");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Image files", "jpg", "jpeg", "png"));

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File selectedFile = chooser.getSelectedFile();
        Path destinationDirectory = Path.of(System.getProperty("user.home"), ".pos_system", "images");
        Path destination = destinationDirectory.resolve(selectedFile.getName());
        try {
            Files.createDirectories(destinationDirectory);
            if (!selectedFile.toPath().toAbsolutePath().normalize()
                    .equals(destination.toAbsolutePath().normalize())) {
                Files.copy(selectedFile.toPath(), destination,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not save the selected menu item image:\n" + ex.getMessage(),
                    "Image upload error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        ImageIcon icon = new ImageIcon(destination.toAbsolutePath().toString());
        menuItemImageButton.setIcon(new ImageIcon(icon.getImage()
                .getScaledInstance(64, 64, Image.SCALE_SMOOTH)));
        menuItemImageLabel.setText(selectedFile.getName());
        menuItemImagePath = destination.toAbsolutePath().toString();
    }

    private void saveSettings() {
        String name = businessNameLabel.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Business name is required.",
                    "Invalid settings", JOptionPane.WARNING_MESSAGE);
            businessNameLabel.requestFocusInWindow();
            return;
        }

        BigDecimal vatRate;
        try {
            vatRate = new BigDecimal(vatRareField.getText().trim());
            if (vatRate.signum() < 0 || vatRate.compareTo(new BigDecimal("100")) > 0) {
                throw new NumberFormatException("VAT rate must be between 0 and 100.");
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a VAT rate between 0 and 100.",
                    "Invalid VAT rate", JOptionPane.WARNING_MESSAGE);
            vatRareField.requestFocusInWindow();
            return;
        }

        try {
            String tin = tinField.getText().trim();
            new BusinessSettingsDAO().saveAdminSettings(
                    name, tin.isEmpty() ? null : tin, vatRate, businessLogoPath, businessLogoChanged);
            businessLogoChanged = false;
            JOptionPane.showMessageDialog(this, "Business settings saved.",
                    "Settings", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            showDatabaseError("Could not save business settings", ex);
        }
    }

    private void closeSelectedRegister() {
        int selectedRow = registerTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Select an open register session first.",
                    "No register selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int row = registerTable.convertRowIndexToModel(selectedRow);
        if (!"OPEN".equals(registerTable.getModel().getValueAt(row, 6))) {
            JOptionPane.showMessageDialog(this, "The selected register session is already closed.",
                    "Register closed", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal countedCash;
        try {
            countedCash = new BigDecimal(cashInDrawerField.getText().trim().replace(",", ""));
            if (countedCash.signum() < 0) {
                throw new NumberFormatException("Counted cash cannot be negative.");
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid non-negative counted cash amount.",
                    "Invalid cash count", JOptionPane.WARNING_MESSAGE);
            cashInDrawerField.requestFocusInWindow();
            return;
        }

        int sessionId = ((Number) registerTable.getModel().getValueAt(row, 0)).intValue();
        try {
            if (!new RegisterSessionDAO().close(sessionId, countedCash)) {
                JOptionPane.showMessageDialog(this, "The register session has already been closed.",
                        "Register closed", JOptionPane.WARNING_MESSAGE);
            }
            loadRegisters();
        } catch (SQLException ex) {
            showDatabaseError("Could not close the register", ex);
        }
    }

    private void updateSelectedRegister() {
        int selectedRow = registerTable.getSelectedRow();
        boolean open = false;
        if (selectedRow >= 0 && registerTable.getColumnCount() > 6) {
            int row = registerTable.convertRowIndexToModel(selectedRow);
            open = "OPEN".equals(registerTable.getModel().getValueAt(row, 6));
            expectedCashLabel.setText("Expected cash in drawer: UGX "
                    + registerTable.getModel().getValueAt(row, 5));
            cashInDrawerField.setText("");
        } else {
            expectedCashLabel.setText("Expected cash in drawer:");
        }
        closeRegisterButton.setEnabled(open);
        if (!open) {
            cashInDrawerField.setText("");
        }
    }

    private void exportOrders() {
        try {
            loadOrders();
        } catch (SQLException ex) {
            showDatabaseError("Could not load orders for export", ex);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export orders");
        chooser.setSelectedFile(new File("orders.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        DefaultTableModel model = (DefaultTableModel) ordersTable.getModel();
        List<String> lines = new ArrayList<>();
        List<String> headers = new ArrayList<>();
        for (int column = 0; column < model.getColumnCount(); column++) {
            headers.add(csvValue(model.getColumnName(column)));
        }
        lines.add(String.join(",", headers));
        for (int row = 0; row < model.getRowCount(); row++) {
            List<String> values = new ArrayList<>();
            for (int column = 0; column < model.getColumnCount(); column++) {
                values.add(csvValue(model.getValueAt(row, column)));
            }
            lines.add(String.join(",", values));
        }
        try {
            Files.write(chooser.getSelectedFile().toPath(), lines, StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this, "Orders exported.",
                    "Export complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not export orders:\n" + ex.getMessage(),
                    "Export error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String csvValue(Object value) {
        String text = value == null ? "" : value.toString();
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private void filterMenuItems() {
        if (menuItemsSorter != null) {
            String text = searchItemsField.getText().trim();
            menuItemsSorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter(
                    "(?i)" + java.util.regex.Pattern.quote(text), 0, 1, 2, 3));
        }
    }

    private void hideModelColumn(javax.swing.JTable table, int modelColumn) {
        for (int viewColumn = 0; viewColumn < table.getColumnModel().getColumnCount(); viewColumn++) {
            if (table.getColumnModel().getColumn(viewColumn).getModelIndex() == modelColumn) {
                table.removeColumn(table.getColumnModel().getColumn(viewColumn));
                return;
            }
        }
    }

    private int selectedModelRow(javax.swing.JTable table) {
        int selectedRow = table.getSelectedRow();
        return selectedRow < 0 ? -1 : table.convertRowIndexToModel(selectedRow);
    }

    private int selectedRowId(javax.swing.JTable table) {
        int modelRow = selectedModelRow(table);
        if (modelRow < 0) {
            return -1;
        }
        int idColumn = table.getModel().getColumnCount() - 1;
        return ((Number) table.getModel().getValueAt(modelRow, idColumn)).intValue();
    }

    private void updateSelectedMenuItem() {
        int row = selectedModelRow(menuItemsTable);
        if (row < 0) {
            removeMenuItemButton.setEnabled(false);
            removeMenuItemButton.setText("Remove item");
            return;
        }
        boolean available = "Available".equals(menuItemsTable.getModel().getValueAt(row, 3));
        removeMenuItemButton.setEnabled(true);
        removeMenuItemButton.setText(available ? "Remove item" : "Restore item");
    }

    private void toggleSelectedMenuItemAvailability() {
        int row = selectedModelRow(menuItemsTable);
        if (row < 0) {
            updateSelectedMenuItem();
            return;
        }
        boolean available = "Available".equals(menuItemsTable.getModel().getValueAt(row, 3));
        String action = available ? "remove this menu item from sale" : "restore this menu item for sale";
        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to " + action + "?\nPast orders and reports will be preserved.",
                "Confirm menu item change", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            adminDAO.setMenuItemAvailable(selectedRowId(menuItemsTable), !available);
            loadMenuItems();
        } catch (SQLException ex) {
            showDatabaseError("Could not update the menu item", ex);
        }
    }

    private void updateSelectedCategory() {
        deleteCategoryButton.setEnabled(selectedModelRow(categoryTable) >= 0);
    }

    private void deleteSelectedCategory() {
        int row = selectedModelRow(categoryTable);
        if (row < 0) {
            updateSelectedCategory();
            return;
        }
        int itemCount = ((Number) categoryTable.getModel().getValueAt(row, 1)).intValue();
        if (itemCount > 0) {
            JOptionPane.showMessageDialog(this,
                    "This category still contains " + itemCount
                            + " menu item(s). Remove or move those items before deleting the category.",
                    "Category is in use", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete the selected empty category?", "Confirm category deletion",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (!adminDAO.deleteCategoryIfEmpty(selectedRowId(categoryTable))) {
                JOptionPane.showMessageDialog(this,
                        "The category is no longer empty and was not deleted.",
                        "Category is in use", JOptionPane.WARNING_MESSAGE);
            }
            loadCategories();
            loadMenuItems();
        } catch (SQLException ex) {
            showDatabaseError("Could not delete the category", ex);
        }
    }

    private void updateSelectedStaff() {
        int row = selectedModelRow(staffTable);
        if (row < 0) {
            toggleStaffButton.setEnabled(false);
            toggleStaffButton.setText("Deactivate staff");
            return;
        }
        boolean active = "Active".equals(staffTable.getModel().getValueAt(row, 3));
        toggleStaffButton.setEnabled(true);
        toggleStaffButton.setText(active ? "Deactivate staff" : "Reactivate staff");
    }

    private void toggleSelectedStaffStatus() {
        int row = selectedModelRow(staffTable);
        if (row < 0) {
            updateSelectedStaff();
            return;
        }
        boolean active = "Active".equals(staffTable.getModel().getValueAt(row, 3));
        String action = active ? "deactivate this staff member" : "reactivate this staff member";
        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to " + action + "?\nHistorical register and sales records will be preserved.",
                "Confirm staff status change", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            adminDAO.setStaffActive(selectedRowId(staffTable), !active);
            loadStaff();
        } catch (SQLException ex) {
            showDatabaseError("Could not update the staff member", ex);
        }
    }

    private void setTableData(javax.swing.JTable table, String[] columns, List<Object[]> rows) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Object[] row : rows) {
            model.addRow(row);
        }
        table.setModel(model);
    }

    private String formatAmount(BigDecimal amount) {
        return new DecimalFormat("#,##0.##").format(amount);
    }

    private void showDatabaseError(String action, SQLException ex) {
        JOptionPane.showMessageDialog(this, action + ":\n" + ex.getMessage(),
                "Database error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        panel = new javax.swing.JPanel();
        hideButton = new javax.swing.JButton();
        closeButton = new javax.swing.JButton();
        logOutButton = new javax.swing.JButton();
        panel1 = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        title = new javax.swing.JLabel();
        dashBoardButton = new javax.swing.JButton();
        menuItemsButton = new javax.swing.JButton();
        categoriesButton = new javax.swing.JButton();
        ordersButton = new javax.swing.JButton();
        registersButton = new javax.swing.JButton();
        staffButton = new javax.swing.JButton();
        EFRISQueueButton = new javax.swing.JButton();
        reportsButton = new javax.swing.JButton();
        settingsButton = new javax.swing.JButton();
        layeredPanel = new javax.swing.JLayeredPane();
        dashPanel = new javax.swing.JPanel();
        cardsPanel = new javax.swing.JPanel();
        salesPanel = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        salesLabel = new javax.swing.JLabel();
        salesValueLabel = new javax.swing.JLabel();
        avgOrderPanel = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        avgOrderLabel = new javax.swing.JLabel();
        avgOrderValueLabel = new javax.swing.JLabel();
        orderPanel = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        ordersLabel = new javax.swing.JLabel();
        ordersValueLabel = new javax.swing.JLabel();
        efrisPanel = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        efrisLabel = new javax.swing.JLabel();
        efrisValueLabel = new javax.swing.JLabel();
        dashPanelGraph = new javax.swing.JPanel();
        bottomPanel = new javax.swing.JPanel();
        reviewQueueButton = new javax.swing.JButton();
        ordersWaitingLabel = new javax.swing.JLabel();
        headingLabel = new javax.swing.JLabel();
        menuItemsPanel = new javax.swing.JPanel();
        searchItemsField = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        menuItemsTable = new javax.swing.JTable();
        categoryComboBox = new javax.swing.JComboBox<>();
        newItemNameField = new javax.swing.JTextField();
        priceField = new javax.swing.JTextField();
        menuItemImageButton = new javax.swing.JButton();
        menuItemImageLabel = new javax.swing.JLabel();
        clearItemButton = new javax.swing.JButton();
        addItemButton = new javax.swing.JButton();
        removeMenuItemButton = new javax.swing.JButton();
        categoriesPanel = new javax.swing.JPanel();
        jScrollPane2 = new javax.swing.JScrollPane();
        categoryTable = new javax.swing.JTable();
        newCategoryField = new javax.swing.JTextField();
        addCategoryButton = new javax.swing.JButton();
        headingLabel2 = new javax.swing.JLabel();
        ordersPanel = new javax.swing.JPanel();
        headingLabel3 = new javax.swing.JLabel();
        jScrollPane3 = new javax.swing.JScrollPane();
        ordersTable = new javax.swing.JTable();
        registersPanel = new javax.swing.JPanel();
        headingLabel4 = new javax.swing.JLabel();
        jScrollPane4 = new javax.swing.JScrollPane();
        registerTable = new javax.swing.JTable();
        bottomPanel2 = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        expectedCashLabel = new javax.swing.JLabel();
        closeRegisterButton = new javax.swing.JButton();
        cashInDrawerField = new javax.swing.JTextField();
        staffPanel = new javax.swing.JPanel();
        headingLabel5 = new javax.swing.JLabel();
        jScrollPane5 = new javax.swing.JScrollPane();
        staffTable = new javax.swing.JTable();
        EFRISQueuePanel = new javax.swing.JPanel();
        headingLabel6 = new javax.swing.JLabel();
        retryEfrisButton = new javax.swing.JButton();
        jScrollPane6 = new javax.swing.JScrollPane();
        efrisQueueTable = new javax.swing.JTable();
        reportsPanel = new javax.swing.JPanel();
        headingLabel7 = new javax.swing.JLabel();
        jComboBox2 = new javax.swing.JComboBox<>();
        exportCSVButton = new javax.swing.JButton();
        reportsGraph = new javax.swing.JPanel();
        cardsPanel2 = new javax.swing.JPanel();
        salesReportsPanel = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        salesrLabel = new javax.swing.JLabel();
        salesrValue = new javax.swing.JLabel();
        ordersReportsPanel = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        ordersrLabel = new javax.swing.JLabel();
        ordersrValue = new javax.swing.JLabel();
        vatPanel = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        vatrLabel = new javax.swing.JLabel();
        vatrValue = new javax.swing.JLabel();
        settingsPanel = new javax.swing.JPanel();
        headingLabel8 = new javax.swing.JLabel();
        jLabel23 = new javax.swing.JLabel();
        tinLabel = new javax.swing.JLabel();
        vatLabel = new javax.swing.JLabel();
        saveSettingsButton = new javax.swing.JButton();
        businessNameLabel = new javax.swing.JTextField();
        tinField = new javax.swing.JTextField();
        vatRareField = new javax.swing.JTextField();
        businessLogoLabel = new javax.swing.JLabel();
        openFIleSystemButton = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        hideButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/pic/hide.png"))); // NOI18N
        hideButton.addActionListener(this::hideButtonActionPerformed);

        closeButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/pic/close.png"))); // NOI18N
        closeButton.addActionListener(this::closeButtonActionPerformed);

        logOutButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        logOutButton.setText("log out");
        logOutButton.addActionListener(this::logOutButtonActionPerformed);

        title.setFont(new java.awt.Font("Inter", 1, 24)); // NOI18N
        title.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        title.setText("Admin Board");

        dashBoardButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        dashBoardButton.setText("Dashboard");
        dashBoardButton.addActionListener(this::dashBoardButtonActionPerformed);

        menuItemsButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        menuItemsButton.setText("Menu items");
        menuItemsButton.addActionListener(this::menuItemsButtonActionPerformed);

        categoriesButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        categoriesButton.setText("Categories");
        categoriesButton.addActionListener(this::categoriesButtonActionPerformed);

        ordersButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        ordersButton.setText("Orders");
        ordersButton.addActionListener(this::ordersButtonActionPerformed);

        registersButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        registersButton.setText("Registers");
        registersButton.addActionListener(this::registersButtonActionPerformed);

        staffButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        staffButton.setText("Staff");
        staffButton.addActionListener(this::staffButtonActionPerformed);

        EFRISQueueButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        EFRISQueueButton.setText("EFRIS queue");
        EFRISQueueButton.addActionListener(this::EFRISQueueButtonActionPerformed);

        reportsButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        reportsButton.setText("Reports");
        reportsButton.setToolTipText("");
        reportsButton.addActionListener(this::reportsButtonActionPerformed);

        settingsButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        settingsButton.setText("Settings");
        settingsButton.addActionListener(this::settingsButtonActionPerformed);

        javax.swing.GroupLayout panel1Layout = new javax.swing.GroupLayout(panel1);
        panel1.setLayout(panel1Layout);
        panel1Layout.setHorizontalGroup(
            panel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(title, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
            .addGroup(panel1Layout.createSequentialGroup()
                .addGap(27, 27, 27)
                .addGroup(panel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(dashBoardButton, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(menuItemsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(categoriesButton, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(ordersButton, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(registersButton, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(staffButton, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(EFRISQueueButton, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(reportsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(settingsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(29, Short.MAX_VALUE))
        );
        panel1Layout.setVerticalGroup(
            panel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(title)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(dashBoardButton, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(menuItemsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(categoriesButton, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(ordersButton, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(registersButton, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(staffButton, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(EFRISQueueButton, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(reportsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(settingsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(14, 14, 14))
        );

        salesLabel.setText("Sales");

        salesValueLabel.setFont(new java.awt.Font("Inter", 1, 36)); // NOI18N
        salesValueLabel.setText("00");

        javax.swing.GroupLayout salesPanelLayout = new javax.swing.GroupLayout(salesPanel);
        salesPanel.setLayout(salesPanelLayout);
        salesPanelLayout.setHorizontalGroup(
            salesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(salesPanelLayout.createSequentialGroup()
                .addGap(66, 66, 66)
                .addGroup(salesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(salesValueLabel)
                    .addComponent(salesLabel))
                .addContainerGap(71, Short.MAX_VALUE))
        );
        salesPanelLayout.setVerticalGroup(
            salesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, salesPanelLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(salesLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(salesValueLabel)
                .addGap(18, 18, 18))
        );

        avgOrderLabel.setText("Avg order");

        avgOrderValueLabel.setFont(new java.awt.Font("Inter", 1, 36)); // NOI18N
        avgOrderValueLabel.setText("00");

        javax.swing.GroupLayout avgOrderPanelLayout = new javax.swing.GroupLayout(avgOrderPanel);
        avgOrderPanel.setLayout(avgOrderPanelLayout);
        avgOrderPanelLayout.setHorizontalGroup(
            avgOrderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, avgOrderPanelLayout.createSequentialGroup()
                .addContainerGap(73, Short.MAX_VALUE)
                .addGroup(avgOrderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(avgOrderValueLabel)
                    .addComponent(avgOrderLabel))
                .addGap(64, 64, 64))
        );
        avgOrderPanelLayout.setVerticalGroup(
            avgOrderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(avgOrderPanelLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(avgOrderLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(avgOrderValueLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(23, Short.MAX_VALUE))
        );

        ordersLabel.setText("Orders");

        ordersValueLabel.setFont(new java.awt.Font("Inter", 1, 36)); // NOI18N
        ordersValueLabel.setText("00");

        javax.swing.GroupLayout orderPanelLayout = new javax.swing.GroupLayout(orderPanel);
        orderPanel.setLayout(orderPanelLayout);
        orderPanelLayout.setHorizontalGroup(
            orderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(orderPanelLayout.createSequentialGroup()
                .addGap(67, 67, 67)
                .addGroup(orderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(ordersLabel)
                    .addComponent(ordersValueLabel))
                .addContainerGap(70, Short.MAX_VALUE))
        );
        orderPanelLayout.setVerticalGroup(
            orderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(orderPanelLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(ordersLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(ordersValueLabel)
                .addContainerGap(15, Short.MAX_VALUE))
        );

        efrisLabel.setText("EFRIS pending");

        efrisValueLabel.setFont(new java.awt.Font("Inter", 1, 36)); // NOI18N
        efrisValueLabel.setText("00");

        javax.swing.GroupLayout efrisPanelLayout = new javax.swing.GroupLayout(efrisPanel);
        efrisPanel.setLayout(efrisPanelLayout);
        efrisPanelLayout.setHorizontalGroup(
            efrisPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(efrisPanelLayout.createSequentialGroup()
                .addGroup(efrisPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(efrisPanelLayout.createSequentialGroup()
                        .addGap(40, 40, 40)
                        .addComponent(efrisLabel))
                    .addGroup(efrisPanelLayout.createSequentialGroup()
                        .addGap(64, 64, 64)
                        .addComponent(efrisValueLabel)))
                .addContainerGap(51, Short.MAX_VALUE))
        );
        efrisPanelLayout.setVerticalGroup(
            efrisPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(efrisPanelLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(efrisLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(efrisValueLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(25, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout cardsPanelLayout = new javax.swing.GroupLayout(cardsPanel);
        cardsPanel.setLayout(cardsPanelLayout);
        cardsPanelLayout.setHorizontalGroup(
            cardsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(cardsPanelLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(salesPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(20, 20, 20)
                .addComponent(orderPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(21, 21, 21)
                .addComponent(avgOrderPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(efrisPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        cardsPanelLayout.setVerticalGroup(
            cardsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, cardsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(cardsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, cardsPanelLayout.createSequentialGroup()
                        .addComponent(orderPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addComponent(salesPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(cardsPanelLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addGroup(cardsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(efrisPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(avgOrderPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addContainerGap())
        );

        javax.swing.GroupLayout dashPanelGraphLayout = new javax.swing.GroupLayout(dashPanelGraph);
        dashPanelGraph.setLayout(dashPanelGraphLayout);
        dashPanelGraphLayout.setHorizontalGroup(
            dashPanelGraphLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 0, Short.MAX_VALUE)
        );
        dashPanelGraphLayout.setVerticalGroup(
            dashPanelGraphLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 340, Short.MAX_VALUE)
        );

        reviewQueueButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        reviewQueueButton.setText("Review queue");

        ordersWaitingLabel.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        ordersWaitingLabel.setText("3 orders waiting on URA");

        javax.swing.GroupLayout bottomPanelLayout = new javax.swing.GroupLayout(bottomPanel);
        bottomPanel.setLayout(bottomPanelLayout);
        bottomPanelLayout.setHorizontalGroup(
            bottomPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, bottomPanelLayout.createSequentialGroup()
                .addGap(17, 17, 17)
                .addComponent(ordersWaitingLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(reviewQueueButton, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(19, 19, 19))
        );
        bottomPanelLayout.setVerticalGroup(
            bottomPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(bottomPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(bottomPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(reviewQueueButton, javax.swing.GroupLayout.DEFAULT_SIZE, 38, Short.MAX_VALUE)
                    .addComponent(ordersWaitingLabel))
                .addContainerGap())
        );

        headingLabel.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        headingLabel.setText("Today");

        javax.swing.GroupLayout dashPanelLayout = new javax.swing.GroupLayout(dashPanel);
        dashPanel.setLayout(dashPanelLayout);
        dashPanelLayout.setHorizontalGroup(
            dashPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(dashPanelLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(dashPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(dashPanelLayout.createSequentialGroup()
                        .addComponent(headingLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 60, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addComponent(cardsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(dashPanelGraph, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(bottomPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        dashPanelLayout.setVerticalGroup(
            dashPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(dashPanelLayout.createSequentialGroup()
                .addComponent(headingLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 23, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(5, 5, 5)
                .addComponent(cardsPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(dashPanelGraph, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(bottomPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(32, Short.MAX_VALUE))
        );

        searchItemsField.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        searchItemsField.setText("Search items");

        menuItemsTable.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        menuItemsTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Item", "Category", "Price", "Status"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.Float.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane1.setViewportView(menuItemsTable);

        categoryComboBox.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        categoryComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        newItemNameField.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        newItemNameField.setText("New item name");

        priceField.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        priceField.setText("Price");

        menuItemImageButton.setIcon(new javax.swing.ImageIcon(
                getClass().getResource("/pic/up_loadFile.png"))); // NOI18N
        menuItemImageButton.setToolTipText("Select menu item image");

        menuItemImageLabel.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        menuItemImageLabel.setText("No image selected");

        clearItemButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        clearItemButton.setText("Clear item");

        addItemButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        addItemButton.setText("Add");

        removeMenuItemButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        removeMenuItemButton.setText("Remove item");

        javax.swing.GroupLayout menuItemsPanelLayout = new javax.swing.GroupLayout(menuItemsPanel);
        menuItemsPanel.setLayout(menuItemsPanelLayout);
        menuItemsPanelLayout.setHorizontalGroup(
            menuItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, menuItemsPanelLayout.createSequentialGroup()
                .addContainerGap(20, Short.MAX_VALUE)
                .addGroup(menuItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(searchItemsField)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 818, Short.MAX_VALUE)
                    .addGroup(menuItemsPanelLayout.createSequentialGroup()
                        .addComponent(newItemNameField, javax.swing.GroupLayout.DEFAULT_SIZE, 599, Short.MAX_VALUE)
                        .addGap(18, 18, 18)
                        .addComponent(priceField))
                    .addGroup(menuItemsPanelLayout.createSequentialGroup()
                        .addComponent(menuItemImageButton, javax.swing.GroupLayout.PREFERRED_SIZE, 64,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(menuItemImageLabel, javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(menuItemsPanelLayout.createSequentialGroup()
                        .addComponent(categoryComboBox, 0, 599, Short.MAX_VALUE)
                        .addGap(18, 18, 18)
                        .addComponent(clearItemButton, javax.swing.GroupLayout.PREFERRED_SIZE, 201,
                                javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(menuItemsPanelLayout.createSequentialGroup()
                        .addComponent(addItemButton, javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGap(12, 12, 12)
                        .addComponent(removeMenuItemButton, javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addGap(19, 19, 19))
        );
        menuItemsPanelLayout.setVerticalGroup(
            menuItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(menuItemsPanelLayout.createSequentialGroup()
                .addGap(23, 23, 23)
                .addComponent(searchItemsField, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(menuItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(priceField, javax.swing.GroupLayout.DEFAULT_SIZE, 67, Short.MAX_VALUE)
                    .addComponent(newItemNameField))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(menuItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(menuItemImageButton, javax.swing.GroupLayout.PREFERRED_SIZE, 52,
                            javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(menuItemImageLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 52,
                            javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(menuItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(categoryComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 40,
                            javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(clearItemButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40,
                            javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(menuItemsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(addItemButton)
                    .addComponent(removeMenuItemButton))
                .addContainerGap())
        );

        categoryTable.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        categoryTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Category", "Items"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane2.setViewportView(categoryTable);

        newCategoryField.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        newCategoryField.setText("New category");

        addCategoryButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        addCategoryButton.setText("Add");
        addCategoryButton.addActionListener(this::addCategoryButtonActionPerformed);
        deleteCategoryButton = new javax.swing.JButton();
        deleteCategoryButton.setFont(new java.awt.Font("Inter", 1, 16)); // NOI18N
        deleteCategoryButton.setText("Delete");

        headingLabel2.setFont(new java.awt.Font("Inter", 1, 17)); // NOI18N
        headingLabel2.setText("Categories");

        javax.swing.GroupLayout categoriesPanelLayout = new javax.swing.GroupLayout(categoriesPanel);
        categoriesPanel.setLayout(categoriesPanelLayout);
        categoriesPanelLayout.setHorizontalGroup(
            categoriesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(categoriesPanelLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(categoriesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(headingLabel2)
                    .addGroup(categoriesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 820, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGroup(categoriesPanelLayout.createSequentialGroup()
                            .addComponent(newCategoryField, javax.swing.GroupLayout.DEFAULT_SIZE, 520, Short.MAX_VALUE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                            .addComponent(addCategoryButton, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                            .addComponent(deleteCategoryButton, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addContainerGap(21, Short.MAX_VALUE))
        );
        categoriesPanelLayout.setVerticalGroup(
            categoriesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(categoriesPanelLayout.createSequentialGroup()
                .addContainerGap(33, Short.MAX_VALUE)
                .addComponent(headingLabel2)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(categoriesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(newCategoryField, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(addCategoryButton, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(deleteCategoryButton, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(25, 25, 25))
        );

        headingLabel3.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        headingLabel3.setText("Orders");

        ordersTable.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        ordersTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "#", "Time", "Total", "Payment", "EFRIS"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane3.setViewportView(ordersTable);

        javax.swing.GroupLayout ordersPanelLayout = new javax.swing.GroupLayout(ordersPanel);
        ordersPanel.setLayout(ordersPanelLayout);
        ordersPanelLayout.setHorizontalGroup(
            ordersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(ordersPanelLayout.createSequentialGroup()
                .addGap(21, 21, 21)
                .addComponent(headingLabel3)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(ordersPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 845, Short.MAX_VALUE)
                .addContainerGap())
        );
        ordersPanelLayout.setVerticalGroup(
            ordersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(ordersPanelLayout.createSequentialGroup()
                .addGap(19, 19, 19)
                .addComponent(headingLabel3)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 526, Short.MAX_VALUE)
                .addContainerGap())
        );

        headingLabel4.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        headingLabel4.setText("Register");

        registerTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jScrollPane4.setViewportView(registerTable);

        expectedCashLabel.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        expectedCashLabel.setText("Expected cash in drawer:  ");

        closeRegisterButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        closeRegisterButton.setText("Close register");

        javax.swing.GroupLayout bottomPanel2Layout = new javax.swing.GroupLayout(bottomPanel2);
        bottomPanel2.setLayout(bottomPanel2Layout);
        bottomPanel2Layout.setHorizontalGroup(
            bottomPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(bottomPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(cashInDrawerField)
                .addGap(18, 18, 18)
                .addComponent(closeRegisterButton)
                .addGap(20, 20, 20))
            .addGroup(bottomPanel2Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(expectedCashLabel)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        bottomPanel2Layout.setVerticalGroup(
            bottomPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(bottomPanel2Layout.createSequentialGroup()
                .addContainerGap(21, Short.MAX_VALUE)
                .addComponent(expectedCashLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(bottomPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(cashInDrawerField, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(closeRegisterButton, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(15, 15, 15))
        );

        javax.swing.GroupLayout registersPanelLayout = new javax.swing.GroupLayout(registersPanel);
        registersPanel.setLayout(registersPanelLayout);
        registersPanelLayout.setHorizontalGroup(
            registersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(registersPanelLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(registersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(headingLabel4)
                    .addComponent(jScrollPane4, javax.swing.GroupLayout.DEFAULT_SIZE, 823, Short.MAX_VALUE)
                    .addComponent(bottomPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap(18, Short.MAX_VALUE))
        );
        registersPanelLayout.setVerticalGroup(
            registersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(registersPanelLayout.createSequentialGroup()
                .addGap(17, 17, 17)
                .addComponent(headingLabel4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane4, javax.swing.GroupLayout.DEFAULT_SIZE, 397, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(bottomPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(14, 14, 14))
        );

        headingLabel5.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        headingLabel5.setText("Staff");

        staffTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Name", "Role", "Status"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane5.setViewportView(staffTable);
        toggleStaffButton = new javax.swing.JButton();
        toggleStaffButton.setFont(new java.awt.Font("Inter", 1, 15)); // NOI18N
        toggleStaffButton.setText("Deactivate staff");

        javax.swing.GroupLayout staffPanelLayout = new javax.swing.GroupLayout(staffPanel);
        staffPanel.setLayout(staffPanelLayout);
        staffPanelLayout.setHorizontalGroup(
            staffPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(staffPanelLayout.createSequentialGroup()
                .addGap(17, 17, 17)
                .addComponent(headingLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 60, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(staffPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(staffPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane5, javax.swing.GroupLayout.DEFAULT_SIZE, 845, Short.MAX_VALUE)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, staffPanelLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(toggleStaffButton, javax.swing.GroupLayout.PREFERRED_SIZE, 190,
                                javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap())
        );
        staffPanelLayout.setVerticalGroup(
            staffPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(staffPanelLayout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addComponent(headingLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane5, javax.swing.GroupLayout.DEFAULT_SIZE, 463, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(toggleStaffButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40,
                        javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        headingLabel6.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        headingLabel6.setText("EFRIS queue");

        retryEfrisButton.setFont(new java.awt.Font("Inter", 1, 15)); // NOI18N
        retryEfrisButton.setText("Retry all");

        efrisQueueTable.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        efrisQueueTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Order", "Total", "Status", "FDN"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane6.setViewportView(efrisQueueTable);

        javax.swing.GroupLayout EFRISQueuePanelLayout = new javax.swing.GroupLayout(EFRISQueuePanel);
        EFRISQueuePanel.setLayout(EFRISQueuePanelLayout);
        EFRISQueuePanelLayout.setHorizontalGroup(
            EFRISQueuePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, EFRISQueuePanelLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addComponent(headingLabel6)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(retryEfrisButton, javax.swing.GroupLayout.PREFERRED_SIZE, 115, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(19, 19, 19))
            .addGroup(EFRISQueuePanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane6, javax.swing.GroupLayout.DEFAULT_SIZE, 845, Short.MAX_VALUE)
                .addContainerGap())
        );
        EFRISQueuePanelLayout.setVerticalGroup(
            EFRISQueuePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(EFRISQueuePanelLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(EFRISQueuePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(headingLabel6)
                    .addComponent(retryEfrisButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane6, javax.swing.GroupLayout.DEFAULT_SIZE, 514, Short.MAX_VALUE)
                .addContainerGap())
        );

        headingLabel7.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        headingLabel7.setText("Reports");

        jComboBox2.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        jComboBox2.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        exportCSVButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        exportCSVButton.setText("Export CSV");

        javax.swing.GroupLayout reportsGraphLayout = new javax.swing.GroupLayout(reportsGraph);
        reportsGraph.setLayout(reportsGraphLayout);
        reportsGraphLayout.setHorizontalGroup(
            reportsGraphLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 0, Short.MAX_VALUE)
        );
        reportsGraphLayout.setVerticalGroup(
            reportsGraphLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 285, Short.MAX_VALUE)
        );

        salesrLabel.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        salesrLabel.setText("Sales");

        salesrValue.setFont(new java.awt.Font("Inter", 1, 36)); // NOI18N
        salesrValue.setText("00");

        javax.swing.GroupLayout salesReportsPanelLayout = new javax.swing.GroupLayout(salesReportsPanel);
        salesReportsPanel.setLayout(salesReportsPanelLayout);
        salesReportsPanelLayout.setHorizontalGroup(
            salesReportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(salesReportsPanelLayout.createSequentialGroup()
                .addGap(61, 61, 61)
                .addComponent(salesrValue)
                .addContainerGap(61, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, salesReportsPanelLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(salesrLabel)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        salesReportsPanelLayout.setVerticalGroup(
            salesReportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(salesReportsPanelLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(salesrLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(salesrValue)
                .addContainerGap(21, Short.MAX_VALUE))
        );

        ordersrLabel.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        ordersrLabel.setText("Orders");

        ordersrValue.setFont(new java.awt.Font("Inter", 1, 36)); // NOI18N
        ordersrValue.setText("00");

        javax.swing.GroupLayout ordersReportsPanelLayout = new javax.swing.GroupLayout(ordersReportsPanel);
        ordersReportsPanel.setLayout(ordersReportsPanelLayout);
        ordersReportsPanelLayout.setHorizontalGroup(
            ordersReportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, ordersReportsPanelLayout.createSequentialGroup()
                .addContainerGap(64, Short.MAX_VALUE)
                .addGroup(ordersReportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(ordersrLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(ordersrValue))
                .addGap(58, 58, 58))
        );
        ordersReportsPanelLayout.setVerticalGroup(
            ordersReportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(ordersReportsPanelLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(ordersrLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(ordersrValue)
                .addContainerGap(15, Short.MAX_VALUE))
        );

        vatrLabel.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        vatrLabel.setText("VAT (%18)");

        vatrValue.setFont(new java.awt.Font("Inter", 1, 36)); // NOI18N
        vatrValue.setText("00");

        javax.swing.GroupLayout vatPanelLayout = new javax.swing.GroupLayout(vatPanel);
        vatPanel.setLayout(vatPanelLayout);
        vatPanelLayout.setHorizontalGroup(
            vatPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(vatPanelLayout.createSequentialGroup()
                .addContainerGap(54, Short.MAX_VALUE)
                .addGroup(vatPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, vatPanelLayout.createSequentialGroup()
                        .addComponent(vatrValue)
                        .addGap(56, 56, 56))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, vatPanelLayout.createSequentialGroup()
                        .addComponent(vatrLabel)
                        .addGap(44, 44, 44))))
        );
        vatPanelLayout.setVerticalGroup(
            vatPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(vatPanelLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(vatrLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(vatrValue)
                .addContainerGap(15, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout cardsPanel2Layout = new javax.swing.GroupLayout(cardsPanel2);
        cardsPanel2.setLayout(cardsPanel2Layout);
        cardsPanel2Layout.setHorizontalGroup(
            cardsPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(cardsPanel2Layout.createSequentialGroup()
                .addGap(44, 44, 44)
                .addComponent(salesReportsPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 107, Short.MAX_VALUE)
                .addComponent(ordersReportsPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(107, 107, 107)
                .addComponent(vatPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(43, 43, 43))
        );
        cardsPanel2Layout.setVerticalGroup(
            cardsPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(cardsPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(cardsPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(vatPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(ordersReportsPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(salesReportsPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout reportsPanelLayout = new javax.swing.GroupLayout(reportsPanel);
        reportsPanel.setLayout(reportsPanelLayout);
        reportsPanelLayout.setHorizontalGroup(
            reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(reportsPanelLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(reportsPanelLayout.createSequentialGroup()
                        .addComponent(exportCSVButton, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, reportsPanelLayout.createSequentialGroup()
                        .addGroup(reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(cardsPanel2, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(reportsGraph, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(reportsPanelLayout.createSequentialGroup()
                                .addComponent(headingLabel7)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jComboBox2, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(26, 26, 26))))
        );
        reportsPanelLayout.setVerticalGroup(
            reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(reportsPanelLayout.createSequentialGroup()
                .addGap(27, 27, 27)
                .addGroup(reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jComboBox2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(headingLabel7))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(cardsPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(reportsGraph, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(35, 35, 35)
                .addComponent(exportCSVButton, javax.swing.GroupLayout.PREFERRED_SIZE, 52, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(17, 17, 17))
        );

        headingLabel8.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        headingLabel8.setText("Settings");

        jLabel23.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        jLabel23.setText("Business name");

        tinLabel.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        tinLabel.setText("TIN");

        vatLabel.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        vatLabel.setText("VAT rate(%)");

        saveSettingsButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        saveSettingsButton.setText("Save settings");

        businessNameLabel.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N

        tinField.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N

        vatRareField.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N

        businessLogoLabel.setText("Bussiness logo");

        openFIleSystemButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/pic/up_loadFile.png"))); // NOI18N
        openFIleSystemButton.addActionListener(this::openFIleSystemButtonActionPerformed);

        javax.swing.GroupLayout settingsPanelLayout = new javax.swing.GroupLayout(settingsPanel);
        settingsPanel.setLayout(settingsPanelLayout);
        settingsPanelLayout.setHorizontalGroup(
            settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(settingsPanelLayout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addGroup(settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel23)
                    .addComponent(headingLabel8)
                    .addComponent(tinLabel)
                    .addComponent(vatLabel)
                    .addComponent(businessNameLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 329, Short.MAX_VALUE)
                    .addComponent(tinField)
                    .addComponent(vatRareField))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(businessLogoLabel)
                    .addComponent(openFIleSystemButton, javax.swing.GroupLayout.PREFERRED_SIZE, 155, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(209, 209, 209))
            .addGroup(settingsPanelLayout.createSequentialGroup()
                .addGap(351, 351, 351)
                .addComponent(saveSettingsButton)
                .addContainerGap(352, Short.MAX_VALUE))
        );
        settingsPanelLayout.setVerticalGroup(
            settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(settingsPanelLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(headingLabel8)
                .addGap(90, 90, 90)
                .addGroup(settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel23)
                    .addComponent(businessLogoLabel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(settingsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(settingsPanelLayout.createSequentialGroup()
                        .addComponent(businessNameLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(59, 59, 59)
                        .addComponent(tinLabel)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(tinField, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(openFIleSystemButton, javax.swing.GroupLayout.PREFERRED_SIZE, 155, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(58, 58, 58)
                .addComponent(vatLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(vatRareField, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 77, Short.MAX_VALUE)
                .addComponent(saveSettingsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        layeredPanel.setLayer(dashPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPanel.setLayer(menuItemsPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPanel.setLayer(categoriesPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPanel.setLayer(ordersPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPanel.setLayer(registersPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPanel.setLayer(staffPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPanel.setLayer(EFRISQueuePanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPanel.setLayer(reportsPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layeredPanel.setLayer(settingsPanel, javax.swing.JLayeredPane.DEFAULT_LAYER);

        javax.swing.GroupLayout layeredPanelLayout = new javax.swing.GroupLayout(layeredPanel);
        layeredPanel.setLayout(layeredPanelLayout);
        layeredPanelLayout.setHorizontalGroup(
            layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(dashPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(menuItemsPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(categoriesPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(ordersPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(registersPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(staffPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(EFRISQueuePanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(reportsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(settingsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layeredPanelLayout.setVerticalGroup(
            layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(dashPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(menuItemsPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(categoriesPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(ordersPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(registersPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(staffPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(EFRISQueuePanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(reportsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layeredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(settingsPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout panelLayout = new javax.swing.GroupLayout(panel);
        panel.setLayout(panelLayout);
        panelLayout.setHorizontalGroup(
            panelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelLayout.createSequentialGroup()
                .addGap(17, 17, 17)
                .addComponent(panel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(panelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(layeredPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(panelLayout.createSequentialGroup()
                        .addComponent(logOutButton)
                        .addGap(24, 24, 24)
                        .addComponent(hideButton, javax.swing.GroupLayout.PREFERRED_SIZE, 41, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(closeButton, javax.swing.GroupLayout.PREFERRED_SIZE, 41, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap())))
        );
        panelLayout.setVerticalGroup(
            panelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(panelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(panel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(panelLayout.createSequentialGroup()
                        .addGroup(panelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(logOutButton)
                            .addGroup(panelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                .addComponent(closeButton, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(hideButton, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(5, 5, 5)
                        .addComponent(layeredPanel)))
                .addContainerGap())
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(panel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(panel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void hideButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_hideButtonActionPerformed
        this.setExtendedState(JFrame.ICONIFIED);
    }//GEN-LAST:event_hideButtonActionPerformed

    private void closeButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_closeButtonActionPerformed
        this.dispose();
    }//GEN-LAST:event_closeButtonActionPerformed

    private void logOutButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logOutButtonActionPerformed
        this.dispose();
    }//GEN-LAST:event_logOutButtonActionPerformed

    private void dashBoardButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_dashBoardButtonActionPerformed
        togglePanel("dashboard");
    }//GEN-LAST:event_dashBoardButtonActionPerformed

    private void menuItemsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_menuItemsButtonActionPerformed
        togglePanel("menuitems");
    }//GEN-LAST:event_menuItemsButtonActionPerformed

    private void addCategoryButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_addCategoryButtonActionPerformed
        String category = newCategoryField.getText().trim();
        if (category.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter a category name.",
                    "Category required", JOptionPane.WARNING_MESSAGE);
            newCategoryField.requestFocusInWindow();
            return;
        }
        try {
            adminDAO.addCategory(category);
            newCategoryField.setText("");
            loadCategories();
            loadMenuItems();
        } catch (SQLException ex) {
            showDatabaseError("Could not add the category", ex);
        }
    }//GEN-LAST:event_addCategoryButtonActionPerformed

    private void openFIleSystemButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_openFIleSystemButtonActionPerformed
        JFileChooser jf = new JFileChooser();
        jf.setDialogTitle("Select a image");

        FileNameExtensionFilter filter = new FileNameExtensionFilter(
            "Image files","jpg","jpeg","png");

        jf.setFileFilter(filter);

        int result = jf.showOpenDialog(this);

        if(result==JFileChooser.APPROVE_OPTION){
            File selectedFile = jf.getSelectedFile();
            Path destinationDirectory = Path.of(System.getProperty("user.home"), ".pos_system", "images");
            Path destination = destinationDirectory.resolve(selectedFile.getName());
            try {
                Files.createDirectories(destinationDirectory);
                if (!selectedFile.toPath().toAbsolutePath().normalize()
                        .equals(destination.toAbsolutePath().normalize())) {
                    Files.copy(selectedFile.toPath(), destination, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Could not save the selected logo:\n" + ex.getMessage(),
                        "Image upload error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            ImageIcon icon = new ImageIcon(selectedFile.getAbsolutePath());
            Image scaled = icon.getImage().getScaledInstance(150,150,Image.SCALE_SMOOTH);
            ImageIcon icn = new ImageIcon(scaled);
            openFIleSystemButton.setIcon(icn);
            businessLogoLabel.setText(selectedFile.getName());
            businessLogoPath = destination.toAbsolutePath().toString();
            businessLogoChanged = true;
        }
    }//GEN-LAST:event_openFIleSystemButtonActionPerformed

    private void categoriesButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_categoriesButtonActionPerformed
        togglePanel("categories");
    }//GEN-LAST:event_categoriesButtonActionPerformed

    private void ordersButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ordersButtonActionPerformed
        togglePanel("orders");
    }//GEN-LAST:event_ordersButtonActionPerformed

    private void registersButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_registersButtonActionPerformed
        togglePanel("registers");
    }//GEN-LAST:event_registersButtonActionPerformed

    private void staffButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_staffButtonActionPerformed
        togglePanel("staff");
    }//GEN-LAST:event_staffButtonActionPerformed

    private void EFRISQueueButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_EFRISQueueButtonActionPerformed
        togglePanel("EFRISQueue");
    }//GEN-LAST:event_EFRISQueueButtonActionPerformed

    private void reportsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_reportsButtonActionPerformed
        togglePanel("reports");
    }//GEN-LAST:event_reportsButtonActionPerformed

    private void settingsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_settingsButtonActionPerformed
        togglePanel("settings");
    }//GEN-LAST:event_settingsButtonActionPerformed

    private void togglePanel(String board){
        Map<String, JPanel> subPanel = new HashMap<> (){{
            put("dashboard",dashPanel);
            put("menuitems",menuItemsPanel);
            put("categories",categoriesPanel);
            put("orders",ordersPanel);
            put("registers",registersPanel);
            put("staff",staffPanel);
            put("EFRISQueue",EFRISQueuePanel);
            put("reports",reportsPanel);
            put("settings",settingsPanel);
        }};
        for (String key : subPanel.keySet()){
            if(!key.equals(board)){
                subPanel.get(key).setVisible(false);
            }else{
                subPanel.get(key).setVisible(true);
            }
        }
        refreshData(board);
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
    }
    /**
     * @param args the command line arguments
     */

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton EFRISQueueButton;
    private javax.swing.JPanel EFRISQueuePanel;
    private javax.swing.JButton addCategoryButton;
    private javax.swing.JButton addItemButton;
    private javax.swing.JLabel avgOrderLabel;
    private javax.swing.JPanel avgOrderPanel;
    private javax.swing.JLabel avgOrderValueLabel;
    private javax.swing.JPanel bottomPanel;
    private javax.swing.JPanel bottomPanel2;
    private javax.swing.JLabel businessLogoLabel;
    private javax.swing.JTextField businessNameLabel;
    private javax.swing.JPanel cardsPanel;
    private javax.swing.JPanel cardsPanel2;
    private javax.swing.JTextField cashInDrawerField;
    private javax.swing.JButton categoriesButton;
    private javax.swing.JPanel categoriesPanel;
    private javax.swing.JComboBox<String> categoryComboBox;
    private javax.swing.JTable categoryTable;
    private javax.swing.JButton clearItemButton;
    private javax.swing.JButton closeButton;
    private javax.swing.JButton closeRegisterButton;
    private javax.swing.JButton dashBoardButton;
    private javax.swing.JButton deleteCategoryButton;
    private javax.swing.JPanel dashPanel;
    private javax.swing.JPanel dashPanelGraph;
    private javax.swing.JLabel efrisLabel;
    private javax.swing.JPanel efrisPanel;
    private javax.swing.JTable efrisQueueTable;
    private javax.swing.JLabel efrisValueLabel;
    private javax.swing.JLabel expectedCashLabel;
    private javax.swing.JButton exportCSVButton;
    private javax.swing.JLabel headingLabel;
    private javax.swing.JLabel headingLabel2;
    private javax.swing.JLabel headingLabel3;
    private javax.swing.JLabel headingLabel4;
    private javax.swing.JLabel headingLabel5;
    private javax.swing.JLabel headingLabel6;
    private javax.swing.JLabel headingLabel7;
    private javax.swing.JLabel headingLabel8;
    private javax.swing.JButton hideButton;
    private javax.swing.JComboBox<String> jComboBox2;
    private javax.swing.JLabel jLabel23;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JScrollPane jScrollPane4;
    private javax.swing.JScrollPane jScrollPane5;
    private javax.swing.JScrollPane jScrollPane6;
    private javax.swing.JLayeredPane layeredPanel;
    private javax.swing.JButton logOutButton;
    private javax.swing.JButton menuItemsButton;
    private javax.swing.JPanel menuItemsPanel;
    private javax.swing.JTable menuItemsTable;
    private javax.swing.JButton menuItemImageButton;
    private javax.swing.JLabel menuItemImageLabel;
    private javax.swing.JTextField newCategoryField;
    private javax.swing.JTextField newItemNameField;
    private javax.swing.JButton openFIleSystemButton;
    private javax.swing.JPanel orderPanel;
    private javax.swing.JButton ordersButton;
    private javax.swing.JLabel ordersLabel;
    private javax.swing.JPanel ordersPanel;
    private javax.swing.JPanel ordersReportsPanel;
    private javax.swing.JTable ordersTable;
    private javax.swing.JLabel ordersValueLabel;
    private javax.swing.JLabel ordersWaitingLabel;
    private javax.swing.JLabel ordersrLabel;
    private javax.swing.JLabel ordersrValue;
    private javax.swing.JButton removeMenuItemButton;
    private javax.swing.JPanel panel;
    private javax.swing.JPanel panel1;
    private javax.swing.JTextField priceField;
    private javax.swing.JTable registerTable;
    private javax.swing.JButton registersButton;
    private javax.swing.JPanel registersPanel;
    private javax.swing.JButton reportsButton;
    private javax.swing.JPanel reportsGraph;
    private javax.swing.JPanel reportsPanel;
    private javax.swing.JButton retryEfrisButton;
    private javax.swing.JButton reviewQueueButton;
    private javax.swing.JLabel salesLabel;
    private javax.swing.JPanel salesPanel;
    private javax.swing.JPanel salesReportsPanel;
    private javax.swing.JLabel salesValueLabel;
    private javax.swing.JLabel salesrLabel;
    private javax.swing.JLabel salesrValue;
    private javax.swing.JButton saveSettingsButton;
    private javax.swing.JTextField searchItemsField;
    private javax.swing.JButton settingsButton;
    private javax.swing.JPanel settingsPanel;
    private javax.swing.JButton staffButton;
    private javax.swing.JPanel staffPanel;
    private javax.swing.JTable staffTable;
    private javax.swing.JButton toggleStaffButton;
    private javax.swing.JTextField tinField;
    private javax.swing.JLabel tinLabel;
    private javax.swing.JLabel title;
    private javax.swing.JLabel vatLabel;
    private javax.swing.JPanel vatPanel;
    private javax.swing.JTextField vatRareField;
    private javax.swing.JLabel vatrLabel;
    private javax.swing.JLabel vatrValue;
    // End of variables declaration//GEN-END:variables
}
