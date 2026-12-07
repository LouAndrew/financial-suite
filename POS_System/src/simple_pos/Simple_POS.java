/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package simple_pos;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import java.io.File;
import java.util.concurrent.ExecutionException;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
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
        new SwingWorker<BusinessSettingsDAO.Settings, Void>() {
            @Override
            protected BusinessSettingsDAO.Settings doInBackground() throws Exception {
                return new BusinessSettingsDAO().find();
            }

            @Override
            protected void done() {
                try {
                    BusinessSettingsDAO.Settings settings = get();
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

    private static void showStartupError(String message, Throwable error) {
        JOptionPane.showMessageDialog(null, message + "\n" + error.getMessage(),
                "Startup database error", JOptionPane.ERROR_MESSAGE);
    }
    
}
