/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package shop_pos;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import java.awt.BorderLayout;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JWindow;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import views.closeRegisterWindow;
import views.openRegisterWindow;

/**
 *
 * @author louis
 */
public class Shop_POS {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        AppFonts.load();
        FlatLaf.registerCustomDefaultsSource("shop_pos");
        
        try {
            FlatDarkLaf.setup();
           } catch( Exception ex ) {
               throw new IllegalStateException("Failed to initialize FlatLaf", ex);
           }
        ShopPosTheme.setup();

        java.awt.EventQueue.invokeLater(Shop_POS::checkOpenRegistersAndLaunch);
    }

    private static void checkOpenRegistersAndLaunch() {
        JWindow splash = new JWindow();
        JLabel statusLabel = new JLabel("Checking for open register sessions...",
                SwingConstants.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(24, 36, 24, 36));
        splash.add(statusLabel, BorderLayout.CENTER);
        splash.pack();
        splash.setLocationRelativeTo(null);
        splash.setVisible(true);

        new SwingWorker<List<Integer>, Void>() {
            @Override
            protected List<Integer> doInBackground() throws Exception {
                return ShopDatabase.findOpenRegisterSessionIds();
            }

            @Override
            protected void done() {
                splash.dispose();
                try {
                    List<Integer> openSessionIds = get();
                    if (openSessionIds.isEmpty()) {
                        new openRegisterWindow().setVisible(true);
                    } else {
                        closeOpenSessions(openSessionIds, 0);
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showStartupError(exception);
                } catch (ExecutionException exception) {
                    showStartupError(exception.getCause() == null
                            ? exception : exception.getCause());
                }
            }
        }.execute();
    }

    private static void closeOpenSessions(List<Integer> sessionIds, int index) {
        if (index >= sessionIds.size()) {
            new openRegisterWindow().setVisible(true);
            return;
        }

        int sessionId = sessionIds.get(index);
        closeRegisterWindow closeWindow = new closeRegisterWindow(sessionId, null,
                () -> closeOpenSessions(sessionIds, index + 1), true);
        closeWindow.setVisible(true);
    }

    private static void showStartupError(Throwable error) {
        String message = error == null || error.getMessage() == null
                ? "Unable to check open register sessions in shop_db."
                : error.getMessage();
        Object[] options = {"Retry", "Exit"};
        int choice = JOptionPane.showOptionDialog(null,
                "Could not check for unresolved register sessions.\n" + message,
                "Startup database error", JOptionPane.DEFAULT_OPTION,
                JOptionPane.ERROR_MESSAGE, null, options, options[0]);
        if (choice == 0) {
            checkOpenRegistersAndLaunch();
        }
    }
}
