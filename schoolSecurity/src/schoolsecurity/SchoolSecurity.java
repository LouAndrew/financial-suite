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
         try {
             UIManager.put("Button.arc", 12);
             UIManager.put("Component.arc", 12);       // Controls TextFields, ComboBoxes, Spinne
             UIManager.put("CheckBox.arc", 12);// Subtle rounding for checkboxes
             UIManager.put("TextComponent.arc", 12);
             UIManager.put("ScrollPane",12);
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
