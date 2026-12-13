package shop_pos;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public final class ShopDatabase {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/shop_db";
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private ShopDatabase() {
    }

    public static Connection getConnection() throws SQLException {
        Path home = Path.of(System.getProperty("user.home"));
        Properties fileProperties = loadProperties(home.resolve(".shop_pos.properties"));
        Properties sharedCredentials = loadProperties(home.resolve(".farmsms-compliance.properties"));
        String url = configuredValue(fileProperties, "shop.db.url", "SHOP_DB_URL", DEFAULT_URL);
        String fallbackUser = firstNonBlank(System.getenv("PGUSER"),
                System.getenv("COMPLIANCE_DB_USER"),
                sharedCredentials.getProperty("compliance.db.user"), "postgres");
        String fallbackPassword = firstNonBlank(System.getenv("PGPASSWORD"),
                System.getenv("COMPLIANCE_DB_PASSWORD"),
                sharedCredentials.getProperty("compliance.db.password"), "");
        String user = configuredValue(fileProperties, "shop.db.user", "SHOP_DB_USER",
                fallbackUser);
        String password = configuredValue(fileProperties, "shop.db.password", "SHOP_DB_PASSWORD",
                fallbackPassword);

        Properties connectionProperties = new Properties();
        connectionProperties.setProperty("user", user);
        connectionProperties.setProperty("connectTimeout", "5");
        if (!password.isEmpty()) {
            connectionProperties.setProperty("password", password);
        }
        return DriverManager.getConnection(url, connectionProperties);
    }

    private static Properties loadProperties(Path configPath) {
        Properties properties = new Properties();
        if (!Files.exists(configPath)) {
            return properties;
        }
        try (InputStream input = Files.newInputStream(configPath)) {
            properties.load(input);
            return properties;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read " + configPath, exception);
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private static String configuredValue(Properties properties, String propertyName,
            String environmentName, String defaultValue) {
        String systemValue = System.getProperty(propertyName);
        if (systemValue != null && !systemValue.isBlank()) {
            return systemValue;
        }
        String environmentValue = System.getenv(environmentName);
        if (environmentValue != null && !environmentValue.isBlank()) {
            return environmentValue;
        }
        String fileValue = properties.getProperty(propertyName);
        return fileValue == null || fileValue.isBlank() ? defaultValue : fileValue;
    }

    public static List<Staff> findActiveStaff() throws SQLException {
        String sql = "SELECT id, full_name, username, role, is_active FROM staff WHERE is_active ORDER BY full_name";
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            List<Staff> staff = new ArrayList<>();
            while (result.next()) {
                staff.add(new Staff(result.getInt("id"), result.getString("full_name"),
                        result.getString("username"), result.getString("role"),
                        result.getBoolean("is_active")));
            }
            return staff;
        }
    }

    public static List<Staff> findStaff() throws SQLException {
        String sql = "SELECT id, full_name, username, role, is_active FROM staff ORDER BY full_name";
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            List<Staff> staff = new ArrayList<>();
            while (result.next()) {
                staff.add(new Staff(result.getInt("id"), result.getString("full_name"),
                        result.getString("username"), result.getString("role"),
                        result.getBoolean("is_active")));
            }
            return staff;
        }
    }

    public static void createStaff(String fullName, String username, char[] password,
            String role) throws SQLException {
        if (fullName.isBlank() || username.isBlank() || password.length < 8) {
            Arrays.fill(password, '\0');
            throw new IllegalArgumentException("Enter a name, username, and a password of at least 8 characters.");
        }
        if (!List.of("ADMIN", "MANAGER", "CASHIER").contains(role)) {
            Arrays.fill(password, '\0');
            throw new IllegalArgumentException("Select a valid staff role.");
        }
        String passwordValue = new String(password);
        Arrays.fill(password, '\0');
        String sql = """
            INSERT INTO staff (full_name, username, password_hash, role)
            VALUES (?, ?, crypt(?, gen_salt('bf', 12)), ?)
            """;
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, fullName.trim());
            statement.setString(2, username.trim());
            statement.setString(3, passwordValue);
            statement.setString(4, role);
            statement.executeUpdate();
        }
    }

    public static void deactivateStaff(int staffId) throws SQLException {
        String sql = """
            UPDATE staff AS target SET is_active = FALSE
            WHERE target.id = ? AND target.is_active
              AND NOT EXISTS (
                  SELECT 1 FROM register_session
                  WHERE staff_id = target.id AND closed_at IS NULL
              )
              AND (target.role <> 'ADMIN' OR EXISTS (
                  SELECT 1 FROM staff AS admin
                  WHERE admin.id <> target.id AND admin.role = 'ADMIN' AND admin.is_active
              ))
            """;
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, staffId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Staff could not be deactivated. They may have an open register or be the last active admin.");
            }
        }
    }

    public static int openRegister(int staffId, String terminalId, BigDecimal startingCash,
            String notes) throws SQLException {
        String sql = """
            INSERT INTO register_session (staff_id, terminal_id, starting_cash, notes)
            VALUES (?, ?, ?, ?)
            RETURNING id
            """;
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, staffId);
            statement.setString(2, terminalId);
            statement.setBigDecimal(3, startingCash);
            statement.setString(4, notes);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("The register session was not created.");
                }
                return result.getInt(1);
            }
        }
    }

    public static List<Integer> findOpenRegisterSessionIds() throws SQLException {
        String sql = "SELECT id FROM register_session WHERE closed_at IS NULL ORDER BY opened_at";
        List<Integer> sessionIds = new ArrayList<>();
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                sessionIds.add(result.getInt("id"));
            }
        }
        return sessionIds;
    }

    public static List<Product> searchProducts(String query) throws SQLException {
        String term = query.trim();
        if (term.isEmpty()) {
            return List.of();
        }
        String pattern = "%" + term + "%";
        String sql = """
            SELECT id, barcode, sku, name, unit, selling_price, vat_rate, track_stock, stock_qty
            FROM product
            WHERE is_active
              AND (barcode ILIKE ? OR sku ILIKE ? OR name ILIKE ?)
            ORDER BY CASE WHEN barcode = ? THEN 0 WHEN sku = ? THEN 1 ELSE 2 END, name
            LIMIT 30
            """;
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, term);
            statement.setString(5, term);
            try (ResultSet result = statement.executeQuery()) {
                List<Product> products = new ArrayList<>();
                while (result.next()) {
                    products.add(readProduct(result));
                }
                return products;
            }
        }
    }

    public static Optional<Product> findProductByCode(String code) throws SQLException {
        String normalizedCode = code.trim();
        if (normalizedCode.isEmpty()) {
            return Optional.empty();
        }
        String sql = """
            SELECT id, barcode, sku, name, unit, selling_price, vat_rate, track_stock, stock_qty
            FROM product
            WHERE is_active AND (barcode = ? OR sku = ?)
            ORDER BY CASE WHEN barcode = ? THEN 0 ELSE 1 END
            LIMIT 1
            """;
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalizedCode);
            statement.setString(2, normalizedCode);
            statement.setString(3, normalizedCode);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(readProduct(result)) : Optional.empty();
            }
        }
    }

    private static Product readProduct(ResultSet result) throws SQLException {
        return new Product(result.getInt("id"), result.getString("barcode"),
                result.getString("sku"), result.getString("name"), result.getString("unit"),
                result.getBigDecimal("selling_price"), result.getBigDecimal("vat_rate"),
                result.getBoolean("track_stock"), result.getBigDecimal("stock_qty"));
    }

    public static Optional<Customer> findCustomer(String query) throws SQLException {
        String term = query.trim();
        if (term.isEmpty()) {
            return Optional.empty();
        }
        String sql = """
            SELECT id, name, phone, loyalty_points, credit_limit
            FROM customer
            WHERE is_active AND phone ILIKE ?
            ORDER BY CASE WHEN phone = ? THEN 0 ELSE 1 END, name
            LIMIT 1
            """;
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "%" + term + "%");
            statement.setString(2, term);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Customer(result.getInt("id"), result.getString("name"),
                        result.getString("phone"), result.getInt("loyalty_points"),
                        result.getBigDecimal("credit_limit")));
            }
        }
    }

    public static Optional<BusinessSettings> getBusinessSettings() throws SQLException {
        String sql = """
            SELECT name, address, phone, tin, vat_rate, receipt_footer
            FROM business_settings ORDER BY id LIMIT 1
            """;
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                return Optional.empty();
            }
            return Optional.of(new BusinessSettings(result.getString("name"),
                    result.getString("address"), result.getString("phone"),
                    result.getString("tin"), result.getBigDecimal("vat_rate"),
                    result.getString("receipt_footer")));
        }
    }

    public static void saveBusinessSettings(BusinessSettings settings) throws SQLException {
        String updateSql = """
            UPDATE business_settings
            SET name = ?, address = ?, phone = ?, tin = ?, vat_rate = ?, receipt_footer = ?
            WHERE id = (SELECT id FROM business_settings ORDER BY id LIMIT 1)
            """;
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement update = connection.prepareStatement(updateSql)) {
                bindBusinessSettings(update, settings);
                if (update.executeUpdate() == 0) {
                    String insertSql = """
                        INSERT INTO business_settings (name, address, phone, tin, vat_rate, receipt_footer)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """;
                    try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                        bindBusinessSettings(insert, settings);
                        insert.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    private static void bindBusinessSettings(PreparedStatement statement,
            BusinessSettings settings) throws SQLException {
        statement.setString(1, settings.name());
        statement.setString(2, settings.address());
        statement.setString(3, settings.phone());
        statement.setString(4, settings.tin());
        statement.setBigDecimal(5, settings.vatRate());
        statement.setString(6, settings.receiptFooter());
    }

    public static SaleReceipt completeSale(int registerSessionId, int staffId,
            Integer customerId, List<SaleLine> lines, List<Payment> payments) throws SQLException {
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("The cart is empty.");
        }
        if (payments.isEmpty()) {
            throw new IllegalArgumentException("At least one payment is required.");
        }

        List<SaleLine> orderedLines = lines.stream()
                .sorted(Comparator.comparingInt(line -> line.product().id()))
                .toList();
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                verifyOpenRegister(connection, registerSessionId, staffId);
                List<Product> currentProducts = lockAndVerifyProducts(connection, orderedLines);
                SaleTotals totals = calculateTotals(orderedLines, currentProducts);
                validatePayments(payments, totals.total(), customerId);
                if (customerId != null) {
                    validateCreditLimit(connection, customerId, payments);
                }

                SaleReceipt receipt = insertSale(connection, registerSessionId, staffId,
                        customerId, totals);
                insertSaleLines(connection, orderedLines, currentProducts, receipt, staffId);
                insertPayments(connection, receipt.id(), payments);
                insertAccountCharges(connection, receipt.id(), customerId, payments);
                connection.commit();
                return receipt;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    private static void verifyOpenRegister(Connection connection, int registerSessionId,
            int staffId) throws SQLException {
        String sql = """
            SELECT staff_id FROM register_session
            WHERE id = ? AND closed_at IS NULL
            FOR UPDATE
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, registerSessionId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || result.getInt("staff_id") != staffId) {
                    throw new SQLException("This register session is closed or belongs to another staff member.");
                }
            }
        }
    }

    private static List<Product> lockAndVerifyProducts(Connection connection,
            List<SaleLine> lines) throws SQLException {
        String sql = """
            SELECT id, barcode, sku, name, unit, selling_price, vat_rate, track_stock, stock_qty, is_active
            FROM product WHERE id = ? FOR UPDATE
            """;
        List<Product> products = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (SaleLine line : lines) {
                statement.setInt(1, line.product().id());
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next() || !result.getBoolean("is_active")) {
                        throw new SQLException("A cart item is no longer available. Search for it again.");
                    }
                    Product current = readProduct(result);
                    if (current.sellingPrice().compareTo(line.product().sellingPrice()) != 0
                            || current.vatRate().compareTo(line.product().vatRate()) != 0) {
                        throw new SQLException(current.name()
                                + " changed price or VAT rate. Remove and add it again.");
                    }
                    if (current.trackStock()
                            && current.stockQuantity().compareTo(line.quantity()) < 0) {
                        throw new SQLException("Insufficient stock for " + current.name()
                                + ". Available: " + current.stockQuantity().stripTrailingZeros().toPlainString());
                    }
                    products.add(current);
                }
            }
        }
        return products;
    }

    private static SaleTotals calculateTotals(List<SaleLine> lines, List<Product> products) {
        BigDecimal total = ZERO;
        BigDecimal vat = ZERO;
        for (int index = 0; index < lines.size(); index++) {
            Product product = products.get(index);
            BigDecimal lineTotal = product.sellingPrice()
                    .multiply(lines.get(index).quantity()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal rateBase = BigDecimal.valueOf(100).add(product.vatRate());
            BigDecimal lineVat = rateBase.signum() == 0
                    ? ZERO : lineTotal.multiply(product.vatRate())
                            .divide(rateBase, 2, RoundingMode.HALF_UP);
            total = total.add(lineTotal);
            vat = vat.add(lineVat);
        }
        total = total.setScale(2, RoundingMode.HALF_UP);
        vat = vat.setScale(2, RoundingMode.HALF_UP);
        return new SaleTotals(total.subtract(vat), vat, total);
    }

    private static void validatePayments(List<Payment> payments, BigDecimal total,
            Integer customerId) {
        BigDecimal paid = ZERO;
        for (Payment payment : payments) {
            if (payment.amount().signum() <= 0) {
                throw new IllegalArgumentException("Payment amounts must be greater than zero.");
            }
            if (!List.of("CASH", "MOBILE_MONEY", "CARD", "ACCOUNT").contains(payment.method())) {
                throw new IllegalArgumentException("Unsupported payment method: " + payment.method());
            }
            if ("CASH".equals(payment.method())
                    && (payment.tendered() == null || payment.tendered().compareTo(payment.amount()) < 0)) {
                throw new IllegalArgumentException("Cash received must cover the cash payment.");
            }
            if ("ACCOUNT".equals(payment.method()) && customerId == null) {
                throw new IllegalArgumentException("Attach a customer before charging the sale to an account.");
            }
            if (("CARD".equals(payment.method()) || "MOBILE_MONEY".equals(payment.method()))
                    && (payment.reference() == null || payment.reference().isBlank())) {
                throw new IllegalArgumentException("A payment reference is required for "
                        + payment.method().replace('_', ' ').toLowerCase() + ".");
            }
            paid = paid.add(payment.amount());
        }
        if (paid.compareTo(total) != 0) {
            throw new IllegalArgumentException("Payments must equal the sale total of "
                    + total.toPlainString() + ".");
        }
    }

    private static void validateCreditLimit(Connection connection, int customerId,
            List<Payment> payments) throws SQLException {
        BigDecimal charge = payments.stream()
                .filter(payment -> "ACCOUNT".equals(payment.method()))
                .map(Payment::amount)
                .reduce(ZERO, BigDecimal::add);
        if (charge.signum() == 0) {
            return;
        }
        String sql = """
            SELECT c.credit_limit, COALESCE(b.amount_owed, 0) AS amount_owed, c.is_active
            FROM customer c
            LEFT JOIN customer_balance b ON b.customer_id = c.id
            WHERE c.id = ?
            FOR UPDATE OF c
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("is_active")) {
                    throw new SQLException("The selected customer account is not active.");
                }
                BigDecimal balance = result.getBigDecimal("amount_owed");
                BigDecimal limit = result.getBigDecimal("credit_limit");
                if (balance.add(charge).compareTo(limit) > 0) {
                    throw new SQLException("This charge would exceed the customer's credit limit.");
                }
            }
        }
    }

    private static SaleReceipt insertSale(Connection connection, int registerSessionId,
            int staffId, Integer customerId, SaleTotals totals) throws SQLException {
        String sql = """
            INSERT INTO sale (register_session_id, staff_id, customer_id, subtotal,
                              discount_total, vat_total, total, status)
            VALUES (?, ?, ?, ?, 0, ?, ?, 'COMPLETED')
            RETURNING id, receipt_no
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, registerSessionId);
            statement.setInt(2, staffId);
            if (customerId == null) {
                statement.setNull(3, Types.INTEGER);
            } else {
                statement.setInt(3, customerId);
            }
            statement.setBigDecimal(4, totals.subtotal());
            statement.setBigDecimal(5, totals.vat());
            statement.setBigDecimal(6, totals.total());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("The sale was not created.");
                }
                return new SaleReceipt(result.getInt("id"), result.getString("receipt_no"));
            }
        }
    }

    private static void insertSaleLines(Connection connection, List<SaleLine> lines,
            List<Product> products, SaleReceipt receipt, int staffId) throws SQLException {
        String itemSql = """
            INSERT INTO sale_item (sale_id, product_id, item_name, barcode, quantity,
                                   unit_price, discount, vat_rate, line_total)
            VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?)
            """;
        String movementSql = """
            INSERT INTO stock_movement
                (product_id, movement_type, quantity, reference, note, staff_id)
            VALUES (?, 'SALE', ?, ?, 'POS sale', ?)
            """;
        try (PreparedStatement item = connection.prepareStatement(itemSql);
                PreparedStatement movement = connection.prepareStatement(movementSql)) {
            for (int index = 0; index < lines.size(); index++) {
                SaleLine line = lines.get(index);
                Product product = products.get(index);
                BigDecimal lineTotal = product.sellingPrice().multiply(line.quantity())
                        .setScale(2, RoundingMode.HALF_UP);
                item.setInt(1, receipt.id());
                item.setInt(2, product.id());
                item.setString(3, product.name());
                item.setString(4, product.barcode());
                item.setBigDecimal(5, line.quantity());
                item.setBigDecimal(6, product.sellingPrice());
                item.setBigDecimal(7, product.vatRate());
                item.setBigDecimal(8, lineTotal);
                item.executeUpdate();

                movement.setInt(1, product.id());
                movement.setBigDecimal(2, line.quantity().negate());
                movement.setString(3, receipt.receiptNo());
                movement.setInt(4, staffId);
                movement.executeUpdate();
            }
        }
    }

    private static void insertPayments(Connection connection, int saleId,
            List<Payment> payments) throws SQLException {
        String sql = """
            INSERT INTO payment (sale_id, method, amount, tendered, reference)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Payment payment : payments) {
                statement.setInt(1, saleId);
                statement.setString(2, payment.method());
                statement.setBigDecimal(3, payment.amount());
                if (payment.tendered() == null) {
                    statement.setNull(4, Types.NUMERIC);
                } else {
                    statement.setBigDecimal(4, payment.tendered());
                }
                statement.setString(5, payment.reference());
                statement.executeUpdate();
            }
        }
    }

    private static void insertAccountCharges(Connection connection, int saleId,
            Integer customerId, List<Payment> payments) throws SQLException {
        if (customerId == null) {
            return;
        }
        String sql = """
            INSERT INTO customer_account_entry (customer_id, sale_id, entry_type, amount, note)
            VALUES (?, ?, 'CHARGE', ?, 'POS account sale')
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Payment payment : payments) {
                if (!"ACCOUNT".equals(payment.method())) {
                    continue;
                }
                statement.setInt(1, customerId);
                statement.setInt(2, saleId);
                statement.setBigDecimal(3, payment.amount());
                statement.executeUpdate();
            }
        }
    }

    public static RegisterSummary getRegisterSummary(int registerSessionId) throws SQLException {
        try (Connection connection = getConnection()) {
            return readRegisterSummary(connection, registerSessionId);
        }
    }

    private static RegisterSummary readRegisterSummary(Connection connection, int registerSessionId)
            throws SQLException {
        String sql = """
            SELECT rs.starting_cash,
                   COALESCE((
                       SELECT SUM(p.amount)
                       FROM sale s JOIN payment p ON p.sale_id = s.id
                       WHERE s.register_session_id = rs.id AND s.status = 'COMPLETED'
                         AND p.method = 'CASH'
                   ), 0) AS cash_sales,
                   COALESCE((
                       SELECT SUM(p.amount)
                       FROM sale s JOIN payment p ON p.sale_id = s.id
                       WHERE s.register_session_id = rs.id AND s.status = 'COMPLETED'
                         AND p.method <> 'CASH'
                   ), 0) AS other_sales,
                   COALESCE((
                       SELECT SUM(amount) FROM cash_movement
                       WHERE register_session_id = rs.id AND movement_type IN ('PAYOUT', 'DROP')
                   ), 0) AS payouts,
                   COALESCE((
                       SELECT SUM(amount) FROM cash_movement
                       WHERE register_session_id = rs.id AND movement_type = 'PAID_IN'
                   ), 0) AS paid_in
            FROM register_session rs
            WHERE rs.id = ?
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, registerSessionId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Register session not found.");
                }
                BigDecimal startingCash = result.getBigDecimal("starting_cash");
                BigDecimal cashSales = result.getBigDecimal("cash_sales");
                BigDecimal otherSales = result.getBigDecimal("other_sales");
                BigDecimal payouts = result.getBigDecimal("payouts");
                BigDecimal paidIn = result.getBigDecimal("paid_in");
                BigDecimal expectedCash = startingCash.add(cashSales).add(paidIn).subtract(payouts);
                return new RegisterSummary(startingCash, cashSales, otherSales, payouts, expectedCash);
            }
        }
    }

    public static CloseRegisterResult closeRegister(int registerSessionId, BigDecimal countedCash,
            RegisterSummary displayedSummary) throws SQLException {
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                String lockSql = """
                    SELECT id FROM register_session
                    WHERE id = ? AND closed_at IS NULL
                    FOR UPDATE
                    """;
                try (PreparedStatement lock = connection.prepareStatement(lockSql)) {
                    lock.setInt(1, registerSessionId);
                    try (ResultSet result = lock.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("The register is already closed or no longer exists.");
                        }
                    }
                }

                RegisterSummary currentSummary = readRegisterSummary(connection, registerSessionId);
                if (!sameSummary(currentSummary, displayedSummary)) {
                    connection.rollback();
                    return new CloseRegisterResult(currentSummary, false);
                }

                String updateSql = """
                    UPDATE register_session SET closed_at = now(), counted_cash = ?
                    WHERE id = ? AND closed_at IS NULL
                    """;
                try (PreparedStatement update = connection.prepareStatement(updateSql)) {
                    update.setBigDecimal(1, countedCash);
                    update.setInt(2, registerSessionId);
                    if (update.executeUpdate() != 1) {
                        throw new SQLException("The register could not be closed.");
                    }
                }
                connection.commit();
                return new CloseRegisterResult(currentSummary, true);
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    private static boolean sameSummary(RegisterSummary left, RegisterSummary right) {
        return left.startingCash().compareTo(right.startingCash()) == 0
                && left.cashSales().compareTo(right.cashSales()) == 0
                && left.otherSales().compareTo(right.otherSales()) == 0
                && left.payouts().compareTo(right.payouts()) == 0
                && left.expectedCash().compareTo(right.expectedCash()) == 0;
    }

    private static void rollback(Connection connection, Exception exception) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            exception.addSuppressed(rollbackException);
        }
    }

    public record Staff(int id, String fullName, String username, String role, boolean active) {
        @Override
        public String toString() {
            return fullName + " (" + role + ")";
        }
    }

    public record Product(int id, String barcode, String sku, String name, String unit,
            BigDecimal sellingPrice, BigDecimal vatRate, boolean trackStock, BigDecimal stockQuantity) {
        public String code() {
            if (barcode != null && !barcode.isBlank()) {
                return barcode;
            }
            return sku == null ? "" : sku;
        }
    }

    public record Customer(int id, String name, String phone, int loyaltyPoints,
            BigDecimal creditLimit) {
    }

    public record BusinessSettings(String name, String address, String phone, String tin,
            BigDecimal vatRate, String receiptFooter) {
    }

    public record SaleLine(Product product, BigDecimal quantity) {
    }

    public record Payment(String method, BigDecimal amount, BigDecimal tendered, String reference) {
    }

    public record SaleReceipt(int id, String receiptNo) {
    }

    public record RegisterSummary(BigDecimal startingCash, BigDecimal cashSales,
            BigDecimal otherSales, BigDecimal payouts, BigDecimal expectedCash) {
    }

    public record CloseRegisterResult(RegisterSummary summary, boolean closed) {
    }

    private record SaleTotals(BigDecimal subtotal, BigDecimal vat, BigDecimal total) {
    }
}
