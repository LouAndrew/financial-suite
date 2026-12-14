/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package simple_pos;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import java.awt.BorderLayout;
import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.JOptionPane;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.JWindow;
import views.CloseRegisterWindow;
import views.OpenRegisterWindow;
import views.UploadsWindow;
import views.BusinessRegistrationWindow;
/**
 *
 * @author Louis
 */
public class Simple_POS {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        simple_pos.AppFonts.load(); 
        FlatLaf.registerCustomDefaultsSource("simple_pos");
        
        try {
            FlatDarkLaf.setup();
           } catch( Exception ex ) {
               System.err.println( "Failed to initialize LaF" );
           }
        AppTheme.setup();

        java.awt.EventQueue.invokeLater(Simple_POS::checkSetupAndLaunch);
    }

    private static void checkSetupAndLaunch() {
        JWindow splash = new JWindow();
        JLabel statusLabel = new JLabel("Checking business setup and open registers...",
                SwingConstants.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(24, 36, 24, 36));
        splash.add(statusLabel, BorderLayout.CENTER);
        splash.pack();
        splash.setLocationRelativeTo(null);
        splash.setVisible(true);

        new SwingWorker<StartupState, Void>() {
            @Override
            protected StartupState doInBackground() throws Exception {
                DatabaseConnection.initialize();
                return new StartupState(new BusinessSettingsDAO().find(),
                        new RegisterSessionDAO().findOpenSessionIds(),
                        DatabaseConnection.getStatusMessage());
            }

            @Override
            protected void done() {
                splash.dispose();
                try {
                    StartupState startupState = get();
                    if (DatabaseConnection.isOfflineMode()
                            || startupState.databaseStatus.contains("unsynchronized")
                            || startupState.databaseStatus.contains("could not be refreshed")
                            || startupState.databaseStatus.contains("offline fallback is disabled")) {
                        JOptionPane.showMessageDialog(null, startupState.databaseStatus,
                                "Database status", JOptionPane.WARNING_MESSAGE);
                    }
                    if (!startupState.openSessionIds.isEmpty()) {
                        closeOpenSessions(startupState, 0);
                        return;
                    }
                    showNextStartupWindow(startupState.settings);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showStartupError("Startup setup check was interrupted.", ex);
                } catch (ExecutionException ex) {
                    showStartupError("Could not check the saved business setup in the configured database.",
                            ex.getCause() == null ? ex : ex.getCause());
                }
            }
        }.execute();
    }

    private static void closeOpenSessions(StartupState startupState, int index) {
        if (index >= startupState.openSessionIds.size()) {
            showNextStartupWindow(startupState.settings);
            return;
        }

        int sessionId = startupState.openSessionIds.get(index);
        CloseRegisterWindow closeWindow = new CloseRegisterWindow(sessionId, null,
                () -> closeOpenSessions(startupState, index + 1), true);
        closeWindow.setVisible(true);
    }

    private static void showNextStartupWindow(BusinessSettingsDAO.Settings settings) {
        if (settings == null || settings.getName() == null || settings.getName().isBlank()) {
            new BusinessRegistrationWindow().setVisible(true);
            return;
        }

        String logoPath = settings.getLogoPath();
        if (logoPath == null || logoPath.isBlank() || !new File(logoPath).isFile()) {
            new UploadsWindow().setVisible(true);
            return;
        }

        new OpenRegisterWindow().setVisible(true);
    }

    private static final class StartupState {
        private final BusinessSettingsDAO.Settings settings;
        private final List<Integer> openSessionIds;
        private final String databaseStatus;

        private StartupState(BusinessSettingsDAO.Settings settings, List<Integer> openSessionIds,
                String databaseStatus) {
            this.settings = settings;
            this.openSessionIds = openSessionIds;
            this.databaseStatus = databaseStatus;
        }
    }

    private static void showStartupError(String message, Throwable error) {
        JOptionPane.showMessageDialog(null, message + "\n" + error.getMessage(),
                "Startup database error", JOptionPane.ERROR_MESSAGE);
    }
    
}
