package compliancetool;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.Map;

public class InvoiceDueDateManager {
    
    // Payment term definitions
    private static final Map<String, Integer> PAYMENT_TERMS = new HashMap<>();
    
    static {
        PAYMENT_TERMS.put("Due on Receipt", 0);
        PAYMENT_TERMS.put("Net 7", 7);
        PAYMENT_TERMS.put("Net 15", 15);
        PAYMENT_TERMS.put("Net 30", 30);    // Most common
        PAYMENT_TERMS.put("Net 45", 45);
        PAYMENT_TERMS.put("Net 60", 60);
        PAYMENT_TERMS.put("Net 90", 90);
    }
    
    /**
     * Calculate due date based on invoice date and payment terms
     */
    public static LocalDate calculateDueDate(LocalDate invoiceDate, String paymentTerm) {
        // Handle special terms
        if (paymentTerm.equals("End of Month (EOM)")) {
            return invoiceDate.with(TemporalAdjusters.lastDayOfMonth());
        }
        
        if (paymentTerm.equals("EOM + 15")) {
            return invoiceDate.with(TemporalAdjusters.lastDayOfMonth())
                             .plusDays(15);
        }
        
        // Standard Net terms
        Integer days = PAYMENT_TERMS.get(paymentTerm);
        if (days != null) {
            return invoiceDate.plusDays(days);
        }
        
        // Default to 30 days
        return invoiceDate.plusDays(30);
    }
    
    /**
     * Check if invoice is overdue
     */
    public static boolean isOverdue(LocalDate dueDate) {
        return LocalDate.now().isAfter(dueDate);
    }
    
    /**
     * Calculate days until due or days overdue
     */
    public static int getDaysUntilDue(LocalDate dueDate) {
        LocalDate today = LocalDate.now();
        if (today.isBefore(dueDate)) {
            return (int) (today.until(dueDate).getDays());
        } else if (today.isAfter(dueDate)) {
            return (int) (dueDate.until(today).getDays()) * -1; // Negative = overdue
        } else {
            return 0; // Due today
        }
    }
    
    /**
     * Get due date status
     */
    public static String getDueDateStatus(LocalDate dueDate) {
        LocalDate today = LocalDate.now();
        
        if (today.isBefore(dueDate)) {
            long days = today.until(dueDate).getDays();
            return "Due in " + days + " days";
        } else if (today.isEqual(dueDate)) {
            return "⚠️ Due Today!";
        } else {
            long days = dueDate.until(today).getDays();
            return "🔴 OVERDUE by " + days + " days";
        }
    }
}