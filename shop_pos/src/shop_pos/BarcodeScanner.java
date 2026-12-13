package shop_pos;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import jpos.JposException;
import jpos.Scanner;

public final class BarcodeScanner implements AutoCloseable {

    private final Scanner scanner;

    private BarcodeScanner(Scanner scanner) {
        this.scanner = scanner;
    }

    public static BarcodeScanner connect(Consumer<String> onBarcode) throws JposException {
        String logicalName = JavaPosConfiguration.scannerLogicalName();
        if (logicalName.isBlank()) {
            return null;
        }

        JavaPosConfiguration.loadServiceConfiguration();
        Scanner scanner = new Scanner();
        boolean opened = false;
        try {
            scanner.open(logicalName);
            opened = true;
            scanner.claim(1000);
            scanner.setDecodeData(true);
            scanner.addDataListener(event -> {
                try {
                    byte[] data = scanner.getScanDataLabel();
                    if (data == null || data.length == 0) {
                        data = scanner.getScanData();
                    }
                    String barcode = data == null ? "" : new String(data, StandardCharsets.UTF_8).trim();
                    if (!barcode.isEmpty()) {
                        onBarcode.accept(barcode);
                    }
                } catch (JposException exception) {
                    System.err.println("Could not read the scanner data: " + exception.getMessage());
                } finally {
                    try {
                        scanner.setDataEventEnabled(true);
                    } catch (JposException exception) {
                        System.err.println("Could not re-enable scanner data events: "
                                + exception.getMessage());
                    }
                }
            });
            scanner.setDeviceEnabled(true);
            scanner.setDataEventEnabled(true);
            return new BarcodeScanner(scanner);
        } catch (JposException exception) {
            if (opened) {
                try {
                    if (scanner.getDeviceEnabled()) {
                        scanner.setDeviceEnabled(false);
                    }
                } catch (JposException closeException) {
                    exception.addSuppressed(closeException);
                }
                try {
                    if (scanner.getClaimed()) {
                        scanner.release();
                    }
                } catch (JposException closeException) {
                    exception.addSuppressed(closeException);
                }
                try {
                    scanner.close();
                } catch (JposException closeException) {
                    exception.addSuppressed(closeException);
                }
            }
            throw exception;
        }
    }

    @Override
    public void close() throws JposException {
        JposException failure = null;
        try {
            if (scanner.getDeviceEnabled()) {
                scanner.setDeviceEnabled(false);
            }
        } catch (JposException exception) {
            failure = exception;
        }
        try {
            if (scanner.getClaimed()) {
                scanner.release();
            }
        } catch (JposException exception) {
            if (failure == null) {
                failure = exception;
            } else {
                failure.addSuppressed(exception);
            }
        }
        try {
            scanner.close();
        } catch (JposException exception) {
            if (failure == null) {
                failure = exception;
            } else {
                failure.addSuppressed(exception);
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
