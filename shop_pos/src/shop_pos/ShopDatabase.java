package shop_pos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class ShopDatabase {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private ShopDatabase() {
    }

    public static Connection getConnection() throws SQLException {
        return ShopDatabaseConnection.getConnection();
    }

    public static boolean isOfflineMode() {
        return ShopDatabaseConnection.isOfflineMode();
    }

    public static String getDatabaseStatus() {
        return ShopDatabaseConnection.getStatusMessage();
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
        try (Connection connection = getConnection()) {
            if (ShopDatabaseConnection.isSqliteConnection(connection)) {
                throw new SQLException("Creating staff requires PostgreSQL because the password "
                        + "must be hashed by the server. Other shop operations remain available offline.");
            }
            String sql = """
                INSERT INTO staff (full_name, username, password_hash, role)
                VALUES (?, ?, crypt(?, gen_salt('bf', 12)), ?)
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, fullName.trim());
                    statement.setString(2, username.trim());
                    statement.setString(3, passwordValue);
                    statement.setString(4, role);
                    statement.executeUpdate();
            }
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
        try (Connection connection = getConnection()) {
            boolean sqlite = ShopDatabaseConnection.isSqliteConnection(connection);
            String sql = sqlite
                    ? "INSERT INTO register_session (id, staff_id, terminal_id, starting_cash, notes) "
                            + "VALUES (?, ?, ?, ?, ?) RETURNING id"
                    : """
                        INSERT INTO register_session (staff_id, terminal_id, starting_cash, notes)
                        VALUES (?, ?, ?, ?)
                        RETURNING id
                        """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int parameterIndex = 1;
                if (sqlite) {
                    statement.setLong(parameterIndex++, ShopDatabaseConnection.nextLocalId("register_session"));
                }
                statement.setInt(parameterIndex++, staffId);
                statement.setString(parameterIndex++, terminalId);
                statement.setBigDecimal(parameterIndex++, startingCash);
                statement.setString(parameterIndex, notes);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new SQLException("The register session was not created.");
                    }
                    return result.getInt(1);
                }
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
        try (Connection connection = getConnection()) {
            String likeOperator = ShopDatabaseConnection.isSqliteConnection(connection)
                    ? "LIKE" : "ILIKE";
            String sql = """
                SELECT id, barcode, sku, name, unit, selling_price, vat_rate, track_stock, stock_qty
                FROM product
                WHERE is_active
                  AND (barcode %s ? OR sku %s ? OR name %s ?)
                ORDER BY CASE WHEN barcode = ? THEN 0 WHEN sku = ? THEN 1 ELSE 2 END, name
                LIMIT 30
                """.formatted(likeOperator, likeOperator, likeOperator);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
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
        try (Connection connection = getConnection()) {
            String likeOperator = ShopDatabaseConnection.isSqliteConnection(connection)
                    ? "LIKE" : "ILIKE";
            String sql = """
                SELECT id, name, phone, loyalty_points, credit_limit
                FROM customer
                WHERE is_active AND phone %s ?
                ORDER BY CASE WHEN phone = ? THEN 0 ELSE 1 END, name
                LIMIT 1
                """.formatted(likeOperator);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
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
                    boolean sqlite = ShopDatabaseConnection.isSqliteConnection(connection);
                    String insertSql = sqlite
                            ? """
                                INSERT INTO business_settings
                                    (id, name, address, phone, tin, vat_rate, receipt_footer)
                                VALUES (?, ?, ?, ?, ?, ?, ?)
                                """
                            : """
                                INSERT INTO business_settings (name, address, phone, tin, vat_rate, receipt_footer)
                                VALUES (?, ?, ?, ?, ?, ?)
                                """;
                    try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                        if (sqlite) {
                            insert.setLong(1, ShopDatabaseConnection.nextLocalId("business_settings"));
                            bindBusinessSettings(insert, settings, 2);
                        } else {
                            bindBusinessSettings(insert, settings, 1);
                        }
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
        bindBusinessSettings(statement, settings, 1);
    }

    private static void bindBusinessSettings(PreparedStatement statement,
            BusinessSettings settings, int startIndex) throws SQLException {
        statement.setString(startIndex, settings.name());
        statement.setString(startIndex + 1, settings.address());
        statement.setString(startIndex + 2, settings.phone());
        statement.setString(startIndex + 3, settings.tin());
        statement.setBigDecimal(startIndex + 4, settings.vatRate());
        statement.setString(startIndex + 5, settings.receiptFooter());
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
            boolean sqlite = ShopDatabaseConnection.isSqliteConnection(connection);
            if (!sqlite) {
                registerSessionId = ShopDatabaseConnection.resolveRegisterId(registerSessionId);
            }
            connection.setAutoCommit(false);
            try {
                verifyOpenRegister(connection, registerSessionId, staffId, sqlite);
                List<Product> currentProducts = lockAndVerifyProducts(connection, orderedLines);
                SaleTotals totals = calculateTotals(orderedLines, currentProducts);
                validatePayments(payments, totals.total(), customerId);
                if (customerId != null) {
                    validateCreditLimit(connection, customerId, payments, sqlite);
                }

                SaleReceipt receipt = insertSale(connection, registerSessionId, staffId,
                        customerId, totals, sqlite);
                insertSaleLines(connection, orderedLines, currentProducts, receipt, staffId, sqlite);
                insertPayments(connection, receipt.id(), payments, sqlite);
                insertAccountCharges(connection, receipt.id(), customerId, payments, sqlite);
                connection.commit();
                return receipt;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    private static void verifyOpenRegister(Connection connection, int registerSessionId,
            int staffId, boolean sqlite) throws SQLException {
        String sql = "SELECT staff_id FROM register_session "
                + "WHERE id = ? AND closed_at IS NULL"
                + (sqlite ? "" : " FOR UPDATE");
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
        boolean sqlite = ShopDatabaseConnection.isSqliteConnection(connection);
        String sql = "SELECT id, barcode, sku, name, unit, selling_price, vat_rate, "
                + "track_stock, stock_qty, is_active FROM product WHERE id = ?"
                + (sqlite ? "" : " FOR UPDATE");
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
            List<Payment> payments, boolean sqlite) throws SQLException {
        BigDecimal charge = payments.stream()
                .filter(payment -> "ACCOUNT".equals(payment.method()))
                .map(Payment::amount)
                .reduce(ZERO, BigDecimal::add);
        if (charge.signum() == 0) {
            return;
        }
        String balanceExpression = sqlite
                ? "COALESCE(b.amount_owed, 0) + COALESCE(local_balance.amount_owed, 0)"
                : "COALESCE(b.amount_owed, 0)";
        String sql = """
            SELECT c.credit_limit, %s AS amount_owed, c.is_active
            FROM customer c
            LEFT JOIN customer_balance b ON b.customer_id = c.id
            %s
            WHERE c.id = ?
            %s
            """.formatted(balanceExpression,
                    sqlite ? "LEFT JOIN offline_balance_adjustment local_balance "
                            + "ON local_balance.customer_id = c.id" : "",
                    sqlite ? "" : "FOR UPDATE OF c");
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
            int staffId, Integer customerId, SaleTotals totals, boolean sqlite) throws SQLException {
        long localId = sqlite ? ShopDatabaseConnection.nextLocalId("sale") : 0;
        String localReceipt = sqlite
                ? "OFF-" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 20)
                : null;
        String sql = sqlite
                ? """
                    INSERT INTO sale (id, register_session_id, staff_id, customer_id, subtotal,
                                      discount_total, vat_total, total, status, receipt_no)
                    VALUES (?, ?, ?, ?, ?, 0, ?, ?, 'COMPLETED', ?)
                    RETURNING id, receipt_no
                    """
                : """
                    INSERT INTO sale (register_session_id, staff_id, customer_id, subtotal,
                                      discount_total, vat_total, total, status)
                    VALUES (?, ?, ?, ?, 0, ?, ?, 'COMPLETED')
                    RETURNING id, receipt_no
                    """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            int parameterIndex = 1;
            if (sqlite) {
                statement.setLong(parameterIndex++, localId);
            }
            statement.setInt(parameterIndex++, registerSessionId);
            statement.setInt(parameterIndex++, staffId);
            if (customerId == null) {
                statement.setNull(parameterIndex++, Types.INTEGER);
            } else {
                statement.setInt(parameterIndex++, customerId);
            }
            statement.setBigDecimal(parameterIndex++, totals.subtotal());
            statement.setBigDecimal(parameterIndex++, totals.vat());
            statement.setBigDecimal(parameterIndex++, totals.total());
            if (sqlite) {
                statement.setString(parameterIndex, localReceipt);
            }
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("The sale was not created.");
                }
                return new SaleReceipt(result.getInt("id"), result.getString("receipt_no"));
            }
        }
    }

    private static void insertSaleLines(Connection connection, List<SaleLine> lines,
            List<Product> products, SaleReceipt receipt, int staffId, boolean sqlite) throws SQLException {
        String itemSql = sqlite
                ? """
                    INSERT INTO sale_item (id, sale_id, product_id, item_name, barcode, quantity,
                                           unit_price, discount, vat_rate, line_total)
                    VALUES (?, ?, ?, ?, ?, ?, ?, 0, ?, ?)
                    """
                : """
            INSERT INTO sale_item (sale_id, product_id, item_name, barcode, quantity,
                                   unit_price, discount, vat_rate, line_total)
            VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?)
            """;
        String movementSql = sqlite
                ? """
                    INSERT INTO stock_movement
                        (id, product_id, movement_type, quantity, reference, note, staff_id)
                    VALUES (?, ?, 'SALE', ?, ?, 'POS sale', ?)
                    """
                : """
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
                int itemIndex = 1;
                if (sqlite) {
                    item.setLong(itemIndex++, ShopDatabaseConnection.nextLocalId("sale_item"));
                }
                item.setInt(itemIndex++, receipt.id());
                item.setInt(itemIndex++, product.id());
                item.setString(itemIndex++, product.name());
                item.setString(itemIndex++, product.barcode());
                item.setBigDecimal(itemIndex++, line.quantity());
                item.setBigDecimal(itemIndex++, product.sellingPrice());
                item.setBigDecimal(itemIndex++, product.vatRate());
                item.setBigDecimal(itemIndex, lineTotal);
                item.executeUpdate();

                int movementIndex = 1;
                if (sqlite) {
                    movement.setLong(movementIndex++, ShopDatabaseConnection.nextLocalId("stock_movement"));
                }
                movement.setInt(movementIndex++, product.id());
                movement.setBigDecimal(movementIndex++, line.quantity().negate());
                movement.setString(movementIndex++, receipt.receiptNo());
                movement.setInt(movementIndex, staffId);
                movement.executeUpdate();

                if (sqlite && product.trackStock()) {
                    try (PreparedStatement stock = connection.prepareStatement(
                            "UPDATE product SET stock_qty = stock_qty - ? WHERE id = ?")) {
                        stock.setBigDecimal(1, line.quantity());
                        stock.setInt(2, product.id());
                        if (stock.executeUpdate() != 1) {
                            throw new SQLException("Could not update local stock for " + product.name() + ".");
                        }
                    }
                }
            }
        }
    }

    private static void insertPayments(Connection connection, int saleId,
            List<Payment> payments, boolean sqlite) throws SQLException {
        String sql = sqlite
                ? """
                    INSERT INTO payment (id, sale_id, method, amount, tendered, reference)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """
                : """
            INSERT INTO payment (sale_id, method, amount, tendered, reference)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Payment payment : payments) {
                int parameterIndex = 1;
                if (sqlite) {
                    statement.setLong(parameterIndex++, ShopDatabaseConnection.nextLocalId("payment"));
                }
                statement.setInt(parameterIndex++, saleId);
                statement.setString(parameterIndex++, payment.method());
                statement.setBigDecimal(parameterIndex++, payment.amount());
                if (payment.tendered() == null) {
                    statement.setNull(parameterIndex++, Types.NUMERIC);
                } else {
                    statement.setBigDecimal(parameterIndex++, payment.tendered());
                }
                statement.setString(parameterIndex, payment.reference());
                statement.executeUpdate();
            }
        }
    }

    private static void insertAccountCharges(Connection connection, int saleId,
            Integer customerId, List<Payment> payments, boolean sqlite) throws SQLException {
        if (customerId == null) {
            return;
        }
        String sql = sqlite
                ? """
                    INSERT INTO customer_account_entry
                        (id, customer_id, sale_id, entry_type, amount, note)
                    VALUES (?, ?, ?, 'CHARGE', ?, 'POS account sale')
                    """
                : """
                    INSERT INTO customer_account_entry (customer_id, sale_id, entry_type, amount, note)
                    VALUES (?, ?, 'CHARGE', ?, 'POS account sale')
                    """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Payment payment : payments) {
                if (!"ACCOUNT".equals(payment.method())) {
                    continue;
                }
                int parameterIndex = 1;
                if (sqlite) {
                    statement.setLong(parameterIndex++,
                            ShopDatabaseConnection.nextLocalId("customer_account_entry"));
                }
                statement.setInt(parameterIndex++, customerId);
                statement.setInt(parameterIndex++, saleId);
                statement.setBigDecimal(parameterIndex, payment.amount());
                statement.executeUpdate();
                if (sqlite) {
                    try (PreparedStatement balance = connection.prepareStatement("""
                            INSERT INTO offline_balance_adjustment (customer_id, amount_owed)
                            VALUES (?, ?)
                            ON CONFLICT(customer_id) DO UPDATE
                            SET amount_owed = amount_owed + excluded.amount_owed
                            """)) {
                        balance.setInt(1, customerId);
                        balance.setBigDecimal(2, payment.amount());
                        balance.executeUpdate();
                    }
                }
            }
        }
    }

    public static RegisterSummary getRegisterSummary(int registerSessionId) throws SQLException {
        try (Connection connection = getConnection()) {
            if (!ShopDatabaseConnection.isSqliteConnection(connection)) {
                registerSessionId = ShopDatabaseConnection.resolveRegisterId(registerSessionId);
            }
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
            boolean sqlite = ShopDatabaseConnection.isSqliteConnection(connection);
            if (!sqlite) {
                registerSessionId = ShopDatabaseConnection.resolveRegisterId(registerSessionId);
            }
            connection.setAutoCommit(false);
            try {
                String lockSql = "SELECT id FROM register_session "
                        + "WHERE id = ? AND closed_at IS NULL"
                        + (sqlite ? "" : " FOR UPDATE");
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
                    UPDATE register_session SET closed_at = CURRENT_TIMESTAMP, counted_cash = ?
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
