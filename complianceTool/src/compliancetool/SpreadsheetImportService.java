package compliancetool;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SpreadsheetImportService {

    private SpreadsheetImportService() {
    }

    public static ImportResult importProducts(Path file) throws IOException, SQLException {
        ParsedSheet sheet = parse(file);
        requireHeaders(sheet, List.of("code", "name", "unit_price", "vat_rate_id"));
        List<ProductRow> products = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int rowNumber = 1;
        for (Map<String, String> row : sheet.rows()) {
            rowNumber++;
            try {
                String code = required(row, "code");
                String name = required(row, "name");
                BigDecimal price = nonNegativeDecimal(row, "unit_price");
                int vatRateId = positiveInteger(row, "vat_rate_id");
                products.add(new ProductRow(rowNumber, code, name, price, vatRateId));
            } catch (IllegalArgumentException exception) {
                errors.add("Row " + rowNumber + ": " + exception.getMessage());
            }
        }
        if (!errors.isEmpty()) {
            throw importErrors(errors);
        }
        if (products.isEmpty()) {
            throw new IOException("The product spreadsheet contains no data rows.");
        }

        try (Connection connection = DatabaseConnections.getConnection()) {
            connection.setAutoCommit(false);
            try {
                for (ProductRow product : products) {
                    requireVatRate(connection, product.vatRateId(), product.rowNumber());
                }
                int inserted = 0;
                int updated = 0;
                for (ProductRow product : products) {
                    if (upsertProduct(connection, product)) {
                        inserted++;
                    } else {
                        updated++;
                    }
                }
                connection.commit();
                return new ImportResult(products.size(), inserted, updated);
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public static ImportResult importInvoices(Path file, int createdBy)
            throws IOException, SQLException {
        ParsedSheet sheet = parse(file);
        requireHeaders(sheet, List.of("invoice_number", "customer_tin", "description", "quantity",
                "unit_price", "vat_rate_id", "vat_percent"));
        Map<String, InvoiceRows> invoices = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        int rowNumber = 1;
        for (Map<String, String> row : sheet.rows()) {
            rowNumber++;
            try {
                String invoiceNumber = required(row, "invoice_number");
                LocalDate issueDate = parseDate(optional(row, "issue_date"), rowNumber, "issue_date");
                LocalDate dueDate = parseOptionalDate(optional(row, "due_date"), rowNumber, "due_date");
                String currency = defaultValue(optional(row, "currency"), "UGX");
                String paymentTerms = defaultValue(optional(row, "payment_terms"), "Net 30");
                String customerTin = required(row, "customer_tin");
                InvoiceLine line = new InvoiceLine(required(row, "description"),
                        positiveDecimal(row, "quantity"),
                        nonNegativeDecimal(row, "unit_price"),
                        positiveInteger(row, "vat_rate_id"),
                        nonNegativeDecimal(row, "vat_percent"), rowNumber);
                InvoiceRows group = invoices.get(invoiceNumber);
                if (group == null) {
                    group = new InvoiceRows(invoiceNumber, customerTin, issueDate, dueDate,
                            currency, paymentTerms);
                    invoices.put(invoiceNumber, group);
                } else if (!group.matches(customerTin, issueDate, dueDate, currency, paymentTerms)) {
                    throw new IllegalArgumentException("Rows for the same invoice number must use "
                            + "the same customer, dates, currency and payment terms.");
                }
                group.lines().add(line);
            } catch (IllegalArgumentException exception) {
                errors.add("Row " + rowNumber + ": " + exception.getMessage());
            }
        }
        if (!errors.isEmpty()) {
            throw importErrors(errors);
        }
        if (invoices.isEmpty()) {
            throw new IOException("The invoice spreadsheet contains no data rows.");
        }

        try (Connection connection = DatabaseConnections.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int lineCount = 0;
                for (InvoiceRows invoice : invoices.values()) {
                    invoice.customerId = findCustomerId(connection, invoice.customerTin());
                    if (invoice.customerId == null) {
                        throw new SQLException("No active customer was found for TIN "
                                + invoice.customerTin() + " (invoice " + invoice.invoiceNumber() + ").");
                    }
                    for (InvoiceLine line : invoice.lines()) {
                        requireVatRate(connection, line.vatRateId(), line.rowNumber());
                        lineCount++;
                    }
                    if (invoiceExists(connection, invoice.invoiceNumber())) {
                        throw new SQLException("Invoice number " + invoice.invoiceNumber()
                                + " already exists. The spreadsheet was not imported.");
                    }
                }
                for (InvoiceRows invoice : invoices.values()) {
                    insertInvoice(connection, invoice.invoiceNumber(), invoice.customerId, createdBy,
                            invoice.issueDate(), invoice.dueDate(), invoice.currency(),
                            invoice.paymentTerms(), invoice.lines());
                }
                connection.commit();
                return new ImportResult(invoices.size(), invoices.size(), 0, lineCount);
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    private static ParsedSheet parse(Path file) throws IOException {
        List<List<String>> rows = SpreadsheetRows.read(file);
        if (rows.isEmpty()) {
            throw new IOException("The spreadsheet is empty.");
        }
        List<String> headers = rows.get(0).stream()
                .map(SpreadsheetImportService::normalizeHeader).toList();
        if (headers.stream().anyMatch(String::isBlank)) {
            throw new IOException("Every column in the first row must have a header.");
        }
        if (headers.stream().distinct().count() != headers.size()) {
            throw new IOException("The spreadsheet contains duplicate column headers.");
        }
        List<Map<String, String>> data = new ArrayList<>();
        for (int index = 1; index < rows.size(); index++) {
            List<String> values = rows.get(index);
            Map<String, String> record = new LinkedHashMap<>();
            for (int column = 0; column < headers.size(); column++) {
                record.put(headers.get(column),
                        column < values.size() ? values.get(column).trim() : "");
            }
            data.add(record);
        }
        return new ParsedSheet(headers, data);
    }

    private static String normalizeHeader(String header) {
        return header.trim().replace("\uFEFF", "").toLowerCase(Locale.ROOT)
                .replaceAll("[\\s-]+", "_");
    }

    private static void requireHeaders(ParsedSheet sheet, List<String> required)
            throws IOException {
        List<String> missing = required.stream()
                .filter(header -> !sheet.headers().contains(header)).toList();
        if (!missing.isEmpty()) {
            throw new IOException("Missing required column(s): " + String.join(", ", missing) + ".");
        }
    }

    private static String required(Map<String, String> row, String column) {
        String value = optional(row, column);
        if (value.isBlank()) {
            throw new IllegalArgumentException(column + " is required.");
        }
        return value;
    }

    private static String optional(Map<String, String> row, String column) {
        return row.getOrDefault(column, "").trim();
    }

    private static String defaultValue(String value, String fallback) {
        return value.isBlank() ? fallback : value;
    }

    private static BigDecimal positiveDecimal(Map<String, String> row, String column) {
        BigDecimal value = nonNegativeDecimal(row, column);
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(column + " must be greater than zero.");
        }
        return value;
    }

    private static BigDecimal nonNegativeDecimal(Map<String, String> row, String column) {
        String text = required(row, column).replace(",", "");
        try {
            BigDecimal value = new BigDecimal(text);
            if (value.signum() < 0) {
                throw new IllegalArgumentException(column + " cannot be negative.");
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(column + " must be a valid number.");
        }
    }

    private static int positiveInteger(Map<String, String> row, String column) {
        try {
            int value = Integer.parseInt(required(row, column));
            if (value <= 0) {
                throw new IllegalArgumentException(column + " must be a positive integer.");
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(column + " must be a positive integer.");
        }
    }

    private static LocalDate parseDate(String value, int row, String column) {
        if (value.isBlank()) {
            return LocalDate.now();
        }
        return parseOptionalDate(value, row, column);
    }

    private static LocalDate parseOptionalDate(String value, int row, String column) {
        if (value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDate.parse(value, java.time.format.DateTimeFormatter.ofPattern("M/d/yyyy"));
            } catch (DateTimeParseException ignoredAgain) {
                try {
                    long excelDay = new BigDecimal(value).longValueExact();
                    return LocalDate.of(1899, 12, 30).plusDays(excelDay);
                } catch (NumberFormatException | ArithmeticException | java.time.DateTimeException exception) {
                    throw new IllegalArgumentException(column
                            + " must be YYYY-MM-DD or a valid Excel date (row " + row + ").");
                }
            }
        }
    }

    private static void requireVatRate(Connection connection, int vatRateId, int row)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM vat_rate WHERE id = ?")) {
            statement.setInt(1, vatRateId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("VAT rate ID " + vatRateId + " from row " + row
                            + " does not exist.");
                }
            }
        }
    }

    private static boolean upsertProduct(Connection connection, ProductRow product)
            throws SQLException {
        Integer existingId = null;
        try (PreparedStatement lookup = connection.prepareStatement(
                "SELECT id FROM product WHERE code = ? FOR UPDATE")) {
            lookup.setString(1, product.code());
            try (ResultSet result = lookup.executeQuery()) {
                if (result.next()) {
                    existingId = result.getInt(1);
                }
            }
        }
        if (existingId == null) {
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO product (code, name, unit_price, vat_rate_id) VALUES (?, ?, ?, ?)")) {
                insert.setString(1, product.code());
                insert.setString(2, product.name());
                insert.setBigDecimal(3, product.unitPrice());
                insert.setInt(4, product.vatRateId());
                insert.executeUpdate();
            }
            return true;
        }
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE product SET name = ?, unit_price = ?, vat_rate_id = ? WHERE id = ?")) {
            update.setString(1, product.name());
            update.setBigDecimal(2, product.unitPrice());
            update.setInt(3, product.vatRateId());
            update.setInt(4, existingId);
            update.executeUpdate();
        }
        return false;
    }

    private static Integer findCustomerId(Connection connection, String tin) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM customer WHERE tin = ? AND active = TRUE")) {
            statement.setString(1, tin);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                int id = result.getInt(1);
                if (result.next()) {
                    throw new SQLException("More than one active customer uses TIN " + tin + ".");
                }
                return id;
            }
        }
    }

    private static boolean invoiceExists(Connection connection, String invoiceNumber)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM invoice WHERE invoice_number = ?")) {
            statement.setString(1, invoiceNumber);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private static void insertInvoice(Connection connection, String invoiceNumber,
            Integer customerId, int createdBy, LocalDate issueDate, LocalDate dueDate,
            String currency, String paymentTerms, List<InvoiceLine> lines) throws SQLException {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal vatTotal = BigDecimal.ZERO;
        for (InvoiceLine line : lines) {
            BigDecimal lineSubtotal = line.quantity().multiply(line.unitPrice())
                    .setScale(0, RoundingMode.HALF_UP);
            BigDecimal lineVat = lineSubtotal.multiply(line.vatPercent())
                    .divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineSubtotal);
            vatTotal = vatTotal.add(lineVat);
        }
        BigDecimal grandTotal = subtotal.add(vatTotal);
        int invoiceId;
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO invoice (
                    invoice_number, customer_id, created_by, issue_date, due_date, currency,
                    payment_terms, subtotal, vat_total, grand_total, wht_amount,
                    amount_payable, status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, 'DRAFT')
                """, PreparedStatement.RETURN_GENERATED_KEYS)) {
            insert.setString(1, invoiceNumber);
            insert.setInt(2, customerId);
            insert.setInt(3, createdBy);
            insert.setDate(4, Date.valueOf(issueDate));
            if (dueDate == null) {
                insert.setNull(5, Types.DATE);
            } else {
                insert.setDate(5, Date.valueOf(dueDate));
            }
            insert.setString(6, currency);
            insert.setString(7, paymentTerms);
            insert.setBigDecimal(8, subtotal);
            insert.setBigDecimal(9, vatTotal);
            insert.setBigDecimal(10, grandTotal);
            insert.setBigDecimal(11, grandTotal);
            insert.executeUpdate();
            try (ResultSet keys = insert.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Could not retrieve the ID for imported invoice "
                            + invoiceNumber + ".");
                }
                invoiceId = keys.getInt(1);
            }
        }
        try (PreparedStatement insertLine = connection.prepareStatement("""
                INSERT INTO invoice_line (
                    invoice_id, description, quantity, unit_price, vat_rate_id,
                    line_subtotal, line_vat, line_total, sort_order
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            for (int index = 0; index < lines.size(); index++) {
                InvoiceLine line = lines.get(index);
                BigDecimal lineSubtotal = line.quantity().multiply(line.unitPrice())
                        .setScale(0, RoundingMode.HALF_UP);
                BigDecimal lineVat = lineSubtotal.multiply(line.vatPercent())
                        .divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP);
                insertLine.setInt(1, invoiceId);
                insertLine.setString(2, line.description());
                insertLine.setBigDecimal(3, line.quantity());
                insertLine.setBigDecimal(4, line.unitPrice());
                insertLine.setInt(5, line.vatRateId());
                insertLine.setBigDecimal(6, lineSubtotal);
                insertLine.setBigDecimal(7, lineVat);
                insertLine.setBigDecimal(8, lineSubtotal.add(lineVat));
                insertLine.setInt(9, index);
                insertLine.addBatch();
            }
            insertLine.executeBatch();
        }
    }

    private static IOException importErrors(List<String> errors) {
        int shown = Math.min(errors.size(), 20);
        String details = String.join("\n", errors.subList(0, shown));
        if (errors.size() > shown) {
            details += "\n... and " + (errors.size() - shown) + " more error(s).";
        }
        return new IOException("Nothing was imported because the spreadsheet has errors:\n" + details);
    }

    private static void rollback(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            original.addSuppressed(rollbackException);
        }
    }

    public record ImportResult(int rowsRead, int inserted, int updated, int invoiceLines) {
        public ImportResult(int rowsRead, int inserted, int updated) {
            this(rowsRead, inserted, updated, 0);
        }
    }

    private record ParsedSheet(List<String> headers, List<Map<String, String>> rows) {
    }

    private record ProductRow(int rowNumber, String code, String name,
            BigDecimal unitPrice, int vatRateId) {
    }

    private record InvoiceLine(String description, BigDecimal quantity,
            BigDecimal unitPrice, int vatRateId, BigDecimal vatPercent, int rowNumber) {
    }

    private static final class InvoiceRows {
        private final String invoiceNumber;
        private final String customerTin;
        private final LocalDate issueDate;
        private final LocalDate dueDate;
        private final String currency;
        private final String paymentTerms;
        private final List<InvoiceLine> lines = new ArrayList<>();
        private Integer customerId;

        private InvoiceRows(String invoiceNumber, String customerTin, LocalDate issueDate,
                LocalDate dueDate, String currency, String paymentTerms) {
            this.invoiceNumber = invoiceNumber;
            this.customerTin = customerTin;
            this.issueDate = issueDate;
            this.dueDate = dueDate;
            this.currency = currency;
            this.paymentTerms = paymentTerms;
        }

        String invoiceNumber() {
            return invoiceNumber;
        }

        String customerTin() {
            return customerTin;
        }

        LocalDate issueDate() {
            return issueDate;
        }

        LocalDate dueDate() {
            return dueDate;
        }

        String currency() {
            return currency;
        }

        String paymentTerms() {
            return paymentTerms;
        }

        List<InvoiceLine> lines() {
            return lines;
        }

        boolean matches(String tin, LocalDate issue, LocalDate due, String currencyValue,
                String terms) {
            return customerTin.equals(tin) && issueDate.equals(issue)
                    && java.util.Objects.equals(dueDate, due) && currency.equals(currencyValue)
                    && paymentTerms.equals(terms);
        }
    }
}
