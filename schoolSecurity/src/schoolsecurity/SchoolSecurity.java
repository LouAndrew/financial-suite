/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package schoolsecurity;

import com.formdev.flatlaf.FlatDarkLaf;
import javax.swing.UIManager;
import views.MainView;

/**
 *
 * @author loui
 */
public class SchoolSecurity {

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        int borderRadius = 40;
        try {
            UIManager.put("Button.arc", borderRadius);
            UIManager.put("Component.arc", borderRadius);       // Controls TextFields, ComboBoxes, Spinne
            UIManager.put("CheckBox.arc", borderRadius);// Subtle rounding for checkboxes
            UIManager.put("TextComponent.arc", borderRadius);
            UIManager.put("TextField.arc", borderRadius);
            UIManager.put("ScrollPane.arc",borderRadius);
            UIManager.put("Popup.dropShadowBorder", true);
            FlatDarkLaf.setup();
            } catch( Exception ex ) {
              System.err.println( "Failed to initialize LaF" );
        }

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> {
           new MainView().setVisible(true);
        });
    }

    
}
