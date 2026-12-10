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
import javax.swing.UIManager;
import javax.swing.JWindow;
import views.closeRegisterWindow;
import views.openRegisterWindow;
import views.uploadsWindow;
import views.businessRegistrationWindow;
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
        javax.swing.UIManager.put("defaultFont",simple_pos.AppFonts.regular(13f));
       
        int borderRadius = 50;
        FlatLaf.registerCustomDefaultsSource("simple_pos");
        
        try {
            FlatDarkLaf.setup();
           } catch( Exception ex ) {
               System.err.println( "Failed to initialize LaF" );
           }
                   // This is the only line you need for the theme
           UIManager.put("Button.arc", borderRadius);
           UIManager.put("Component.arc", borderRadius);       // Controls TextFields, ComboBoxes, Spinne
           UIManager.put("CheckBox.arc", borderRadius);// Subtle rounding for checkboxes
           UIManager.put("TextComponent.arc", borderRadius);
           UIManager.put("TextField.arc", borderRadius);
           UIManager.put("PasswordField.arc", borderRadius);
           UIManager.put("Panel.arc", borderRadius);
           UIManager.put("ScrollPane.arc",borderRadius);
           UIManager.put("Popup.dropShadowBorder", true);

            // Set Space Grotesk as default font for all components
           javax.swing.UIManager.put("defaultFont",simple_pos.AppFonts.regular(13f));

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
                return new StartupState(new BusinessSettingsDAO().find(),
                        new RegisterSessionDAO().findOpenSessionIds());
            }

            @Override
            protected void done() {
                splash.dispose();
                try {
                    StartupState startupState = get();
                    if (!startupState.openSessionIds.isEmpty()) {
                        closeOpenSessions(startupState, 0);
                        return;
                    }
                    showNextStartupWindow(startupState.settings);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showStartupError("Startup setup check was interrupted.", ex);
                } catch (ExecutionException ex) {
                    showStartupError("Could not check the saved business setup in PostgreSQL.",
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
        closeRegisterWindow closeWindow = new closeRegisterWindow(sessionId, null,
                () -> closeOpenSessions(startupState, index + 1), true);
        closeWindow.setVisible(true);
    }

    private static void showNextStartupWindow(BusinessSettingsDAO.Settings settings) {
        if (settings == null || settings.getName() == null || settings.getName().isBlank()) {
            new businessRegistrationWindow().setVisible(true);
            return;
        }

        String logoPath = settings.getLogoPath();
        if (logoPath == null || logoPath.isBlank() || !new File(logoPath).isFile()) {
            new uploadsWindow().setVisible(true);
            return;
        }

        new openRegisterWindow().setVisible(true);
    }

    private static final class StartupState {
        private final BusinessSettingsDAO.Settings settings;
        private final List<Integer> openSessionIds;

        private StartupState(BusinessSettingsDAO.Settings settings, List<Integer> openSessionIds) {
            this.settings = settings;
            this.openSessionIds = openSessionIds;
        }
    }

    private static void showStartupError(String message, Throwable error) {
        JOptionPane.showMessageDialog(null, message + "\n" + error.getMessage(),
                "Startup database error", JOptionPane.ERROR_MESSAGE);
    }
    
}
