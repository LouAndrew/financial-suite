package views;

import compliancetool.ComplianceTheme;
import compliancetool.RecurringInvoiceManager;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public final class RecurringInvoicesDialog extends JDialog {

    private final int createdBy;
    private final Runnable onChange;
    private final DefaultTableModel scheduleModel = new DefaultTableModel(
            new Object[] {"ID", "Customer", "Frequency", "Next run", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable scheduleTable = new JTable(scheduleModel);
    private final JButton pauseButton = new JButton("Pause / resume");

    public RecurringInvoicesDialog(JFrame owner, int createdBy, Runnable onChange) {
        super(owner, "Recurring invoices", true);
        this.createdBy = createdBy;
        this.onChange = onChange;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(760, 440);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(12, 12));
        add(new JLabel("Due schedules generate DRAFT invoices for review; they are not submitted automatically."),
                BorderLayout.NORTH);
        add(new JScrollPane(scheduleTable), BorderLayout.CENTER);
        JButton addButton = new JButton("New schedule");
        JButton generateButton = new JButton("Generate due drafts");
        JButton closeButton = new JButton("Close");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(pauseButton);
        actions.add(addButton);
        actions.add(generateButton);
        actions.add(closeButton);
        add(actions, BorderLayout.SOUTH);
        pauseButton.addActionListener(event -> toggleSelected());
        addButton.addActionListener(event -> showEditor());
        generateButton.addActionListener(event -> generateDue());
        closeButton.addActionListener(event -> dispose());
        ComplianceTheme.styleWindow(this);
        loadSchedules();
    }

    private void loadSchedules() {
        new SwingWorker<List<RecurringInvoiceManager.Schedule>, Void>() {
            @Override
            protected List<RecurringInvoiceManager.Schedule> doInBackground() throws Exception {
                return RecurringInvoiceManager.listSchedules();
            }

            @Override
            protected void done() {
                try {
                    scheduleModel.setRowCount(0);
                    for (RecurringInvoiceManager.Schedule schedule : get()) {
                        scheduleModel.addRow(new Object[] {schedule.id(), schedule.customerName(),
                            schedule.frequency(), schedule.nextRun(),
                            schedule.active() ? "Active" : "Paused"});
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Loading recurring schedules was interrupted.");
                } catch (ExecutionException exception) {
                    showError(errorMessage(exception));
                }
            }
        }.execute();
    }

    private void toggleSelected() {
        int selectedRow = scheduleTable.getSelectedRow();
        if (selectedRow < 0) {
            showError("Select a recurring schedule first.");
            return;
        }
        int row = scheduleTable.convertRowIndexToModel(selectedRow);
        int id = (Integer) scheduleModel.getValueAt(row, 0);
        boolean active = "Paused".equals(scheduleModel.getValueAt(row, 4));
        runBackground("Updating recurring schedule...", () -> {
            RecurringInvoiceManager.setActive(id, active);
            return null;
        }, ignored -> loadSchedules());
    }

    private void generateDue() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Generate draft invoices for every active schedule that is due?",
                "Generate recurring invoices", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        runBackground("Generating due draft invoices...", RecurringInvoiceManager::generateDueDrafts,
                count -> {
                    JOptionPane.showMessageDialog(this, count + " draft invoice(s) generated.",
                            "Recurring invoices", JOptionPane.INFORMATION_MESSAGE);
                    loadSchedules();
                    onChange.run();
                });
    }

    private void showEditor() {
        ScheduleEditor editor = new ScheduleEditor(this);
        editor.setVisible(true);
        if (editor.isSaved()) {
            List<RecurringInvoiceManager.Line> lines;
            try {
                lines = editor.readLines();
                LocalDate nextRun = LocalDate.parse(editor.nextRunField.getText().trim());
                runBackground("Saving recurring schedule...", () -> {
                    RecurringInvoiceManager.createSchedule(editor.customerTinField.getText().trim(),
                            createdBy, (String) editor.frequencyBox.getSelectedItem(), nextRun,
                            editor.currencyField.getText().trim(),
                            editor.paymentTermsField.getText().trim(), lines);
                    return null;
                }, ignored -> {
                    loadSchedules();
                    onChange.run();
                });
            } catch (IllegalArgumentException exception) {
                showError(exception.getMessage());
            }
        }
    }

    private <T> void runBackground(String message, SqlTask<T> task,
            java.util.function.Consumer<T> success) {
        JButton busy = new JButton(message);
        busy.setEnabled(false);
        JOptionPane pane = new JOptionPane(busy, JOptionPane.INFORMATION_MESSAGE,
                JOptionPane.DEFAULT_OPTION);
        JDialog progress = pane.createDialog(this, "Please wait");
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.run();
            }

            @Override
            protected void done() {
                progress.dispose();
                try {
                    success.accept(get());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError(message + " was interrupted.");
                } catch (ExecutionException exception) {
                    showError(errorMessage(exception));
                }
            }
        };
        worker.execute();
        progress.setModal(false);
        progress.setVisible(true);
    }

    private String errorMessage(ExecutionException exception) {
        Throwable cause = exception.getCause() == null ? exception : exception.getCause();
        return cause.getMessage() == null ? cause.toString() : cause.getMessage();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Recurring invoices", JOptionPane.ERROR_MESSAGE);
    }

    @FunctionalInterface
    private interface SqlTask<T> {
        T run() throws Exception;
    }

    private static final class ScheduleEditor extends JDialog {

        private final JTextField customerTinField = new JTextField(18);
        private final javax.swing.JComboBox<String> frequencyBox =
                new javax.swing.JComboBox<>(new String[] {"MONTHLY", "WEEKLY", "QUARTERLY", "YEARLY"});
        private final JTextField nextRunField = new JTextField(LocalDate.now().toString(), 12);
        private final JTextField currencyField = new JTextField("UGX", 8);
        private final JTextField paymentTermsField = new JTextField("Net 30", 12);
        private final DefaultTableModel lineModel = new DefaultTableModel(new Object[] {
            "Description", "Quantity", "Unit price", "VAT rate ID", "VAT %"
        }, 0);
        private boolean saved;

        private ScheduleEditor(JDialog owner) {
            super(owner, "New recurring invoice", true);
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            setSize(760, 480);
            setLocationRelativeTo(owner);
            setLayout(new BorderLayout(10, 10));

            JPanel fields = new JPanel(new GridBagLayout());
            addField(fields, "Customer TIN", customerTinField, 0);
            addField(fields, "Frequency", frequencyBox, 1);
            addField(fields, "First run (YYYY-MM-DD)", nextRunField, 2);
            addField(fields, "Currency", currencyField, 3);
            addField(fields, "Payment terms", paymentTermsField, 4);
            add(fields, BorderLayout.NORTH);

            JTable lines = new JTable(lineModel);
            add(new JScrollPane(lines), BorderLayout.CENTER);
            JButton addLine = new JButton("Add line");
            JButton removeLine = new JButton("Remove selected line");
            JButton save = new JButton("Save schedule");
            JButton cancel = new JButton("Cancel");
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            actions.add(addLine);
            actions.add(removeLine);
            actions.add(cancel);
            actions.add(save);
            add(actions, BorderLayout.SOUTH);
            addLine.addActionListener(event -> lineModel.addRow(new Object[] {"", "1", "0", "1", "18"}));
            removeLine.addActionListener(event -> {
                if (lines.getSelectedRow() >= 0) {
                    lineModel.removeRow(lines.convertRowIndexToModel(lines.getSelectedRow()));
                }
            });
            cancel.addActionListener(event -> dispose());
            save.addActionListener(event -> {
                if (customerTinField.getText().isBlank()) {
                    JOptionPane.showMessageDialog(this, "Enter the customer's TIN.",
                            "Required field", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                try {
                    LocalDate.parse(nextRunField.getText().trim());
                    if (readLines().isEmpty()) {
                        throw new IllegalArgumentException("Add at least one recurring invoice line.");
                    }
                    saved = true;
                    dispose();
                } catch (IllegalArgumentException exception) {
                    JOptionPane.showMessageDialog(this, exception.getMessage(),
                            "Invalid schedule", JOptionPane.WARNING_MESSAGE);
                }
            });
            ComplianceTheme.styleWindow(this);
        }

        private static void addField(JPanel panel, String label, java.awt.Component field, int row) {
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.gridy = row;
            constraints.anchor = GridBagConstraints.WEST;
            constraints.insets = new Insets(4, 8, 4, 8);
            panel.add(new JLabel(label), constraints);
            constraints.gridx = 1;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            panel.add(field, constraints);
        }

        private List<RecurringInvoiceManager.Line> readLines() {
            List<RecurringInvoiceManager.Line> lines = new ArrayList<>();
            for (int row = 0; row < lineModel.getRowCount(); row++) {
                String description = value(row, 0);
                if (description.isBlank()) {
                    throw new IllegalArgumentException("Line " + (row + 1) + " needs a description.");
                }
                try {
                    lines.add(new RecurringInvoiceManager.Line(description,
                            new BigDecimal(value(row, 1)), new BigDecimal(value(row, 2)),
                            Integer.parseInt(value(row, 3)), new BigDecimal(value(row, 4))));
                } catch (NumberFormatException exception) {
                    throw new IllegalArgumentException("Enter valid quantity, unit price, VAT ID and VAT % "
                            + "for line " + (row + 1) + ".");
                }
            }
            return lines;
        }

        private String value(int row, int column) {
            Object value = lineModel.getValueAt(row, column);
            return value == null ? "" : value.toString().trim();
        }

        private boolean isSaved() {
            return saved;
        }
    }
}
