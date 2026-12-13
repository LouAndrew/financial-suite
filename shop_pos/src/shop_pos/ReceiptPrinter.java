package shop_pos;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.util.prefs.Preferences;
import jpos.JposException;
import jpos.POSPrinter;
import jpos.POSPrinterConst;

public final class ReceiptPrinter {

    private static final String SEPARATOR = "----------------------------------------";

    private ReceiptPrinter() {
    }

    public static boolean isAutomaticPrintEnabled() {
        return Preferences.userNodeForPackage(ReceiptPrinter.class)
                .getBoolean("automaticReceiptPrinting", false);
    }

    public static void setAutomaticPrintEnabled(boolean enabled) {
        Preferences.userNodeForPackage(ReceiptPrinter.class)
                .putBoolean("automaticReceiptPrinting", enabled);
    }

    public static void print(JFrame parent, ShopDatabase.SaleReceipt receipt,
            ShopDatabase.BusinessSettings settings, List<ShopDatabase.SaleLine> lines,
            List<ShopDatabase.Payment> payments, BigDecimal total, BigDecimal vat) {
        List<String> receiptLines = formatReceipt(receipt, settings, lines, payments, total, vat);
        String logicalName = JavaPosConfiguration.printerLogicalName();
        if (!logicalName.isBlank()) {
            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    printWithJavaPos(logicalName, receiptLines);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        JOptionPane.showMessageDialog(parent, "Receipt printed.",
                                "Receipt", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception exception) {
                        Throwable cause = exception.getCause() == null
                                ? exception : exception.getCause();
                        showPrintError(parent, cause);
                    }
                }
            }.execute();
            return;
        }

        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Shop POS receipt " + receipt.receiptNo());
        job.setPrintable(new ReceiptPage(receiptLines));
        String configuredPrinter = JavaPosConfiguration.systemPrinterName();
        if (!configuredPrinter.isBlank()) {
            PrintService service = findPrintService(configuredPrinter);
            if (service == null) {
                JOptionPane.showMessageDialog(parent,
                        "The configured system printer was not found: " + configuredPrinter,
                        "Printer not found", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                job.setPrintService(service);
            } catch (PrinterException exception) {
                showPrintError(parent, exception);
                return;
            }
        } else if (!isAutomaticPrintEnabled() && !job.printDialog()) {
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws PrinterException {
                job.print();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(parent, "Receipt sent to the printer.",
                            "Receipt", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception exception) {
                    Throwable cause = exception.getCause() == null
                            ? exception : exception.getCause();
                    showPrintError(parent, cause);
                }
            }
        }.execute();
    }

    private static PrintService findPrintService(String name) {
        for (PrintService service : PrintServiceLookup.lookupPrintServices(null, null)) {
            if (service.getName().equalsIgnoreCase(name)) {
                return service;
            }
        }
        return null;
    }

    private static void printWithJavaPos(String logicalName, List<String> lines)
            throws JposException {
        JavaPosConfiguration.loadServiceConfiguration();
        POSPrinter printer = new POSPrinter();
        boolean opened = false;
        try {
            printer.open(logicalName);
            opened = true;
            printer.claim(1000);
            printer.setDeviceEnabled(true);
            printer.printNormal(POSPrinterConst.PTR_S_RECEIPT,
                    String.join("\n", lines) + "\n\n");
            try {
                printer.cutPaper(100);
            } catch (JposException exception) {
                System.err.println("Receipt printed, but the printer could not cut paper: "
                        + exception.getMessage());
            }
        } finally {
            if (opened) {
                try {
                    if (printer.getDeviceEnabled()) {
                        printer.setDeviceEnabled(false);
                    }
                } finally {
                    try {
                        if (printer.getClaimed()) {
                            printer.release();
                        }
                    } finally {
                        printer.close();
                    }
                }
            }
        }
    }

    private static List<String> formatReceipt(ShopDatabase.SaleReceipt receipt,
            ShopDatabase.BusinessSettings settings, List<ShopDatabase.SaleLine> lines,
            List<ShopDatabase.Payment> payments, BigDecimal total, BigDecimal vat) {
        List<String> output = new ArrayList<>();
        String shopName = settings == null || settings.name() == null
                ? "Shop" : settings.name();
        output.add(center(shopName, 40));
        if (settings != null) {
            addIfPresent(output, settings.address());
            addIfPresent(output, settings.phone());
            addIfPresent(output, settings.tin() == null ? null : "TIN: " + settings.tin());
        }
        output.add(SEPARATOR);
        output.add("Receipt: " + receipt.receiptNo());
        output.add(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        output.add(SEPARATOR);
        for (ShopDatabase.SaleLine line : lines) {
            output.add(line.product().name());
            output.add(String.format(Locale.US, "  %s x %s  %s",
                    line.quantity().stripTrailingZeros().toPlainString(),
                    money(line.product().sellingPrice()),
                    money(line.product().sellingPrice().multiply(line.quantity())
                            .setScale(2, RoundingMode.HALF_UP))));
        }
        BigDecimal subtotal = total.subtract(vat).setScale(2, RoundingMode.HALF_UP);
        output.add(SEPARATOR);
        output.add(pair("Subtotal", money(subtotal)));
        output.add(pair("VAT included", money(vat)));
        output.add(pair("TOTAL", money(total)));
        output.add(SEPARATOR);
        for (ShopDatabase.Payment payment : payments) {
            output.add(pair(payment.method().replace('_', ' '), money(payment.amount())));
            addIfPresent(output, payment.reference());
        }
        if (settings != null) {
            addIfPresent(output, settings.receiptFooter());
        }
        return output;
    }

    private static String pair(String left, String right) {
        int spaces = Math.max(1, 40 - left.length() - right.length());
        return left + " ".repeat(spaces) + right;
    }

    private static String center(String value, int width) {
        if (value.length() >= width) {
            return value;
        }
        return " ".repeat((width - value.length()) / 2) + value;
    }

    private static void addIfPresent(List<String> lines, String value) {
        if (value != null && !value.isBlank()) {
            lines.add(value.trim());
        }
    }

    private static String money(BigDecimal value) {
        return NumberFormat.getNumberInstance(Locale.US)
                .format(value.setScale(2, RoundingMode.HALF_UP));
    }

    private static void showPrintError(JFrame parent, Throwable error) {
        String message = error == null || error.getMessage() == null
                ? "The receipt could not be printed."
                : error.getMessage();
        JOptionPane.showMessageDialog(parent, message, "Receipt printing failed",
                JOptionPane.ERROR_MESSAGE);
    }

    private static final class ReceiptPage implements Printable {
        private final List<String> lines;

        private ReceiptPage(List<String> lines) {
            this.lines = lines;
        }

        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) {
            Graphics2D g2 = (Graphics2D) graphics;
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            g2.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));
            int lineHeight = g2.getFontMetrics().getHeight();
            int linesPerPage = Math.max(1, (int) (pageFormat.getImageableHeight() / lineHeight));
            int start = pageIndex * linesPerPage;
            if (start >= lines.size()) {
                return NO_SUCH_PAGE;
            }
            int end = Math.min(lines.size(), start + linesPerPage);
            int y = g2.getFontMetrics().getAscent();
            for (int index = start; index < end; index++) {
                g2.drawString(lines.get(index), 0, y);
                y += lineHeight;
            }
            return PAGE_EXISTS;
        }
    }
}
