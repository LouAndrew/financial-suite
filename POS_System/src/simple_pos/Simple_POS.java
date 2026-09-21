/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package simple_pos;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import javax.swing.UIManager;
import views.businessRegistrationWindow;
/**
 *
 * @author sasindu
 */
public class Simple_POS {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        simple_pos.AppFonts.load(); 
        javax.swing.UIManager.put("defaultFont",simple_pos.AppFonts.regular(13f));
       
        int borderRadius = 50;
        FlatLaf.registerCustomDefaultsSource("compliancetool");
        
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
           javax.swing.UIManager.put("defaultFont",
           simple_pos.AppFonts.regular(13f));

         java.awt.EventQueue.invokeLater(() -> {
           businessRegistrationWindow or = new businessRegistrationWindow();
           or.setVisible(true);
        });
    }
    
}
