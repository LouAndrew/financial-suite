package views;

import java.math.BigDecimal;
import java.sql.SQLException;

@FunctionalInterface
public interface PaymentCompletionHandler {
    void complete(String paymentMethod, BigDecimal cashReceived, BigDecimal balance) throws SQLException;
}
