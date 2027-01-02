package compliancetool;

import java.awt.Component;
import java.nio.file.Path;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;

public final class BulkImportDialog {

    private BulkImportDialog() {
    }

    public static void chooseFile(Component parent, ImportType type, int userId,
            Runnable onSuccess) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(type == ImportType.PRODUCTS
                ? "Import products" : "Import invoices");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "CSV or Excel workbook (*.csv, *.xlsx)", "csv", "xlsx"));
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path selectedFile = chooser.getSelectedFile().toPath();
        JOptionPane progress = new JOptionPane("Validating and importing spreadsheet...",
                JOptionPane.INFORMATION_MESSAGE, JOptionPane.DEFAULT_OPTION);
        javax.swing.JDialog progressDialog = progress.createDialog(parent, "Bulk import");
        SwingWorker<SpreadsheetImportService.ImportResult, Void> worker = new SwingWorker<>() {
            @Override
            protected SpreadsheetImportService.ImportResult doInBackground() throws Exception {
                return type == ImportType.PRODUCTS
                        ? SpreadsheetImportService.importProducts(selectedFile)
                        : SpreadsheetImportService.importInvoices(selectedFile, userId);
            }

            @Override
            protected void done() {
                progressDialog.dispose();
                try {
                    SpreadsheetImportService.ImportResult result = get();
                    String message = type == ImportType.PRODUCTS
                            ? "Products imported: " + result.inserted() + " added, "
                                    + result.updated() + " updated."
                            : "Invoices imported as drafts: " + result.inserted()
                                    + " invoice(s), " + result.invoiceLines() + " line(s).";
                    JOptionPane.showMessageDialog(parent, message, "Import complete",
                            JOptionPane.INFORMATION_MESSAGE);
                    onSuccess.run();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError(parent, "Import was interrupted.");
                } catch (java.util.concurrent.ExecutionException exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    showError(parent, cause.getMessage() == null
                            ? cause.toString() : cause.getMessage());
                }
            }
        };
        worker.execute();
        progressDialog.setModal(false);
        progressDialog.setVisible(true);
    }

    public static String templateDescription(ImportType type) {
        return type == ImportType.PRODUCTS
                ? "Required columns: code, name, unit_price, vat_rate_id. Matching product codes update existing products."
                : "Required columns: invoice_number, customer_tin, description, quantity, "
                        + "unit_price, vat_rate_id, vat_percent. Repeat invoice_number for each "
                        + "line; optional: issue_date, due_date, currency, payment_terms. "
                        + "Imported invoices are drafts.";
    }

    private static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Import failed", JOptionPane.ERROR_MESSAGE);
    }

    public enum ImportType {
        PRODUCTS,
        INVOICES
    }
}
