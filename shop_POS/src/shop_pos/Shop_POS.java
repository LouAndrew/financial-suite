/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package shop_pos;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import javax.swing.UIManager;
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
        shop_pos.AppFonts.load(); 
        javax.swing.UIManager.put("defaultFont",shop_pos.AppFonts.regular(13f));
       
        int borderRadius = 50;
        FlatLaf.registerCustomDefaultsSource("shop_pos");
        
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
           javax.swing.UIManager.put("defaultFont",shop_pos.AppFonts.regular(13f));

         java.awt.EventQueue.invokeLater(() -> {
           openRegisterWindow mw = new openRegisterWindow();
           mw.setVisible(true);
        });
    }
    
}
